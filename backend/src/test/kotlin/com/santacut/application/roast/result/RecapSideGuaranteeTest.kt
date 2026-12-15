package com.santacut.application.roast.result

import com.santacut.TestDossiers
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
import com.santacut.domain.roast.model.RoastFact
import com.santacut.domain.roast.model.RoastFacts
import com.santacut.domain.roast.model.RoastInput
import com.santacut.domain.roast.model.RoastSheet
import com.santacut.domain.roast.model.RoastSource
import com.santacut.domain.share.model.RecapDeck
import com.santacut.domain.share.model.RecapDeckKind
import com.santacut.presentation.roast.response.RecapCardResponses
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 착한 짓·나쁜 짓 쪽 규칙과 한 장씩 보장(2026-12-15 운영 피드백: "리캡 내용 별론데", 나쁜 짓 0장 덱과 착한 짓에 찍힌 물음표 살포율),
 * 판정·결론 카드의 선물 여부와 도착 표시.
 */
class RecapSideGuaranteeTest {
    private val fallback = TestRoasts.catalog.fallback

    @Test
    fun `물음표 살포율과 짧은 말풍선이 많은 쪽은 나쁜 짓 칩이라 착한 짓 카드에 쓰지 못한다`() {
        val specs = TestRoasts.catalog.facts
        listOf("question_ratio", "short_ratio").forEach { key ->
            val spec = assertNotNull(specs.find(key))
            assertEquals(listOf(ChipDirection.BAD, ChipDirection.BAD), spec.directions.takeLast(2), key)
            assertFalse(ChipDirection.BAD.allows(EvidenceKind.REASON))
            assertFalse(ChipDirection.BAD.allows(EvidenceKind.KEEP))
        }
        assertEquals(listOf(ChipDirection.GOOD, ChipDirection.GOOD), assertNotNull(specs.find("kind_words_density")).directions.takeLast(2))
    }

    @Test
    fun `저장한 착한 짓 카드의 칩이 지금 나쁜 쪽이면 조회 때 빼고 사실 후보에 없는 칩은 그대로 둔다`() {
        val question = nice("question_ratio", RoastChip("물음표 살포율", "133개 · 43.6%"))
        val warm = nice("kind_words_density", RoastChip("따뜻한 말", "41번"))
        val dimension = nice("dimension_care_empathy", RoastChip("공감 점수", "90점"))
        val cut = question.copy(kind = EvidenceKind.CUT)

        val kept = RoastEvidences(listOf(question, warm, dimension, cut)).withinPolarity(FACTS).toList()

        assertEquals(listOf(warm, dimension, cut), kept)
    }

    @Test
    fun `저장할 때 덱 카드가 쓰지 않은 칩으로 쪽이 맞는 서버 카드 후보를 만들고 말풍선은 본인 줄에서만 붙인다`() {
        val brief = TestRoasts.brief(TestDossiers.selves(List(BRIEF_MESSAGES) { index -> BRIEF_TEXTS[index % BRIEF_TEXTS.size] }, minutesApart = 7))
        val content = RoastSheet.EMPTY.toContent(brief, fallback, TestRoasts.catalog.rules)
        val stored = assertNotNull(content.spares).toList()
        val spares = brief.sideSpares(fallback, RoastEvidences.EMPTY).toList()

        assertTrue(spares.isNotEmpty(), brief.facts.keys().toString())
        spares.forEach { card ->
            val direction = assertNotNull(brief.directionOf(card.chipKey), card.chipKey)
            assertEquals(if (card.kind.isNice()) ChipDirection.GOOD else ChipDirection.BAD, direction, card.chipKey)
            assertEquals(brief.facts.find(card.chipKey)?.chip, card.chip, "칩 값은 서버가 센 그대로다")
            card.quote?.let { quote -> assertTrue(BRIEF_TEXTS.any { text -> quote.trimEnd('…') in text }, quote) }
        }
        assertTrue(spares.any { card -> card.kind == EvidenceKind.CUT } && spares.any { card -> card.kind.isNice() }, spares.toString())
        assertTrue(stored.none { card -> card.chipKey in content.evidence.chipKeys() }, "덱 카드가 쓴 칩은 후보로 다시 쓰지 않는다")
        val written = TestRoasts.mapper.writeValueAsString(content)
        assertTrue("\"spare_evidence\"" in written)
        assertNull(TestRoasts.mapper.readValue(written.replace("\"spare_evidence\"", "\"unknown_field\""), RoastContent::class.java).spares, "옛 결과는 후보 없이 읽힌다")
    }

    @Test
    fun `작가 입력은 착한 짓·나쁜 짓 칩 쪽 규칙을 싣는다`() {
        val brief = TestRoasts.brief(TestDossiers.selves(List(BRIEF_MESSAGES) { index -> BRIEF_TEXTS[index % BRIEF_TEXTS.size] }, minutesApart = 7))
        val input = TestRoasts.mapper.readTree(brief.inputText(TestRoasts.mapper))

        assertEquals(RoastInput.SIDE_RULE, input.path("side_rule").asString())
        assertTrue("물음표 살포" in RoastInput.SIDE_RULE && "kinds" in RoastInput.SIDE_RULE)
    }

    @Test
    fun `서버 카드 후보는 착한 짓에 좋은 쪽 칩만, 나쁜 짓에 나쁜 쪽 칩만 쓰고 칩 값은 센 그대로다`() {
        val spares = CHIP_FACTS.sideSpares(true, fallback).toList()

        val nice = spares.filter { card -> card.kind.isNice() }
        val naughty = spares.filter { card -> card.kind == EvidenceKind.CUT }
        assertEquals(listOf(EvidenceKind.REASON), nice.map(RoastEvidence::kind).distinct())
        assertEquals(setOf("kind_words_density"), nice.map(RoastEvidence::chipKey).toSet())
        assertEquals(setOf("question_ratio", "short_ratio"), naughty.map(RoastEvidence::chipKey).toSet())
        spares.forEach { card -> assertEquals(CHIP_FACTS.find(card.chipKey)?.chip, card.chip, "칩 숫자를 만들지 않는다") }
        assertTrue(spares.none { card -> card.chipKey in setOf("phrase_either", "thanks_count", "laugh_density_low", "month_ratio") }, spares.toString())
        assertTrue(spares.all { card -> card.source == RoastSource.FALLBACK && card.label.isNotBlank() })
        assertEquals(listOf(EvidenceKind.KEEP), CHIP_FACTS.sideSpares(false, fallback).toList().filter { card -> card.kind.isNice() }.map(RoastEvidence::kind).distinct())
    }

    @Test
    fun `선물 덱에 나쁜 짓 카드가 없으면 나쁜 쪽 칩 서버 카드로 있는 만큼 채우고 결론 나쁜 짓 칸도 찬다`() {
        val result = resultOf(GIFT, quoted(EvidenceKind.REASON, 3), spares = CHIP_FACTS.sideSpares(true, fallback))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()
        val naughty = evidence.filter { card -> card.side == RecapSide.NAUGHTY }

        assertEquals(listOf("물음표 살포율 133개 · 43.6%", "짧은 말풍선 212개 · 51.0%"), naughty.map(RecapEvidenceCard::chipText), evidence.map(RecapEvidenceCard::kind).toString())
        assertTrue(naughty.all { card -> card.quote == null }, "조회 때 만든 후보는 말풍선 없이 칩만이다")
        assertEquals(List(4) { RecapSide.NICE } + List(2) { RecapSide.NAUGHTY }, evidence.map(RecapEvidenceCard::side), "착한 짓도 좋은 쪽 칩 후보로 네 장까지 찬다")
        assertNotNull(result.cards.values.filterIsInstance<RecapConclusionCard>().single().worstNaughty)
    }

    @Test
    fun `컷 아래 덱에 착한 짓 카드가 없으면 좋은 쪽 칩 서버 카드로 살아남은 말을 앞에 채운다`() {
        val result = resultOf(COAL, quoted(EvidenceKind.CUT, 2), spares = CHIP_FACTS.sideSpares(false, fallback))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals(listOf("KEEP", "CUT", "CUT", "CUT", "CUT"), evidence.map { card -> card.kind.name }, "나쁜 짓도 나쁜 쪽 칩 후보로 네 장까지 찬다")
        assertEquals("따뜻한 말 41번", evidence.first().chipText)
        assertNotNull(result.cards.values.filterIsInstance<RecapConclusionCard>().single().bestNice)
    }

    @Test
    fun `서버 카드 후보가 없으면(조서 집계 없음) 덱을 지어내지 않는다`() {
        val result = resultOf(GIFT, quoted(EvidenceKind.REASON, 2), spares = RoastEvidences.EMPTY)

        assertTrue(result.cards.values.filterIsInstance<RecapEvidenceCard>().none { card -> card.side == RecapSide.NAUGHTY })
    }

    @Test
    fun `대표 말 상한은 하나뿐인 나쁜 짓 카드보다 쪽에 여러 장인 착한 짓 카드를 먼저 뺀다`() {
        val fast = RoastChip("'빨리'", "41번")
        val reasons = quoted(EvidenceKind.REASON, 3).map { card -> card.copy(chipKey = "phrase_ppalli", chip = fast, quote = "빨리 와 ${card.lineId}") }
        val cut = quoted(EvidenceKind.CUT, 1).map { card -> card.copy(chipKey = "phrase_ppalli_cut", chip = fast, quote = "빨리 정해") }
        val base = contentOf(GiftVerdict(GIFT), reasons + cut)
        val content = base.copy(conclusion = base.conclusion?.copy(heroChipKey = "phrase_ppalli", heroChip = fast))
        val cards = resultOf(GIFT, emptyList(), base = content).cards.values

        val mentions = cards.count { card -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, "빨리") } }
        assertTrue(mentions <= RecapRepeatBudget.MAX_CARDS, cards.map { card -> card.kind.name to RecapCardTexts.of(card) }.toString())
        assertEquals(1, cards.filterIsInstance<RecapEvidenceCard>().count { card -> card.side == RecapSide.NAUGHTY }, "하나뿐인 나쁜 짓 카드는 남는다")
    }

    @Test
    fun `판정·결론 카드는 선물 여부와 도착 표시를 싣고 공유 스냅숏에도 들어간다`() {
        val gift = resultOf(GIFT, quoted(EvidenceKind.REASON, 1) + quoted(EvidenceKind.CUT, 1), eta = ETA)
        val verdict = gift.cards.values.filterIsInstance<RecapVerdictCard>().single()
        val conclusion = gift.cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertTrue(verdict.giftEligible)
        assertTrue(conclusion.giftEligible)
        assertNotNull(verdict.deliveryLabel)
        assertEquals(verdict.deliveryLabel, conclusion.deliveryLabel)
        val shared = gift.toDeck().cards.convertEach { card -> card }
        listOf(RecapDeckKind.VERDICT, RecapDeckKind.CONCLUSION).forEach { kind ->
            val card = shared.single { found -> found.kind == kind }
            assertEquals(true, card.giftEligible)
            assertEquals(verdict.deliveryLabel, card.deliveryLabel)
        }
        assertEquals(RecapDeck.REVISION, gift.toDeck().revision)
        assertEquals(20, RecapDeck.REVISION)
        val json = TestRoasts.mapper.valueToTree<JsonNode>(RecapCardResponses.from(gift))
        val conclusionJson = json.values().first { node -> node.path("kind").asString() == "CONCLUSION" }
        assertTrue(conclusionJson.path("gift_eligible").asBoolean())
        assertEquals(verdict.deliveryLabel, conclusionJson.path("delivery_label").asString())
        assertTrue(json.values().first { node -> node.path("kind").asString() == "VERDICT" }.path("gift_eligible").asBoolean())

        val coal = resultOf(COAL, quoted(EvidenceKind.CUT, 1) + quoted(EvidenceKind.KEEP, 1), eta = ETA)
        val coalConclusion = coal.cards.values.filterIsInstance<RecapConclusionCard>().single()
        assertFalse(coalConclusion.giftEligible)
        assertNull(coalConclusion.deliveryLabel, "컷 아래면 도착 표시가 없다")
    }

    @Test
    fun `옛 공유 스냅숏(17판)은 새 필드 없이도 읽히고 옛 판으로 본다`() {
        val legacy = """{"version":2,"skin":"GIFT","revision":17,"cards":[{"index":0,"kind":"VERDICT","scoreText":"73.73","verdict":"착한 아이","passed":true}]}"""
        val root = TestRoasts.mapper.readTree(legacy)

        val deck = RecapDeck.from(root, TestRoasts.mapper)
        val card = deck.cards.convertEach { found -> found }.single()
        assertNull(card.giftEligible)
        assertNull(card.deliveryLabel)
        assertTrue(RecapDeck.isStale(root))
    }

    private fun resultOf(
        hundredths: Int,
        evidence: List<RoastEvidence>,
        spares: RoastEvidences? = null,
        base: RoastContent? = null,
        eta: Instant? = null,
    ): RecapResult {
        val assessment = Assessment("me", "me", DataSource.KAKAO, hundredths, "판정", "한마디", if (hundredths >= GIFT) GIFT_DIMENSIONS else COAL_DIMENSIONS, AT, 6, null, 50, 2, null, null)
        val gift = GiftVerdict(hundredths)
        val snapshot = ResultSnapshot("s", "me", "me", RANK, RANK, eta ?: AT, AT)
        val profile = ResultProfile.of(assessment, snapshot, ResultPopulation.of(Assessments(listOf(assessment))), PARTICIPANTS)
        val stored = (base ?: contentOf(gift, evidence)).copy(spares = spares ?: base?.spares)
        return RecapResult.of(assessment, snapshot, profile, stored.forDeck(gift, assessment.dimensionScores(), fallback), null, null, fallback)
    }

    private fun contentOf(gift: GiftVerdict, evidence: List<RoastEvidence>): RoastContent =
        RoastContent.fallbackOf(gift, fallback).copy(evidence = RoastEvidences(evidence))

    private fun nice(key: String, chip: RoastChip): RoastEvidence =
        RoastEvidence(EvidenceKind.REASON, null, key, chip, null, "산타인정상", "산타도 인정한다.", RoastSource.AI)

    private fun quoted(kind: EvidenceKind, count: Int): List<RoastEvidence> = List(count) { index ->
        RoastEvidence(kind, index + 1, "${kind.key}_$index", RoastChip("칩", "${index + 1}번"), "말풍선 $index", "산타인정상", "산타도 인정한다.", RoastSource.AI)
    }

    companion object {
        private const val GIFT = 7373
        private const val COAL = 4200
        private const val RANK = 3
        private const val PARTICIPANTS = 10L
        private const val GIFT_DIMENSIONS = "[90,80,70,50]"
        private const val COAL_DIMENSIONS = "[40,40,40,70]"
        private val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
        private const val BRIEF_MESSAGES = 120
        private val BRIEF_TEXTS = listOf(
            "오늘 회의 몇 시야?", "다들 어디쯤이야?", "수고 많았어 진짜 고마워", "ㅇㅇ", "넵", "이거 누가 정했어?", "고생했어 덕분에 살았다",
            "내일 몇 시에 봐?", "ㅋㅋ", "응", "도와줘서 고마워", "저녁 뭐 먹을래?",
        )
        private val ETA: Instant = Instant.parse("2026-12-24T18:30:00Z")

        private val FACTS = RoastFacts(
            listOf(
                fact("question_ratio", RoastChip("물음표 살포율", "133개 · 43.6%"), ChipDirection.BAD),
                fact("kind_words_density", RoastChip("따뜻한 말", "41번"), ChipDirection.GOOD),
            ),
        )

        private val CHIP_FACTS = RoastChipFacts(
            listOf(
                RoastChipFact("phrase_either", RoastChip("'출발'", "12번"), ChipDirection.EITHER),
                RoastChipFact("question_ratio", RoastChip("물음표 살포율", "133개 · 43.6%"), ChipDirection.BAD),
                RoastChipFact("thanks_count", RoastChip("'고마워'", "0번"), ChipDirection.BAD),
                RoastChipFact("kind_words_density", RoastChip("따뜻한 말", "41번"), ChipDirection.GOOD),
                RoastChipFact("laugh_density_low", RoastChip("ㅋ 밀도", "2%", low = true), ChipDirection.GOOD),
                RoastChipFact("month_ratio", RoastChip("달별 기복", "3배"), ChipDirection.NEUTRAL),
                RoastChipFact("short_ratio", RoastChip("짧은 말풍선", "212개 · 51.0%"), ChipDirection.BAD),
            ),
        )

        private fun fact(key: String, chip: RoastChip, direction: ChipDirection): RoastFact =
            RoastFact(key, "뜻", "남들보다 많음", key, chip, direction = direction)
    }
}
