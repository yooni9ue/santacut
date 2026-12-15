package com.santacut.application.roast.result

import com.santacut.TestDossiers
import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.Assessments
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.dossier.model.MessageStyle
import com.santacut.domain.ranking.model.ResultPopulation
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.ranking.model.ResultSnapshot
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatKind
import com.santacut.domain.roast.model.RoastChip
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.roast.model.RoastSource
import com.santacut.domain.share.model.RecapDeckKind
import com.santacut.domain.share.service.ShareDeckConverter
import com.santacut.presentation.roast.response.RecapCardResponses
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import java.time.Instant
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 착한 짓·나쁜 짓 리캡 덱(2026-12-15 설계 B1~B5와 "국밥처럼" 확장): 순서, 상한, 쪽, 보낸 날짜, 요약 칸, 기록 카드 고르기, 희귀도 줄. */
class RecapNiceNaughtyDeckTest {
    private val fallback = TestRoasts.catalog.fallback

    @Test
    fun `선물 덱은 숫자, 착한 짓 넷, 나쁜 짓 셋, 캐릭터, 판정, 결론 순이고 18장을 넘지 않는다`() {
        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 4) + cards(EvidenceKind.CUT, 3), numbers = NUMBERS, stats = RICH)
        val kinds = result.cards.values.map { card -> card.kind.name }

        assertEquals(
            listOf("NUMBERS", "REASON", "REASON", "REASON", "REASON", "CUT", "CUT", "CUT", "PERSONA", "VERDICT", "CONCLUSION"),
            kinds,
        )
        assertTrue(kinds.size <= RecapCards.MAX_DECK_CARDS)
        assertEquals((kinds.indices).toList(), result.cards.values.map(RecapCard::index))
    }

    @Test
    fun `컷 아래 덱은 착한 짓(살아남은 말)이 나쁜 짓(깎인 말)보다 먼저다`() {
        val result = resultOf(COAL, cards(EvidenceKind.CUT, 4) + cards(EvidenceKind.KEEP, 2), numbers = NUMBERS, stats = HEAVY)
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals(listOf("KEEP", "KEEP", "CUT", "CUT", "CUT", "CUT"), evidence.map { card -> card.kind.name })
        assertTrue(result.cards.values.size <= RecapCards.MAX_DECK_CARDS)
    }

    @Test
    fun `쪽은 종류에서 나오고 키커는 쪽 안 순번이며 쪽에 한 장이면 번호가 없다`() {
        val gift = resultOf(GIFT, cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2)).cards.values.filterIsInstance<RecapEvidenceCard>()
        val coal = resultOf(COAL, cards(EvidenceKind.CUT, 1) + cards(EvidenceKind.KEEP, 1)).cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals(listOf(RecapSide.NICE, RecapSide.NICE, RecapSide.NICE, RecapSide.NAUGHTY, RecapSide.NAUGHTY), gift.map(RecapEvidenceCard::side))
        assertEquals(listOf("착한 짓 1", "착한 짓 2", "착한 짓 3", "나쁜 짓 1", "나쁜 짓 2"), gift.map(RecapEvidenceCard::kicker))
        assertEquals(listOf(1, 2, 3, 1, 2), gift.map(RecapEvidenceCard::ordinal))
        assertEquals(listOf("착한 짓", "나쁜 짓"), coal.map(RecapEvidenceCard::kicker))
        assertEquals(listOf(RecapSide.NICE, RecapSide.NAUGHTY), coal.map(RecapEvidenceCard::side))
    }

    @Test
    fun `판정 첫 박자는 착한 짓과 나쁜 짓을 단다는 말이고 사람 판정 글자는 그대로 내년 유망주다`() {
        val coal = resultOf(COAL, cards(EvidenceKind.CUT, 1)).cards.values.filterIsInstance<RecapVerdictCard>().single()

        assertEquals("착한 짓과 나쁜 짓을 달아 봤어요", coal.teaser)
        assertEquals("내년 유망주", coal.verdict)
    }

    @Test
    fun `말풍선 카드는 저장한 보낸 시각을 싣고 통계 카드와 옛 결과는 null이다`() {
        val dated = cards(EvidenceKind.REASON, 2).mapIndexed { index, card -> if (index == 0) card.copy(sentAt = "2026-03-16 13:56") else card }
        val stat = RoastEvidence(EvidenceKind.CUT, null, "cut_stat", RoastChip("물음표 살포율", "34%"), null, "물음표장인상", "물음표로 대화를 연다.", RoastSource.AI, sentAt = "2026-01-01 00:00")
        val evidence = resultOf(GIFT, dated + stat).cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals(listOf("2026-03-16 13:56", null, null), evidence.map(RecapEvidenceCard::sentAt))
    }

    @Test
    fun `보낸 시각은 말풍선 줄 번호로 채우고 옛 content_json은 sent_at 없이도 읽힌다`() {
        val at = LocalDateTime.of(2026, 3, 16, 13, 56, 42)
        val quoted = cards(EvidenceKind.REASON, 1).single()
        val stat = quoted.copy(lineId = null, quote = null)
        val filled = RoastEvidences(listOf(quoted, stat)).withSentAt { lineId -> at.takeIf { lineId == quoted.lineId } }.toList()

        assertEquals(listOf("2026-03-16 13:56", null), filled.map(RoastEvidence::sentAt))
        val legacy = """{"kind":"reason","line_id":3,"chip_key":"k","chip":null,"quote":"말풍선","label":"상","line":"한 줄.","source":"AI"}"""
        assertNull(TestDossiers.mapper.readValue(legacy, RoastEvidence::class.java).sentAt)
        val written = TestDossiers.mapper.writeValueAsString(filled.first())
        assertTrue("\"sent_at\":\"2026-03-16 13:56\"" in written, written)
        assertFalse("sent_at" in TestDossiers.mapper.writeValueAsString(filled.last()), "모르는 시각은 저장하지 않는다")
    }

    @Test
    fun `요약 카드의 착한 짓·나쁜 짓 칸은 덱의 첫 쪽 카드 값이고 없는 쪽은 null이다`() {
        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()
        val firstNice = evidence.first { card -> card.side == RecapSide.NICE }
        val firstNaughty = evidence.first { card -> card.side == RecapSide.NAUGHTY }

        assertEquals(RecapSidePick(firstNice.label, firstNice.quote, firstNice.chipText), conclusion.bestNice)
        assertEquals(RecapSidePick(firstNaughty.label, firstNaughty.quote, firstNaughty.chipText), conclusion.worstNaughty)
        val niceOnly = resultOf(COAL, cards(EvidenceKind.KEEP, 1)).cards.values.filterIsInstance<RecapConclusionCard>().single()
        assertNotNull(niceOnly.bestNice)
        assertNull(niceOnly.worstNaughty, "나쁜 짓 카드가 없으면 그 칸은 null이다")
    }

    @Test
    fun `한 입버릇은 착한 짓·나쁜 짓이 다섯 장이어도 두 장을 넘지 않는다`() {
        val fast = RoastChip("'빨리'", "41번")
        val repeated = cards(EvidenceKind.REASON, 3).map { card -> card.copy(chipKey = "phrase_ppalli", chip = fast, quote = "빨리 와 ${card.lineId}") } +
            cards(EvidenceKind.CUT, 2).map { card -> card.copy(chipKey = "phrase_ppalli", chip = fast, quote = "빨리 정해 ${card.lineId}") }
        val base = contentOf(GiftVerdict(GIFT), repeated)
        val content = base.copy(conclusion = base.conclusion?.copy(heroChipKey = "phrase_ppalli", heroChip = fast))
        val result = resultOf(GIFT, emptyList(), base = content)

        val mentions = result.cards.values.count { card -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, "빨리") } }
        assertTrue(mentions <= RecapRepeatBudget.MAX_CARDS, result.cards.values.map { card -> card.kind.name to RecapCardTexts.of(card) }.toString())
        assertTrue(result.cards.values.any { card -> card is RecapEvidenceCard }, "앞쪽 카드는 남는다")
    }

    @Test
    fun `요약 카드의 착한 짓·나쁜 짓 칸도 되풀이 상한에 들고 넘치면 입버릇 없는 쪽 카드를 싣는다`() {
        val fast = RoastChip("'빨리'", "41번")
        val (first, second) = cards(EvidenceKind.REASON, 2)
        val evidence = listOf(first.copy(chipKey = "phrase_ppalli", chip = fast, quote = "빨리 와"), second.copy(quote = "고생 많았어")) +
            cards(EvidenceKind.CUT, 1).map { card -> card.copy(chipKey = "phrase_ppalli", chip = fast, quote = "빨리 정해") }
        val base = contentOf(GiftVerdict(GIFT), evidence)
        val content = base.copy(conclusion = base.conclusion?.copy(heroChipKey = "phrase_ppalli", heroChip = fast))
        val result = resultOf(GIFT, emptyList(), base = content)

        val decks = result.cards.values
        val mentions = decks.count { card -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, "빨리") } }
        assertTrue(mentions <= RecapRepeatBudget.MAX_CARDS, decks.map { card -> card.kind.name to RecapCardTexts.of(card) }.toString())
        val conclusion = decks.filterIsInstance<RecapConclusionCard>().single()
        assertEquals("고생 많았어", conclusion.bestNice?.quote, "착한 짓 칸은 입버릇이 없는 착한 짓 카드다")
        assertNull(conclusion.worstNaughty, "입버릇 없는 나쁜 짓 카드가 없으면 칸을 비운다")
    }

    @Test
    fun `말풍선도 칩도 없는 근거 카드는 싣지 않고 못 한 것을 짚는 카드도 싣지 않는다`() {
        val empty = RoastEvidence(EvidenceKind.CUT, null, "cut_empty", null, null, "빈상", "빈 카드.", RoastSource.AI)
        val thanks = RoastEvidence(EvidenceKind.CUT, null, "thanks_count", RoastChip("'고마워'", "0번"), null, "감사품절상", "고맙다는 말이 없다.", RoastSource.AI)
        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 1) + empty + thanks)

        assertEquals(listOf("REASON"), result.cards.values.filterIsInstance<RecapEvidenceCard>().map { card -> card.kind.name })
        assertNull(result.cards.values.filterIsInstance<RecapConclusionCard>().single().worstNaughty)
    }

    @Test
    fun `2026-12-15 오너 요구 - 기록 카드 없이 숫자 카드 한 장이 입버릇 TOP 5와 시간대 한 줄을 함께 싣는다`() {
        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 1), numbers = NUMBERS, stats = RICH)
        val all = RICH.cards(true, 0, Int.MAX_VALUE).toList()
        val habit = all.first { stat -> stat.kind == RecapStatKind.HABIT }
        val time = all.first { stat -> stat.kind == RecapStatKind.TIME }
        val numbers = result.cards.values.filterIsInstance<RecapNumbersCard>().single()

        assertTrue(result.cards.values.none { card -> card is RecapStatCard }, result.cards.values.map { card -> card.kind.name }.toString())
        assertEquals(0, numbers.index)
        assertEquals(habit.ranking, numbers.ranking)
        assertTrue(numbers.ranking.isNotEmpty())
        assertEquals(time.bigValue, numbers.peakValue)
        assertEquals(time.bigValue + listOfNotNull(time.caption).joinToString("") { caption -> " · $caption" }, numbers.peakLine)
        assertEquals("bar24", numbers.chart?.type)
        assertTrue(numbers.details.size <= RecapNumbersCard.MAX_DETAILS, numbers.details.toString())
    }

    @Test
    fun `입버릇·시간대 기록이 없으면 숫자 카드는 순위와 시간대 칸이 빈 옛 숫자 카드다`() {
        val numbers = resultOf(GIFT, cards(EvidenceKind.REASON, 1), numbers = NUMBERS).cards.values.filterIsInstance<RecapNumbersCard>().single()

        assertTrue(numbers.ranking.isEmpty())
        assertNull(numbers.peakValue)
        assertNull(numbers.peakLine)
        assertNull(numbers.chart)
    }

    @Test
    fun `기록 재료가 없거나 큰 값이 빈 기록 카드는 싣지 않는다`() {
        val none = resultOf(GIFT, cards(EvidenceKind.REASON, 1), numbers = NUMBERS)
        val stat = HEAVY.cards(true, 0, Int.MAX_VALUE).toList().first { found -> found.kind == RecapStatKind.TIME }

        assertTrue(none.cards.values.none { card -> card is RecapStatCard })
        assertTrue(stat.isShowable())
        assertFalse(stat.copy(bigValue = " ").isShowable())
        assertFalse(stat.copy(caption = null, comparison = null, secondaryLine = null, santaAside = "").isShowable())
    }

    @Test
    fun `말수 적은 사람은 착한 짓·나쁜 짓 다섯 장에 기록 카드를 더해도 12장을 넘지 않는다`() {
        val result = resultOf(GIFT, cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2), numbers = QUIET, stats = TestRecapStats.builderOf(TestRecapStats.quiet))

        assertTrue(result.cards.values.size <= RecapCards.MAX_QUIET_DECK_CARDS, result.cards.values.map { card -> card.kind.name }.toString())
        assertEquals(5, result.cards.values.count { card -> card is RecapEvidenceCard })
    }

    @Test
    fun `희귀도 줄은 참가자 수와 같은 유형 비율이 모두 있을 때만 만든다`() {
        assertEquals("참가자 1,204명 중 12%가 같은 유형", RecapPersonaCard.rarityLineOf(1_204, 12))
        assertNull(RecapPersonaCard.rarityLineOf(1_204, null))
        assertNull(RecapPersonaCard.rarityLineOf(0, 12))
        val persona = resultOf(GIFT, cards(EvidenceKind.REASON, 1), numbers = NUMBERS, stats = HEAVY).cards.values.filterIsInstance<RecapPersonaCard>().single()
        assertNull(persona.archetypeSharePercent, "참가자가 모자라면 유형 비율이 없다")
        assertNull(persona.rarityLine)
    }

    @Test
    fun `리캡 응답 JSON 어디에도 null이나 undefined라는 글자가 값으로 찍히지 않는다`() {
        val decks = listOf(
            resultOf(GIFT, cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2), numbers = NUMBERS, stats = RICH),
            resultOf(COAL, cards(EvidenceKind.CUT, 3) + cards(EvidenceKind.KEEP, 1), numbers = QUIET, stats = TestRecapStats.builderOf(TestRecapStats.quiet)),
            resultOf(COAL, emptyList()),
        )

        decks.forEach { result ->
            val tree = TestDossiers.mapper.valueToTree<JsonNode>(RecapCardResponses.from(result))
            val texts = stringsOf(tree) + stringsOf(TestDossiers.mapper.valueToTree(result.toDeck()))
            assertTrue(texts.none { text -> "null" in text || "undefined" in text }, texts.toString())
        }
    }

    @Test
    fun `공유 스냅숏은 쪽, 보낸 날짜, 요약 칸을 싣고 공개 페이지 키커에 순번을 겹쳐 붙이지 않는다`() {
        val dated = cards(EvidenceKind.REASON, 2).map { card -> card.copy(sentAt = "2026-03-16 13:56") } + cards(EvidenceKind.CUT, 2)
        val deck = resultOf(GIFT, dated).toDeck()
        val shared = deck.cards.convertEach { card -> card }

        assertEquals(listOf("NICE", "NICE", "NAUGHTY", "NAUGHTY"), shared.mapNotNull { card -> card.side })
        assertEquals(listOf("2026-03-16 13:56", "2026-03-16 13:56"), shared.mapNotNull { card -> card.sentAt })
        val conclusion = shared.single { card -> card.kind == RecapDeckKind.CONCLUSION }
        assertEquals("산타인정상", conclusion.bestNice?.label)
        assertEquals("말풍선 0", conclusion.worstNaughty?.quote)
        val html = ShareDeckConverter.of(deck).slides.cardsHtml()
        assertTrue(listOf("착한 짓 1", "착한 짓 2", "나쁜 짓 1", "나쁜 짓 2").all { label -> label in html }, html)
        assertFalse("착한 짓 2 2" in html || "나쁜 짓 2 2" in html, "순번을 두 번 붙이지 않는다")
    }

    private fun stringsOf(node: JsonNode): List<String> = when {
        node.isString -> listOf(node.asString())
        node.isArray || node.isObject -> node.values().flatMap(::stringsOf) + node.propertyNames().toList()
        else -> emptyList()
    }

    private fun resultOf(
        hundredths: Int,
        evidence: List<RoastEvidence>,
        numbers: RecapNumbers? = null,
        stats: RecapStatBuilder? = null,
        base: RoastContent? = null,
    ): RecapResult {
        val assessment = Assessment("me", "me", DataSource.KAKAO, hundredths, "판정", "한마디", if (hundredths >= GIFT) GIFT_DIMENSIONS else COAL_DIMENSIONS, AT, 6, null, 50, 2, null, null)
        val gift = GiftVerdict(hundredths)
        val snapshot = ResultSnapshot("s", "me", "me", RANK, RANK, AT, AT)
        val profile = ResultProfile.of(assessment, snapshot, ResultPopulation.of(Assessments(listOf(assessment))), PARTICIPANTS)
        val content = (base ?: contentOf(gift, evidence)).forDeck(gift, assessment.dimensionScores(), fallback)
        return RecapResult.of(assessment, snapshot, profile, content, numbers, stats, fallback)
    }

    private fun contentOf(gift: GiftVerdict, evidence: List<RoastEvidence>): RoastContent =
        RoastContent.fallbackOf(gift, fallback).copy(evidence = RoastEvidences(evidence))

    private fun cards(kind: EvidenceKind, count: Int): List<RoastEvidence> = List(count) { index ->
        RoastEvidence(kind, index + 1, "${kind.key}_$index", RoastChip("칩", "${index + 1}번"), "말풍선 $index", "산타인정상", "산타도 인정한다.", RoastSource.AI)
    }

    companion object {
        private const val GIFT = 7373
        private const val COAL = 4200
        private const val RANK = 3
        private const val PARTICIPANTS = 10L
        private const val GIFT_DIMENSIONS = "[90,80,70,50]"
        private const val COAL_DIMENSIONS = "[40,40,40,70]"
        private val NUMBERS = RecapNumbers(3_412, null, 23)
        private val QUIET = RecapNumbers(124, null, 2)
        private val HEAVY: RecapStatBuilder by lazy { TestRecapStats.builderOf(TestRecapStats.heavy) }
        private val RICH: RecapStatBuilder by lazy {
            TestRecapStats.builderOf(TestRecapStats.heavy.copy(style = MessageStyle(40.0, 0.05, 6.0, 40, 0.45, 0.35, 900)))
        }
        private val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
    }
}
