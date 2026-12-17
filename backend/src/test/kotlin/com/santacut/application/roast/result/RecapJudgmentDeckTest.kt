package com.santacut.application.roast.result

import com.santacut.TestDossiers
import com.santacut.TestJudgmentChats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.Assessments
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.GiftVerdict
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
    fun `조서 집계가 있으면 착한 짓 두 장 나쁜 짓 두 장이 맨 앞인 심판 덱 열두 장이고 덱 판은 3이며 점수 계산서 카드는 없다`() {
        val result = resultOf(GIFT)
        assertEquals(RecapJudgmentDeck.VERSION, result.deckVersion)
        assertEquals(
            listOf(
                RecapCardKind.NICE_TOP, RecapCardKind.NICE_TOP, RecapCardKind.NAUGHTY_TOP, RecapCardKind.NAUGHTY_TOP, RecapCardKind.JUDGMENT, RecapCardKind.ROOM_TITLES,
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
    fun `작가 문장을 기다리는 동안은 판정 카드 한 장만 보내 착한 짓 앞 순서가 아닌 덱이 먼저 보이지 않는다`() {
        val pending = resultOf(GIFT, pending = true)
        assertEquals(RecapJudgmentDeck.VERSION, pending.deckVersion, "완성되면 심판 덱이 올 결과는 기다리는 동안에도 덱 판이 3이다")
        assertEquals(listOf(RecapCardKind.JUDGMENT), pending.cards.values.map(RecapCard::kind))
        assertTrue(pending.refetchNeeded())
        val done = resultOf(GIFT)
        assertEquals(RecapCardKind.NICE_TOP, done.cards.values.first().kind, "완성 덱은 착한 짓 1위로 시작한다")
        assertEquals(pending.cards.values.single(), done.cards.values.single<RecapJudgmentCard>().at(0))
    }

    @Test
    fun `착한 짓 나쁜 짓 카드는 늘 비지 않은 이유가 있다`() {
        val cases = listOf(
            resultOf(GIFT), resultOf(COAL), resultOf(GIFT, evidence = emptyList()), resultOf(COAL, evidence = emptyList()),
            resultOf(GIFT, evidence = listOf(EVIDENCE[0], EVIDENCE[2])), resultOf(GIFT, evidence = EVIDENCE.map { card -> card.copy(line = "") }),
        )
        cases.forEach { result ->
            val sides = result.cards.values.filterIsInstance<RecapSideTopCard>()
            assertEquals(4, sides.size)
            sides.forEach { card ->
                assertTrue(card.reason.isNotBlank(), card.toString())
                assertFalse("null" in card.reason, card.reason)
                val chipDigits = Regex("\\d+").findAll(card.chipText.orEmpty()).map { match -> match.value }.toSet()
                assertTrue(Regex("\\d+").findAll(card.reason).all { match -> match.value in chipDigits }, "칩에 없는 숫자를 넣지 않는다: ${card.reason}")
            }
        }
    }

    @Test
    fun `이유는 작가 관찰 문장과 항목 점수로 만들고 재료가 없으면 칩이나 항목 틀로 쓴다`() {
        val withDimension = EVIDENCE.mapIndexed { at, card -> if (at == 0) card.copy(dimension = "care_empathy") else card }
        val sides = resultOf(GIFT, evidence = withDimension).cards.values.filterIsInstance<RecapSideTopCard>()
        assertEquals("고맙다는 말을 아끼지 않음. 이 행동이 공감 점수를 올렸어요.", sides[0].reason)
        assertEquals("약속을 먼저 잡는 사람. 이 행동이 착한 짓으로 산타 장부에 올랐어요.", sides[1].reason)
        assertEquals("'뭐임' 38번 기록이 나쁜 짓으로 산타 장부에 적혔어요.", sides[2].reason, "칩에 없는 숫자(120)가 든 작가 문장은 이유에 쓰지 않는다")
        val filler = resultOf(GIFT, evidence = emptyList()).cards.values.filterIsInstance<RecapSideTopCard>()
        assertEquals("산타가 대화에서 상대 기분을 살피고 챙기는 말을 높게 봐 공감 점수 90점이 나왔어요. 그래서 착한 짓으로 쳤어요.", filler[0].reason)
        assertEquals("산타가 대화에서 함께 돕고 나누는 말을 아쉽게 봐 협력 점수 50점에 그쳤어요. 그래서 나쁜 짓으로 적었어요.", filler[2].reason)
    }

    @Test
    fun `이유는 응답과 공유 덱에 실린다`() {
        val result = resultOf(GIFT)
        val json = TestRoasts.mapper.readTree(TestRoasts.mapper.writeValueAsString(RecapResponse.from(result)))
        val sides = json.path("cards").filter { card -> card.path("kind").asString() in setOf("NICE_TOP", "NAUGHTY_TOP") }
        assertEquals(4, sides.size)
        assertTrue(sides.all { card -> card.path("reason").asString().isNotBlank() })
        val deck = result.toDeck().cards.convertEach { card -> card }
        assertTrue(deck.filter { card -> card.kind.name.endsWith("_TOP") }.all { card -> !card.reason.isNullOrBlank() })
        assertTrue(deck.none { card -> card.kind.name == "SCORE_BREAKDOWN" })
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
    fun `공유 덱은 지금 카드 내용 판으로 저장해 다시 읽히고 장면은 본인 줄만 싣는다`() {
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
