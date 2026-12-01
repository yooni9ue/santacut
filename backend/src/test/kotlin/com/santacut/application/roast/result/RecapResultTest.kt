package com.santacut.application.roast.result

import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.Archetype
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.Assessments
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.ranking.model.ResultPopulation
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.ranking.model.ResultSnapshot
import com.santacut.domain.share.model.RecapDeckKind
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RoastChip
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.roast.model.RoastSource
import com.santacut.domain.roast.model.RoastText
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 덱 순서와 장수, 모든 카드의 상단 바. */
class RecapResultTest {
    private val fallback = TestRoasts.catalog.fallback

    @Test
    fun `선물 덱은 판정, 컷 표, 이유 셋, 깎인 말 둘, 결론으로 최대 여덟 장이다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 4) + cards(EvidenceKind.CUT, 3))

        assertEquals(
            listOf("VERDICT", "CUTLINE", "REASON", "REASON", "REASON", "CUT", "CUT", "CONCLUSION"),
            result.cards.values.map { card -> card.kind.name },
        )
        assertEquals((0 until MAX_CARDS).toList(), result.cards.values.map(RecapCard::index))
    }

    @Test
    fun `조서 숫자가 있으면 판정 앞 맨 앞에 숫자 카드를 두고 순위를 싣는다`() {
        val numbers = RecapNumbers(3_412, null, 23)
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1), numbers = numbers)

        val card = result.cards.values.first() as RecapNumbersCard
        assertEquals(listOf("NUMBERS", "VERDICT", "CUTLINE"), result.cards.values.take(3).map { found -> found.kind.name })
        assertEquals((0 until result.cards.values.size).toList(), result.cards.values.map(RecapCard::index))
        assertEquals("3,412개", card.bigValue)
        assertEquals("최장 23일 연속 단톡 출근", card.streakLine)
        val deckCard = result.toDeck().cards.convertEach { found -> found }.first()
        assertEquals(RecapDeckKind.NUMBERS, deckCard.kind)
        assertEquals(RANK, deckCard.rank)
        assertEquals("3,412개", deckCard.bigValue)
    }

    @Test
    fun `기록 카드는 숫자 카드 뒤, 판정 앞에 시간대·입버릇·날짜 순으로 많아야 세 장 두고 덱은 아홉 장을 넘지 않는다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1), numbers = NUMBERS, stats = TestRecapStats.builderOf(TestRecapStats.heavy))

        assertEquals(
            listOf("NUMBERS", "STAT", "STAT", "STAT", "VERDICT", "CUTLINE", "REASON", "CUT", "CONCLUSION"),
            result.cards.values.map { card -> card.kind.name },
        )
        assertEquals(listOf("TIME", "HABIT", "DAYS"), result.cards.values.filterIsInstance<RecapStatCard>().map(RecapStatCard::stat))
        assertEquals((0 until result.cards.values.size).toList(), result.cards.values.map(RecapCard::index))
        val deckCards = result.toDeck().cards.convertEach { found -> found }.filter { found -> found.kind == RecapDeckKind.STAT }
        assertEquals(3, deckCards.size)
        assertTrue(deckCards.all { found -> found.rank == RANK && found.rankLabel != null && found.caption != null && found.stat != null })
    }

    @Test
    fun `덱은 아홉 장을 넘지 않아 근거 카드가 많으면 기록 카드를 입버릇부터 남는 자리만큼만 싣는다`() {
        val stats = TestRecapStats.builderOf(TestRecapStats.heavy)
        val full = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2), numbers = NUMBERS, stats = stats)
        val one = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 1), numbers = NUMBERS, stats = stats)

        assertEquals(MAX_DECK, full.cards.values.size)
        assertTrue(full.cards.values.none { card -> card is RecapStatCard })
        assertEquals(MAX_DECK, one.cards.values.size)
        assertEquals(listOf("HABIT"), one.cards.values.filterIsInstance<RecapStatCard>().map(RecapStatCard::stat))
    }

    @Test
    fun `기록 카드 재료가 없으면 지금 덱 그대로다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1), numbers = NUMBERS)

        assertTrue(result.cards.values.none { card -> card is RecapStatCard })
    }

    @Test
    fun `조서 숫자가 없으면 숫자 카드 없이 판정부터 시작한다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1))

        assertEquals("VERDICT", result.cards.values.first().kind.name)
    }

    @Test
    fun `석탄 덱은 판정, 컷 표, 깎인 말 셋, 살아남은 말 하나, 결론이다`() {
        val result = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 3) + cards(EvidenceKind.KEEP, 2))

        assertEquals(listOf("VERDICT", "CUTLINE", "CUT", "CUT", "CUT", "KEEP", "CONCLUSION"), result.cards.values.map { card -> card.kind.name })
    }

    @Test
    fun `근거가 없는 저활동 사용자도 항목 점수 통계 카드로 다섯 장을 채운다`() {
        val gift = resultOf(GIFT, "[90,80,70,50]", emptyList())
        val coal = resultOf(COAL, "[40,40,40,70]", emptyList())

        assertEquals(listOf("VERDICT", "CUTLINE", "REASON", "CUT", "CONCLUSION"), gift.cards.values.map { card -> card.kind.name })
        assertEquals(listOf("VERDICT", "CUTLINE", "CUT", "KEEP", "CONCLUSION"), coal.cards.values.map { card -> card.kind.name })
        val statCard = gift.cards.values.filterIsInstance<RecapEvidenceCard>().first()
        assertNull(statCard.quote)
        assertEquals("공감 점수 90점", statCard.chipText)
        assertEquals("공감 +", statCard.dimTag)
        val cut = coal.cards.values.filterIsInstance<RecapEvidenceCard>().first()
        assertTrue(cut.chipText.startsWith(cut.dimTag.orEmpty().removeSuffix(" −")))
        assertTrue(cut.dimTag.orEmpty().endsWith("−"))
    }

    @Test
    fun `회귀 - 참가자가 넷뿐인 4등은 상위 100퍼센트 대신 순위만 모든 공유 카드에 싣는다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(4), participants = 4)

        assertEquals(RecapTopResult(4, null, 4, false), result.top)
        result.cards.toDeckCards(result.top, result.scoreText).convertEach { card ->
            assertEquals(4, card.rank)
            assertNull(card.topPercent)
        }
    }

    @Test
    fun `참가자가 백 명 이상이면 상위 비율을 싣는다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(2), participants = 200)

        assertEquals(RecapTopResult(2, 1, 200, false), result.top)
    }

    @Test
    fun `근거 카드 영역 태그는 칩 방향이 가리키는 항목으로 단다`() {
        val thanks = RoastEvidence(EvidenceKind.CUT, null, "thanks_count", RoastChip("'고마워'", "0번"), null, "고마움실종상", "고맙다는 말이 실종됐다.",
            RoastSource.AI, ScoreDimension.RESPECTFUL_COMMUNICATION.key)
        val result = resultOf(COAL, "[40,50,60,70]", listOf(thanks) + cards(EvidenceKind.KEEP, 1))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals("존중 −", evidence.first().dimTag)
    }

    @Test
    fun `회귀 - 석탄 덱은 호들갑 원탑 같은 신나는 유형 대신 같은 항목의 차분한 유형을 싣는다`() {
        assertEquals(Archetype.TREE_TOP_STAR, Archetype.CAROL_LEADER.forCoal())
        assertEquals(Archetype.GRINCH_APPRENTICE, Archetype.SANTA_CANDIDATE.forCoal())
        assertEquals(Archetype.FIREPLACE_KEEPER, Archetype.FIREPLACE_KEEPER.forCoal())
        val conclusion = resultOf(COAL, "[40,50,60,70]", emptyList()).cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertEquals(Archetype.ofName(conclusion.archetypeCode)?.forCoal(), Archetype.ofName(conclusion.archetypeCode))
    }

    @Test
    fun `최신 결과가 아직 순위에 오르지 않았으면 순위 없이 대기다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = null, participants = 0)

        assertEquals(RecapTopResult(null, null, null, true), result.top)
    }

    @Test
    fun `근거 카드는 종류 안 순번을 갖고 작가 카드는 영역 태그가 없으며 결론은 친구 소환 고정문과 해시태그 낱말을 싣는다`() {
        val result = resultOf(COAL, "[40,50,60,70]", cards(EvidenceKind.CUT, 2) + cards(EvidenceKind.KEEP, 1))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertEquals(listOf(1, 2, 1), evidence.map(RecapEvidenceCard::ordinal))
        assertEquals(listOf(null, null, null), evidence.map(RecapEvidenceCard::dimTag))
        assertTrue(conclusion.friendCall in GiftVerdict.friendCallsOf(false, null), conclusion.friendCall)
        assertEquals("대기만성형", conclusion.bandTag)
        assertTrue(result.cards.values.filterIsInstance<RecapCutlineCard>().single().bands.values.single { band -> band.current }.code == "COAL")
    }

    @Test
    fun `판정 카드는 도장 문구와 서울 시각 도착 표시를 싣고 순위 표시는 상위 비율이 있을 때만 붙인다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 3))
        val verdict = result.cards.values.filterIsInstance<RecapVerdictCard>().single()

        assertEquals(GiftVerdict(GIFT).stamp(), verdict.stamp)
        assertEquals(AT, verdict.deliveryEta)
        assertEquals("11월 1일 오전 9:00", verdict.deliveryLabel)
        assertEquals("참가자 ${result.top.total}명 중 3등", result.top.rankLabel())
        assertEquals("참가자 4명 중 2등", RecapTopResult(2, null, 4L, false).rankLabel())
        assertEquals("전국 3등", RecapTopResult(RANK, null, null, false).rankLabel())
        assertEquals("전국 3등 · 상위 12%", RecapTopResult(RANK, 12, 100L, false).rankLabel())
        assertEquals("전국 48,213등 · 상위 38%", RecapTopResult(48_213, 38, 126_000L, false).rankLabel())
        assertNull(RecapTopResult(null, null, null, true).rankLabel())
    }

    @Test
    fun `모든 카드 종류의 공유 카드에 순위 표시를 싣고 순위 반영 전이면 곧 나올 등수다`() {
        val numbers = RecapNumbers(3_412, null, 23)
        val gift = resultOf(
            GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 2) + cards(EvidenceKind.CUT, 1), numbers = numbers,
            stats = TestRecapStats.builderOf(TestRecapStats.heavy),
        )
        val coal = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 2) + cards(EvidenceKind.KEEP, 1), numbers = numbers)
        val pending = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1), snapshot = null, participants = 0, numbers = numbers)

        val ranked = (gift.toDeck().cards.convertEach { card -> card } + coal.toDeck().cards.convertEach { card -> card })
        assertEquals(RecapDeckKind.entries.toSet(), ranked.map { card -> card.kind }.toSet())
        assertTrue(ranked.all { card -> card.rankLabel == "참가자 ${PARTICIPANTS}명 중 ${RANK}등" }, ranked.toString())
        assertTrue(pending.toDeck().cards.convertEach { card -> card.rankLabel }.all { label -> label == RecapTopResult.PENDING_RANK })
        assertEquals(RecapTopResult.PENDING_RANK, RecapTopResult(null, null, null, true).cardLabel())
        assertEquals("전국 3등 · 상위 12%", RecapTopResult(RANK, 12, 100L, false).cardLabel())
    }

    @Test
    fun `석탄 판정 카드는 도착 시각과 표시가 없어도 도장 문구는 있다`() {
        val verdict = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 3)).cards.values.filterIsInstance<RecapVerdictCard>().single()

        assertNull(verdict.deliveryEta)
        assertNull(verdict.deliveryLabel)
        assertEquals(GiftVerdict(COAL).stamp(), verdict.stamp)
    }

    @Test
    fun `근거 카드는 칩 비교 문구를 싣고 결론 카드는 산타의 한마디를 늘 싣는다`() {
        val noted = cards(EvidenceKind.REASON, 3).mapIndexed { index, card -> if (index == 0) card.copy(chip = RoastChip("칩", "1번", "상위 8%급")) else card }
        val result = resultOf(GIFT, "[90,80,70,50]", noted)
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals("상위 8%급", evidence.first().chipNote)
        assertNull(evidence[1].chipNote)
        assertEquals(listOf("상위 8%급"), result.toDeck().cards.convertEach { card -> card.chipNote }.filterNotNull())
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()
        assertTrue(conclusion.santaMemo.isNotBlank())
    }

    @Test
    fun `결론 마지막 한 줄의 순위 자리는 상단 순위 표시와 같은 꼴로 채우고 공유 카드에도 그대로 싣는다`() {
        val small = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(2), participants = 4, finalLine = RANKED_FINAL)
        val large = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(2), participants = 200, finalLine = RANKED_FINAL)
        val pending = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = null, finalLine = RANKED_FINAL)

        assertEquals("참가자 4명 중 2등", small.top.rankLabel())
        assertEquals("'고마워' 남발로 참가자 4명 중 2등 확정.", finalLineOf(small))
        assertEquals("'고마워' 남발로 전국 2등 확정.", finalLineOf(large))
        assertEquals("'고마워' 남발로 곧 나올 등수 확정.", finalLineOf(pending))
        listOf(small, large, pending).forEach { result ->
            val shared = result.toDeck().cards.convertEach { card -> card.finalLine }.filterNotNull()
            assertEquals(listOf(finalLineOf(result)), shared)
            assertTrue((shared + finalLineOf(result)).none { line -> "{rank}" in line })
        }
    }

    private fun finalLineOf(result: RecapResult): String = result.cards.values.filterIsInstance<RecapConclusionCard>().single().finalLine

    private fun resultOf(
        hundredths: Int,
        components: String,
        evidence: List<RoastEvidence>,
        snapshot: ResultSnapshot? = snapshot(RANK),
        participants: Long = PARTICIPANTS,
        finalLine: String? = null,
        numbers: RecapNumbers? = null,
        stats: RecapStatBuilder? = null,
    ): RecapResult {
        val assessment = Assessment("me", "me", DataSource.KAKAO, hundredths, "판정", "한마디", components, AT, 6, null, 50, 2, null, null)
        val gift = GiftVerdict(hundredths)
        val profile = ResultProfile.of(assessment, snapshot, ResultPopulation.of(Assessments(listOf(assessment))), participants)
        val base = RoastContent.fallbackOf(gift, fallback)
        val conclusion = finalLine?.let { line -> base.conclusion?.copy(finalLine = RoastText(line, RoastSource.AI)) } ?: base.conclusion
        val content = base.copy(evidence = RoastEvidences(evidence), conclusion = conclusion).forDeck(gift, assessment.dimensionScores(), fallback)
        return assertNotNull(RecapResult.of(assessment, snapshot, profile, content, numbers, stats))
    }

    private fun cards(kind: EvidenceKind, count: Int): List<RoastEvidence> = List(count) { index ->
        RoastEvidence(kind, index + 1, "${kind.key}_$index", RoastChip("칩", "${index + 1}번"), "말풍선 $index", "산타인정상", "산타도 인정한다.", RoastSource.AI)
    }

    private fun snapshot(rank: Int): ResultSnapshot = ResultSnapshot("s", "me", "me", rank, rank, AT, AT)

    companion object {
        private const val GIFT = 7373
        private const val RANKED_FINAL = "'고마워' 남발로 {rank} 확정."
        private const val COAL = 4200
        private const val RANK = 3
        private const val PARTICIPANTS = 10L
        private const val MAX_CARDS = 8
        private const val MAX_DECK = 9
        private val NUMBERS = RecapNumbers(3_412, null, 23)
        private val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
    }
}
