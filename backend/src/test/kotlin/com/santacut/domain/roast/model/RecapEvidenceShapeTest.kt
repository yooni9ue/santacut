package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 리캡 덱(2판) 근거 카드 모양. 누구나 종류마다 한 장씩 두 장으로 조회할 때 자른다. */
class RecapEvidenceShapeTest {
    @Test
    fun `선물 덱은 이유 하나와 깎인 말 하나다`() {
        val shaped = evidences(EvidenceKind.REASON to 3, EvidenceKind.CUT to 2).forRecap(passed = true)

        assertEquals(listOf("reason_0", "cut_0"), shaped.toList().map(RoastEvidence::chipKey))
    }

    @Test
    fun `컷 아래 덱은 깎인 말 하나와 살아남은 말 하나라 깎인 말만 여러 장인 덱은 없다`() {
        val shaped = evidences(EvidenceKind.CUT to 3, EvidenceKind.KEEP to 1).forRecap(passed = false)

        assertEquals(listOf(EvidenceKind.CUT, EvidenceKind.KEEP), shaped.toList().map(RoastEvidence::kind))
        assertEquals(RoastEvidences.RECAP_CARDS, shaped.size())
    }

    @Test
    fun `한 종류만 있으면 그 종류로 두 장을 채우고 한 장뿐이면 한 장이다`() {
        val reasonsOnly = evidences(EvidenceKind.REASON to 3).forRecap(passed = true)
        val single = evidences(EvidenceKind.CUT to 1).forRecap(passed = false)

        assertEquals(listOf("reason_0", "reason_1"), reasonsOnly.toList().map(RoastEvidence::chipKey))
        assertEquals(1, single.size())
    }

    @Test
    fun `판정과 맞지 않는 종류는 싣지 않는다`() {
        val shaped = evidences(EvidenceKind.KEEP to 1, EvidenceKind.REASON to 1, EvidenceKind.CUT to 1).forRecap(passed = true)

        assertEquals(listOf(EvidenceKind.REASON, EvidenceKind.CUT), shaped.toList().map(RoastEvidence::kind))
    }

    @Test
    fun `말풍선 없는 항목 점수 대체 카드는 작가 말풍선 카드를 밀어내지 않고 다른 종류 둘째 카드로 채운다`() {
        val reasons = evidences(EvidenceKind.REASON to 2).toList()
        val shaped = RoastEvidences(reasons + filler(EvidenceKind.CUT)).forRecap(passed = true)
        val onlyFillers = RoastEvidences(listOf(filler(EvidenceKind.CUT), filler(EvidenceKind.KEEP))).forRecap(passed = false)

        assertEquals(listOf("reason_0", "reason_1"), shaped.toList().map(RoastEvidence::chipKey))
        assertEquals(listOf(EvidenceKind.CUT, EvidenceKind.KEEP), onlyFillers.toList().map(RoastEvidence::kind))
    }

    @Test
    fun `13차 - 컷 아래 덱의 살아남은 말이 항목 점수 대체 카드뿐이면 깎인 말 두 장 대신 그 카드를 싣는다`() {
        val cuts = evidences(EvidenceKind.CUT to 2).toList()
        val shaped = RoastEvidences(cuts + filler(EvidenceKind.KEEP)).forRecap(passed = false)
        val giftFiller = RoastEvidences(evidences(EvidenceKind.REASON to 2).toList() + filler(EvidenceKind.CUT)).forRecap(passed = true)

        assertEquals(listOf(EvidenceKind.CUT, EvidenceKind.KEEP), shaped.toList().map(RoastEvidence::kind))
        assertEquals("cut_0", shaped.toList().first().chipKey)
        assertEquals(listOf(EvidenceKind.REASON, EvidenceKind.REASON), giftFiller.toList().map(RoastEvidence::kind), "선물 덱의 깎인 말 대체 카드는 그대로 밀린다")
    }

    @Test
    fun `같은 종류 안에서는 작가 문장, 말풍선 있는 카드, 대표 버릇이 아닌 카드, 저장 순서 순으로 고른다`() {
        val base = evidences(EvidenceKind.REASON to 1).toList().single()
        val fallbackQuoted = base.copy(chipKey = "fallback", source = RoastSource.FALLBACK)
        val aiNoQuote = base.copy(chipKey = "no_quote", quote = null)
        val hero = base.copy(chipKey = "hero")
        val other = base.copy(chipKey = "other")
        val cut = evidences(EvidenceKind.CUT to 1).toList()

        assertEquals("no_quote", pick(listOf(fallbackQuoted, aiNoQuote) + cut, null))
        assertEquals("hero", pick(listOf(aiNoQuote, hero) + cut, null))
        assertEquals("other", pick(listOf(hero, other) + cut, "hero"))
        assertEquals("hero", pick(listOf(hero, other) + cut, null))
    }

    @Test
    fun `캐릭터 한 줄은 저장한 결론에서 읽고 이 필드 전 결과면 null이며 문장 수에 센다`() {
        val stored = """{"title":{"text":"레전드 자칭왕","source":"AI"},"hero_line_id":null,"hero_chip_key":null,"hero_quote":null,"hero_chip":null,""" +
            """"final_line":{"text":"끝.","source":"AI"}"""
        val old = TestDossiers.mapper.readValue("$stored}", RoastConclusion::class.java)
        val current = TestDossiers.mapper.readValue("""$stored,"persona_line":{"text":"새벽 두 시에 혼자 레전드를 수여하는 사람.","source":"AI"}}""", RoastConclusion::class.java)

        assertNull(old.personaLine)
        assertEquals("새벽 두 시에 혼자 레전드를 수여하는 사람.", current.personaLine?.text)
        assertEquals(old.textCount() + 1, current.textCount())
        assertEquals(false, TestDossiers.mapper.writeValueAsString(old).contains("persona_line"))
    }

    private fun pick(cards: List<RoastEvidence>, hero: String?): String =
        RoastEvidences(cards).forRecap(passed = true, heroChipKey = hero).toList().first { evidence -> evidence.kind == EvidenceKind.REASON }.chipKey

    private fun filler(kind: EvidenceKind): RoastEvidence =
        RoastEvidence(kind, null, RoastEvidences.DIMENSION_KEY_PREFIX + "respect", RoastChip("존중 점수", "40점"), null, "산타인정상", "산타도 인정한다.", RoastSource.FALLBACK)

    private fun evidences(vararg counts: Pair<EvidenceKind, Int>): RoastEvidences = RoastEvidences(
        counts.flatMap { (kind, count) ->
            List(count) { index -> RoastEvidence(kind, index + 1, "${kind.key}_$index", RoastChip("칩", "${index + 1}번"), "말풍선", "산타인정상", "산타도 인정한다.", RoastSource.AI) }
        },
    )
}
