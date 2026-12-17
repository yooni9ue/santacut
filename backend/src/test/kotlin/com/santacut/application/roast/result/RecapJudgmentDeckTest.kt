package com.santacut.application.roast.result

import com.santacut.TestDossiers
import com.santacut.TestJudgmentChats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.Assessments
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.Score
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.ranking.model.ResultPopulation
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.ranking.model.ResultSnapshot
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RoastChip
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.roast.model.RoastSource
import com.santacut.domain.share.model.RecapDeck
import com.santacut.domain.share.service.ShareDeckReader
import com.santacut.presentation.roast.response.RecapResponse
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 심판 덱(리캡 덱 3판, docs/design/recap-judgment-deck.md): 순서, 서버 숫자, 점수 재계산, 결정성, null 글자 없음, 가림, 옛 결과 읽기. */
class RecapJudgmentDeckTest {
    private val fallback = TestRoasts.catalog.fallback
    private val stats: DossierStats = TestDossiers.tally(TestJudgmentChats.messages()).withNamesMasked(TestJudgmentChats.SPEAKER_NAMES).stats

    @Test
    fun `조서 집계가 있으면 착한 짓 두 장 나쁜 짓 두 장이 맨 앞인 심판 덱 열세 장이고 덱 판은 3이다`() {
        val result = resultOf(GIFT)
        assertEquals(RecapJudgmentDeck.VERSION, result.deckVersion)
        assertEquals(
            listOf(
                RecapCardKind.NICE_TOP, RecapCardKind.NICE_TOP, RecapCardKind.NAUGHTY_TOP, RecapCardKind.NAUGHTY_TOP, RecapCardKind.JUDGMENT, RecapCardKind.SCORE_BREAKDOWN, RecapCardKind.ROOM_TITLES,
                RecapCardKind.SCENE_OF_YEAR, RecapCardKind.ACTIVITY, RecapCardKind.RELATION, RecapCardKind.GIFT_SENTENCE, RecapCardKind.SHARE_SUMMARY, RecapCardKind.GROUP_TABLE,
            ),
            result.cards.values.map(RecapCard::kind),
        )
        assertEquals(result.cards.values.indices.toList(), result.cards.values.map(RecapCard::index))
    }

    @Test
    fun `근거 카드가 쪽마다 한 장뿐이어도 항목 점수 카드로 채워 착한 짓 나쁜 짓이 늘 두 장씩이다`() {
        val kinds = resultOf(GIFT, evidence = listOf(EVIDENCE[0], EVIDENCE[2])).cards.values.map(RecapCard::kind)
        assertEquals(listOf(RecapCardKind.NICE_TOP, RecapCardKind.NICE_TOP, RecapCardKind.NAUGHTY_TOP, RecapCardKind.NAUGHTY_TOP, RecapCardKind.JUDGMENT), kinds.take(5))
    }

    @Test
    fun `근거 카드가 하나도 없어도 착한 짓은 높은 항목 나쁜 짓은 낮은 항목으로 두 장씩이고 항목이 겹치지 않는다`() {
        for (score in listOf(GIFT, COAL)) {
            val sides = resultOf(score, evidence = emptyList()).cards.values.filterIsInstance<RecapSideTopCard>()
            assertEquals(2, sides.count { card -> card.kind == RecapCardKind.NICE_TOP })
            assertEquals(2, sides.count { card -> card.kind == RecapCardKind.NAUGHTY_TOP })
            val chips = sides.mapNotNull(RecapSideTopCard::chipText)
            assertEquals(4, chips.map { chip -> chip.substringBefore(" 점수") }.distinct().size, chips.toString())
            assertTrue(sides.all { card -> card.label.isNotBlank() && card.line.spicy.isNotBlank() })
        }
    }

    @Test
    fun `카드 숫자는 조서 집계와 평가 값 그대로다`() {
        val cards = resultOf(GIFT).cards.values
        val judgment = assertNotNull(stats.judgment)
        val self = assertNotNull(judgment.self())
        val verdict = cards.single<RecapJudgmentCard>()
        assertEquals("74.50", verdict.scoreText)
        assertEquals(BigDecimal("9.50"), verdict.cutDistance)
        assertEquals(RecapJudgmentDeck.NICE, verdict.verdictWord)
        val titles = cards.single<RecapRoomTitlesCard>()
        assertEquals(DossierFormatted.count(self.messageCount), titles.titles.single { title -> title.title == "수다왕" }.valueText)
        val scene = cards.single<RecapSceneCard>()
        assertEquals(assertNotNull(judgment.scene).messageCount, scene.messageCount)
        assertEquals(judgment.scene?.lines?.map { line -> line.text }, scene.lines.map(RecapSceneLine::text))
        val activity = cards.single<RecapActivityCard>()
        assertEquals(stats.clock.monthly, activity.months.map(RecapMonthCount::count))
        assertEquals(stats.clock.hourly, activity.hours.map(RecapHourCount::count))
        assertEquals("${stats.clock.busiestMonth}월", activity.bigValue)
        val relation = cards.single<RecapRelationCard>()
        assertEquals(judgment.partner?.exchangeCount, relation.exchangeCount)
        assertEquals(judgment.partner?.speaker, relation.partner)
        val table = cards.single<RecapGroupTableCard>()
        assertEquals(judgment.speakers.map { speaker -> speaker.speaker }, table.rows.map(RecapGroupRow::speaker))
        assertEquals("74.50", table.rows.single(RecapGroupRow::isSelf).scoreText)
        assertTrue(table.rows.filterNot(RecapGroupRow::isSelf).all { row -> row.scoreText.startsWith("간이 ") })
        assertTrue("간이 판정" in table.basis)
    }

    @Test
    fun `점수 내역의 항목 점수와 가중치로 다시 계산하면 총점과 같고 보탠 점수 합도 같다`() {
        listOf(resultOf(GIFT), resultOf(EXCLUDED_TOTAL, lowConfidence = "cooperation_sharing")).forEach { result ->
            val card = result.cards.values.single<RecapScoreBreakdownCard>()
            val recomputed = card.items.fold(BigDecimal.ZERO) { sum, item -> sum + item.score * BigDecimal(item.weight) }
                .divide(BigDecimal(card.weightSum), 2, RoundingMode.HALF_UP)
            assertEquals(card.total, recomputed)
            assertEquals(card.total, card.items.fold(BigDecimal.ZERO) { sum, item -> sum + item.contribution })
            assertEquals(result.score, card.total)
        }
        val excluded = resultOf(EXCLUDED_TOTAL, lowConfidence = "cooperation_sharing").cards.values.single<RecapScoreBreakdownCard>()
        assertEquals(listOf("협력"), excluded.excluded.map(RecapScoreExcluded::name))
        assertEquals(80, excluded.weightSum)
    }

    @Test
    fun `새 평가는 정밀 점수가 반올림 경계에 걸려도 표시한 항목 점수로 다시 계산한 값이 총점과 같아 점수 내역 카드가 늘 있다`() {
        // 정밀 값의 가중 합은 5650.69(→56.51)지만 표시하는 항목 점수(70.00, 60.00, 50.00, 40.01)의 가중 합은 5650.2(→56.50)다.
        val score = Score.shrunk(listOf("70.0049", "60.0049", "50.0049", "40.0149").map(::BigDecimal), LowConfidenceDimensions.NONE, null)
        val components = TestRoasts.mapper.writeValueAsString(score.components.toList())

        val card = resultOf(score.hundredths, components = components).cards.values.single<RecapScoreBreakdownCard>()

        assertEquals(5650, score.hundredths)
        assertEquals(card.total, card.items.fold(BigDecimal.ZERO) { sum, item -> sum + item.score * BigDecimal(item.weight) }.divide(BigDecimal(card.weightSum), 2, RoundingMode.HALF_UP))
    }

    @Test
    fun `근거 부족 항목을 빼지 않던 옛 공식 평가는 모든 항목으로 맞춰 점수 내역 카드를 싣는다`() {
        // 옛 공식: 82×30 + 70×25 + 73.5×25 + 10×20 = 6247.5 → 62.48(근거 부족 협력도 넣었다)
        val card = resultOf(OLD_FORMULA_TOTAL, lowConfidence = "cooperation_sharing").cards.values.single<RecapScoreBreakdownCard>()

        assertEquals(BigDecimal("62.48"), card.total)
        assertEquals(100, card.weightSum)
        assertTrue(card.excluded.isEmpty())
    }

    @Test
    fun `다시 계산한 값이 총점과 다른 옛 공식 평가는 점수 내역 카드를 뺀다`() {
        assertTrue(resultOf(GIFT + 1).cards.values.none { card -> card is RecapScoreBreakdownCard })
    }

    @Test
    fun `같은 입력이면 응답 JSON이 글자까지 같고 null 글자가 없다`() {
        val first = TestRoasts.mapper.writeValueAsString(RecapResponse.from(resultOf(GIFT)))
        val second = TestRoasts.mapper.writeValueAsString(RecapResponse.from(resultOf(GIFT)))
        assertEquals(first, second)
        val cards = TestRoasts.mapper.readTree(first).path("cards").toString()
        assertFalse("null" in cards, cards)
        assertFalse("undefined" in cards, cards)
        assertEquals(3, TestRoasts.mapper.readTree(first).path("deck_version").asInt())
        assertFalse("상위" in cards, "전역 비율 표현을 쓰지 않는다")
    }

    @Test
    fun `인용문은 보낸 시각과 본인 라벨이 있을 때만 싣고 상대는 가린 라벨이다`() {
        val cards = resultOf(GIFT).cards.values
        val nice = cards.filterIsInstance<RecapSideTopCard>().first { card -> card.kind == RecapCardKind.NICE_TOP }
        assertEquals("고마워 진짜 덕분이야", nice.quote)
        assertEquals("2026-03-14 20:04", nice.sentAt)
        assertEquals("본인", nice.speaker)
        val naughty = cards.filterIsInstance<RecapSideTopCard>().first { card -> card.kind == RecapCardKind.NAUGHTY_TOP }
        assertNull(naughty.quote, "보낸 시각을 모르는 말풍선은 싣지 않는다")
        assertEquals("'뭐임' 38번", naughty.chipText)
        assertEquals("뭐임 남발상, 이건 변명 불가", naughty.line.spicy, "칩에 없는 숫자가 든 작가 문장은 서버 틀로 바꾼다")
        val names = cards.single<RecapGroupTableCard>().rows.map(RecapGroupRow::speaker) + cards.single<RecapSceneCard>().lines.map(RecapSceneLine::speaker)
        assertTrue(names.all { name -> name == "본인" || name.matches(Regex("상대\\d+")) }, names.toString())
        assertTrue(TestJudgmentChats.SPEAKER_NAMES.none { name -> TestRoasts.mapper.writeValueAsString(RecapResponse.from(resultOf(GIFT))).contains(name) })
    }

    @Test
    fun `컷 아래면 나쁜 아이와 석탄이고 도착 표시가 없다`() {
        val cards = resultOf(COAL).cards.values
        assertEquals(RecapJudgmentDeck.NAUGHTY, cards.single<RecapJudgmentCard>().verdictWord)
        val gift = cards.single<RecapGiftSentenceCard>()
        assertEquals("석탄", gift.giftName)
        assertNull(gift.deliveryLabel)
    }

    @Test
    fun `작가 문장을 기다리는 동안은 착한 짓 나쁜 짓 대표 카드 없이 나머지 서버 카드만 보낸다`() {
        val kinds = resultOf(GIFT, pending = true).cards.values.map(RecapCard::kind)
        assertFalse(RecapCardKind.NICE_TOP in kinds || RecapCardKind.NAUGHTY_TOP in kinds)
        assertEquals(RecapCardKind.JUDGMENT, kinds.first())
    }

    @Test
    fun `조서 집계가 없거나 심판 덱 재료가 없는 옛 결과는 덱 2판 그대로다`() {
        val legacy = resultOf(GIFT, dossier = null)
        assertEquals(RecapResult.LEGACY_DECK_VERSION, legacy.deckVersion)
        assertTrue(legacy.cards.values.none { card -> card.kind == RecapCardKind.JUDGMENT })
        val old = resultOf(GIFT, dossier = stats.copy(judgment = null))
        assertEquals(RecapResult.LEGACY_DECK_VERSION, old.deckVersion)
        assertTrue(old.cards.values.none { card -> card.kind == RecapCardKind.JUDGMENT })
    }

    @Test
    fun `공유 덱은 카드 내용 20판으로 저장해 다시 읽히고 장면은 본인 줄만 싣는다`() {
        val deck = resultOf(GIFT).toDeck()
        assertEquals(RecapDeck.REVISION, deck.revision)
        val json = TestRoasts.mapper.writeValueAsString(deck)
        val read = assertNotNull(ShareDeckReader.read(json, TestRoasts.mapper))
        assertEquals(deck.cards.convertEach { card -> card }.size, read.slides.size())
        val scene = deck.cards.convertEach { card -> card }.single { card -> card.kind.name == "SCENE_OF_YEAR" }
        assertTrue(scene.details.orEmpty().none { line -> "몇 시야" in line })
    }

    private inline fun <reified T : RecapCard> List<RecapCard>.single(): T = filterIsInstance<T>().also { found -> assertEquals(1, found.size) }.first()

    private fun resultOf(
        hundredths: Int,
        lowConfidence: String? = null,
        pending: Boolean = false,
        dossier: DossierStats? = stats,
        components: String? = null,
        evidence: List<RoastEvidence> = EVIDENCE,
    ): RecapResult {
        val components = components ?: if (lowConfidence != null) EXCLUDED_DIMENSIONS else if (hundredths >= GiftVerdict.CUT_HUNDREDTHS) GIFT_DIMENSIONS else COAL_DIMENSIONS
        val assessment = Assessment("me", "me", DataSource.KAKAO, hundredths, "판정", "한마디", components, AT, 6, lowConfidence, 50, 2, null, null)
        val gift = GiftVerdict(hundredths)
        val snapshot = ResultSnapshot("s", "me", "me", RANK, RANK, ETA, AT)
        val profile = ResultProfile.of(assessment, snapshot, ResultPopulation.of(Assessments(listOf(assessment))), PARTICIPANTS)
        val content = RoastContent.fallbackOf(gift, fallback).copy(evidence = RoastEvidences(evidence))
        return RecapResult.of(
            assessment, snapshot, profile, content.forDeck(gift, assessment.dimensionScores(), fallback), null, null, fallback,
            recapPending = pending, dossier = dossier,
        )
    }

    /** 천 단위 쉼표 개수 표시(조서 표기와 같다). */
    private object DossierFormatted {
        fun count(value: Int): String = com.santacut.domain.dossier.model.DossierFormat.amount(value.toDouble(), "개")
    }

    companion object {
        private const val GIFT = 7450
        private const val COAL = 4600
        private const val EXCLUDED_TOTAL = 7559
        private const val OLD_FORMULA_TOTAL = 6248
        private const val RANK = 3
        private const val PARTICIPANTS = 10L
        private const val GIFT_DIMENSIONS = "[90,80,70,50]"
        private const val COAL_DIMENSIONS = "[40,40,40,70]"
        private const val EXCLUDED_DIMENSIONS = "[82,70,73.5,10]"
        private val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
        private val ETA: Instant = Instant.parse("2026-12-24T17:24:00Z")
        private val EVIDENCE = listOf(
            RoastEvidence(EvidenceKind.REASON, 1, "kind_words_density", RoastChip("'고마워'", "55번"), "고마워 진짜 덕분이야", "감사장인상", "고맙다는 말을 아끼지 않음", RoastSource.AI)
                .copy(sentAt = "2026-03-14 20:04"),
            RoastEvidence(EvidenceKind.REASON, 3, "plan_offers", RoastChip("약속 제안", "19번"), "토요일 7시 강남역 ㄱ? 내가 예약할게", "약속발사상", "약속을 먼저 잡는 사람", RoastSource.AI)
                .copy(sentAt = "2026-03-16 13:56"),
            RoastEvidence(EvidenceKind.CUT, 2, "phrase_x", RoastChip("'뭐임'", "38번"), "뭐임 이게", "뭐임 남발상", "하루 120번은 뭐임을 외쳤음", RoastSource.AI),
            RoastEvidence(EvidenceKind.CUT, 4, "late_replies", RoastChip("읽씹", "27번"), "아 이제 봤다", "읽씹장인상", "읽고 답을 미룬 날이 많았음", RoastSource.AI),
        )
    }
}
