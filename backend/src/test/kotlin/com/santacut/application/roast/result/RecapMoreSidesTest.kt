package com.santacut.application.roast.result

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.Assessments
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.ranking.model.ResultPopulation
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.ranking.model.ResultSnapshot
import com.santacut.domain.roast.model.ChipDirection
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RoastChip
import com.santacut.domain.roast.model.RoastChipFact
import com.santacut.domain.roast.model.RoastChipFacts
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.roast.model.RoastSlots
import com.santacut.domain.roast.model.RoastSource
import com.santacut.domain.share.model.RecapDeck
import com.santacut.domain.share.model.RecapDeckKind
import com.santacut.presentation.roast.response.RecapCardResponses
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 착한 짓·나쁜 짓 쪽마다 네 장(2026-12-15 오너 요구 "착한 짓 나쁜 짓 항목 더 추가하면 안 되나"): 저장·작가 상한, 쪽 나누기, 서버 카드 후보로 채우기,
 * 숫자를 지어내지 않기, 결론 카드 요약 목록(top_nice, top_naughty), 옛 스냅숏 읽기.
 */
class RecapMoreSidesTest {
    private val fallback = TestRoasts.catalog.fallback

    @Test
    fun `저장 상한은 쪽마다 네 장이고 리캡 덱 근거 카드는 여덟 장까지다`() {
        assertEquals(4, RoastEvidences.MAX_PER_SIDE)
        assertEquals(8, RoastEvidences.RECAP_CARDS)
        assertEquals(listOf(4, 4, 0), EvidenceKind.entries.map { kind -> RoastEvidences.limitOf(kind, true) })
        assertEquals(listOf(0, 4, 4), EvidenceKind.entries.map { kind -> RoastEvidences.limitOf(kind, false) })
    }

    @Test
    fun `작가 슬롯은 넉넉한 사람에게 쪽마다 네 장까지 늘고 여덟 장을 넘지 않는다`() {
        assertEquals(8, RoastSlots.MAX_CARDS)
        assertEquals(RoastSlots(4, 4, 0), RoastSlots(1, 2, 0).raisedTo(RoastSlots.MAX_CARDS))
        assertEquals(RoastSlots(0, 4, 4), RoastSlots(0, 3, 1).raisedTo(RoastSlots.MAX_CARDS))
        assertEquals(RoastSlots(4, 2, 0), RoastSlots(1, 2, 0).raisedTo(6))
        assertEquals(RoastSlots(0, 4, 2), RoastSlots(0, 3, 1).raisedTo(6))
        assertEquals(RoastSlots(4, 4, 0), RoastSlots(4, 4, 0).cappedAt(RoastSlots.MAX_CARDS))
    }

    @Test
    fun `작가 카드가 쪽마다 다섯 장이어도 리캡 덱은 착한 짓 네 장 다음 나쁜 짓 네 장이다`() {
        val gift = resultOf(GIFT, cards(EvidenceKind.REASON, 5) + cards(EvidenceKind.CUT, 5))
        val coal = resultOf(COAL, cards(EvidenceKind.CUT, 5) + cards(EvidenceKind.KEEP, 5))

        val giftCards = gift.cards.values.filterIsInstance<RecapEvidenceCard>()
        assertEquals(List(4) { RecapSide.NICE } + List(4) { RecapSide.NAUGHTY }, giftCards.map(RecapEvidenceCard::side))
        assertEquals(List(4) { "REASON" } + List(4) { "CUT" }, giftCards.map { card -> card.kind.name })
        val coalCards = coal.cards.values.filterIsInstance<RecapEvidenceCard>()
        assertEquals(List(4) { "KEEP" } + List(4) { "CUT" }, coalCards.map { card -> card.kind.name })
        assertTrue(gift.cards.values.size <= RecapCards.MAX_DECK_CARDS)
        assertEquals(18, RecapCards.MAX_DECK_CARDS)
        assertEquals(14, RecapCards.MAX_QUIET_DECK_CARDS)
    }

    @Test
    fun `쪽마다 모자란 자리는 서버 카드 후보로 채우고 재료가 모자라면 덜 싣는다`() {
        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 2) + cards(EvidenceKind.CUT, 1), CHIP_FACTS.sideSpares(true, fallback))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals(listOf(RecapSide.NICE, RecapSide.NICE, RecapSide.NICE, RecapSide.NAUGHTY, RecapSide.NAUGHTY, RecapSide.NAUGHTY), evidence.map(RecapEvidenceCard::side))
        assertEquals(listOf("따뜻한 말 41번"), evidence.filter { card -> card.side == RecapSide.NICE }.drop(2).map(RecapEvidenceCard::chipText))
        assertEquals(
            setOf("물음표 살포율 133개 · 43.6%", "짧은 말풍선 212개 · 51.0%"),
            evidence.filter { card -> card.side == RecapSide.NAUGHTY }.drop(1).map(RecapEvidenceCard::chipText).toSet(),
        )
    }

    @Test
    fun `서버 카드 후보는 쪽마다 다섯 장까지이고 센 칩만 써서 0번과 적은 쪽 칩과 숫자를 지어내지 않는다`() {
        val spares = MANY_GOOD.sideSpares(true, fallback).toList()

        assertEquals(5, RoastChipFacts.SPARES_PER_SIDE)
        assertEquals(5, spares.count { card -> card.kind.isNice() })
        spares.forEach { card -> assertEquals(MANY_GOOD.find(card.chipKey)?.chip, card.chip, "칩 값은 서버가 센 그대로다") }
        assertTrue(spares.none { card -> card.chip?.count() == 0 || card.chip?.isLowSide() == true }, spares.toString())

        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 1) + cards(EvidenceKind.CUT, 1), MANY_GOOD.sideSpares(true, fallback))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()
        assertEquals(4, evidence.count { card -> card.side == RecapSide.NICE }, "쪽 상한까지만 채운다")
        assertEquals(1, evidence.count { card -> card.side == RecapSide.NAUGHTY }, "나쁜 쪽 칩이 없으면 나쁜 짓을 지어내지 않는다")
        val shownChips = evidence.mapNotNull(RecapEvidenceCard::chipText)
        assertEquals(shownChips.distinct(), shownChips, "같은 칩을 두 장에 싣지 않는다")
    }

    @Test
    fun `결론 카드는 쪽마다 덱 순서로 세 개까지 요약 목록을 싣고 응답과 공유 스냅숏에도 들어간다`() {
        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 4) + cards(EvidenceKind.CUT, 2))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertEquals(evidence.filter { card -> card.side == RecapSide.NICE }.take(3).map(RecapEvidenceCard::toPick), conclusion.topNice)
        assertEquals(evidence.filter { card -> card.side == RecapSide.NAUGHTY }.map(RecapEvidenceCard::toPick), conclusion.topNaughty)
        assertEquals(conclusion.bestNice, conclusion.topNice.first())
        assertEquals(conclusion.worstNaughty, conclusion.topNaughty.first())

        val json = TestRoasts.mapper.valueToTree<JsonNode>(RecapCardResponses.from(result))
        val node = json.values().first { card -> card.path("kind").asString() == "CONCLUSION" }
        assertEquals(3, node.path("top_nice").size())
        assertEquals(2, node.path("top_naughty").size())
        assertEquals(conclusion.topNice.first().chipText, node.path("top_nice").get(0).path("chip_text").asString())
        assertTrue(node.path("top_nice").get(0).has("label") && node.path("top_nice").get(0).has("quote"))

        val deck = result.toDeck()
        val shared = deck.cards.convertEach { card -> card }.single { card -> card.kind == RecapDeckKind.CONCLUSION }
        assertEquals(conclusion.topNice.map(RecapSidePick::toDeck), shared.topNice)
        assertEquals(conclusion.topNaughty.map(RecapSidePick::toDeck), shared.topNaughty)
        assertEquals(19, RecapDeck.REVISION)
        assertEquals(RecapDeck.REVISION, deck.revision)
    }

    @Test
    fun `쪽 카드가 없으면 요약 목록은 비어 있다`() {
        val conclusion = resultOf(GIFT, cards(EvidenceKind.REASON, 2), RoastEvidences.EMPTY).cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertEquals(2, conclusion.topNice.size)
        assertTrue(conclusion.topNaughty.isEmpty())
    }

    @Test
    fun `옛 공유 스냅숏(18판)은 요약 목록 없이 읽히고 옛 판으로 본다`() {
        val legacy = """{"version":2,"skin":"GIFT","revision":18,"cards":[{"index":0,"kind":"CONCLUSION","scoreText":"73.73","verdict":"착한 아이","passed":true,""" +
            """"bestNice":{"label":"우산상","quote":"우산 챙겨"}}]}"""
        val root = TestRoasts.mapper.readTree(legacy)

        val card = RecapDeck.from(root, TestRoasts.mapper).cards.convertEach { found -> found }.single()
        assertEquals("우산상", card.bestNice?.label)
        assertNull(card.topNice)
        assertNull(card.topNaughty)
        assertTrue(RecapDeck.isStale(root))
    }

    private fun resultOf(hundredths: Int, evidence: List<RoastEvidence>, spares: RoastEvidences = RoastEvidences.EMPTY): RecapResult {
        val assessment = Assessment("me", "me", DataSource.KAKAO, hundredths, "판정", "한마디", if (hundredths >= GIFT) GIFT_DIMENSIONS else COAL_DIMENSIONS, AT, 6, null, 50, 2, null, null)
        val gift = GiftVerdict(hundredths)
        val snapshot = ResultSnapshot("s", "me", "me", RANK, RANK, AT, AT)
        val profile = ResultProfile.of(assessment, snapshot, ResultPopulation.of(Assessments(listOf(assessment))), PARTICIPANTS)
        val stored: RoastContent = RoastContent.fallbackOf(gift, fallback).copy(evidence = RoastEvidences(evidence), spares = spares)
        return RecapResult.of(assessment, snapshot, profile, stored.forDeck(gift, assessment.dimensionScores(), fallback), null, null, fallback)
    }

    /** 말풍선·상 이름·칩 숫자가 카드마다 다른 작가 카드 [count]장. 덱 되풀이 상한이 같은 낱말·숫자로 카드를 빼지 않게 한다. */
    private fun cards(kind: EvidenceKind, count: Int): List<RoastEvidence> = List(count) { index ->
        val at = kind.ordinal * KIND_STRIDE + index
        val (quote, label) = SCENES[at]
        RoastEvidence(kind, at + 1, "${kind.key}_$index", RoastChip("칩", "${at + CHIP_BASE}번"), quote, label, "$label 기록함.", RoastSource.AI)
    }

    companion object {
        private const val GIFT = 7373
        private const val COAL = 4200
        private const val RANK = 3
        private const val PARTICIPANTS = 10L
        private const val KIND_STRIDE = 5
        private const val CHIP_BASE = 11
        private const val GIFT_DIMENSIONS = "[90,80,70,50]"
        private const val COAL_DIMENSIONS = "[40,40,40,70]"
        private val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")

        private val SCENES = listOf(
            "우산 챙겨" to "우산상", "김밥 사 갈게" to "김밥상", "버스 놓침" to "버스상", "택배 왔어" to "택배상", "회의 미뤄" to "회의상",
            "커피 쏜다" to "커피상", "숙제 끝" to "숙제상", "영화 예매함" to "영화상", "고양이 밥" to "고양이상", "운동 가자" to "운동상",
            "라면 끓임" to "라면상", "자전거 탐" to "자전거상", "빨래 개기" to "빨래상", "화분 물" to "화분상", "편지 씀" to "편지상",
        )

        private val CHIP_FACTS = RoastChipFacts(
            listOf(
                RoastChipFact("question_ratio", RoastChip("물음표 살포율", "133개 · 43.6%"), ChipDirection.BAD),
                RoastChipFact("thanks_count", RoastChip("'고마워'", "0번"), ChipDirection.BAD),
                RoastChipFact("kind_words_density", RoastChip("따뜻한 말", "41번"), ChipDirection.GOOD),
                RoastChipFact("laugh_density_low", RoastChip("ㅋ 밀도", "2%", low = true), ChipDirection.GOOD),
                RoastChipFact("short_ratio", RoastChip("짧은 말풍선", "212개 · 51.0%"), ChipDirection.BAD),
            ),
        )

        private val MANY_GOOD = RoastChipFacts(
            listOf(
                RoastChipFact("kind_words_density", RoastChip("따뜻한 말", "41번"), ChipDirection.GOOD),
                RoastChipFact("praise_words", RoastChip("칭찬", "33번"), ChipDirection.GOOD),
                RoastChipFact("cheer_words", RoastChip("응원", "27번"), ChipDirection.GOOD),
                RoastChipFact("agree_words", RoastChip("수긍", "52번"), ChipDirection.GOOD),
                RoastChipFact("help_words", RoastChip("도와주기", "19번"), ChipDirection.GOOD),
                RoastChipFact("fast_reply", RoastChip("빠른 답장", "3분"), ChipDirection.GOOD),
                RoastChipFact("zero_good", RoastChip("'수고'", "0번"), ChipDirection.GOOD),
            ),
        )
    }
}
