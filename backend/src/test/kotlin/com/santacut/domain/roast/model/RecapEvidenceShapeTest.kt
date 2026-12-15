package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 리캡 덱 근거 카드(착한 짓·나쁜 짓) 모양. 종류마다 저장 상한까지, 쪽마다 네 장씩 많아야 여덟 장을 착한 짓 먼저 조회할 때 고른다(2026-12-15). */
class RecapEvidenceShapeTest {
    @Test
    fun `선물 덱은 이유 넷 다음 깎인 말 넷이다`() {
        val shaped = evidences(EvidenceKind.REASON to 5, EvidenceKind.CUT to 5).forRecap(passed = true)

        assertEquals(
            listOf("reason_0", "reason_1", "reason_2", "reason_3", "cut_0", "cut_1", "cut_2", "cut_3"),
            shaped.toList().map(RoastEvidence::chipKey),
        )
    }

    @Test
    fun `컷 아래 덱은 살아남은 말 넷 다음 깎인 말 넷이다`() {
        val shaped = evidences(EvidenceKind.CUT to 5, EvidenceKind.KEEP to 5).forRecap(passed = false)

        assertEquals(List(4) { EvidenceKind.KEEP } + List(4) { EvidenceKind.CUT }, shaped.toList().map(RoastEvidence::kind))
        assertEquals(RoastEvidences.RECAP_CARDS, shaped.size())
    }

    @Test
    fun `한 종류만 있으면 그 종류 상한까지 싣고 한 장뿐이면 한 장이다`() {
        val reasonsOnly = evidences(EvidenceKind.REASON to 3).forRecap(passed = true)
        val single = evidences(EvidenceKind.CUT to 1).forRecap(passed = false)

        assertEquals(listOf("reason_0", "reason_1", "reason_2"), reasonsOnly.toList().map(RoastEvidence::chipKey))
        assertEquals(1, single.size())
    }

    @Test
    fun `판정과 맞지 않는 종류는 싣지 않는다`() {
        val shaped = evidences(EvidenceKind.KEEP to 1, EvidenceKind.REASON to 1, EvidenceKind.CUT to 1).forRecap(passed = true)

        assertEquals(listOf(EvidenceKind.REASON, EvidenceKind.CUT), shaped.toList().map(RoastEvidence::kind))
    }

    @Test
    fun `말풍선 없는 항목 점수 대체 카드는 다른 카드를 다 싣고도 두 장이 안 될 때만 싣는다`() {
        val reasons = evidences(EvidenceKind.REASON to 2).toList()
        val shaped = RoastEvidences(reasons + filler(EvidenceKind.CUT)).forRecap(passed = true)
        val onlyFillers = RoastEvidences(listOf(filler(EvidenceKind.CUT), filler(EvidenceKind.KEEP))).forRecap(passed = false)

        assertEquals(listOf("reason_0", "reason_1"), shaped.toList().map(RoastEvidence::chipKey))
        assertEquals(listOf(EvidenceKind.KEEP, EvidenceKind.CUT), onlyFillers.toList().map(RoastEvidence::kind))
    }

    @Test
    fun `13차 - 컷 아래 덱의 살아남은 말이 항목 점수 대체 카드뿐이면 그 카드를 착한 짓으로 먼저 싣는다`() {
        val cuts = evidences(EvidenceKind.CUT to 2).toList()
        val shaped = RoastEvidences(cuts + filler(EvidenceKind.KEEP)).forRecap(passed = false)
        val giftFiller = RoastEvidences(evidences(EvidenceKind.REASON to 2).toList() + filler(EvidenceKind.CUT)).forRecap(passed = true)

        assertEquals(listOf(EvidenceKind.KEEP, EvidenceKind.CUT, EvidenceKind.CUT), shaped.toList().map(RoastEvidence::kind))
        assertEquals("cut_0", shaped.toList()[1].chipKey)
        assertEquals(listOf(EvidenceKind.REASON, EvidenceKind.REASON), giftFiller.toList().map(RoastEvidence::kind), "선물 덱의 깎인 말 대체 카드는 그대로 밀린다")
    }

    @Test
    fun `종류 상한을 넘으면 작가 문장, 말풍선 있는 카드, 대표 버릇이 아닌 카드, 저장 순서 순으로 남긴다`() {
        val base = evidences(EvidenceKind.REASON to 1).toList().single()
        val fallbackQuoted = base.copy(chipKey = "fallback", source = RoastSource.FALLBACK)
        val aiNoQuote = base.copy(chipKey = "no_quote", quote = null)
        val hero = base.copy(chipKey = "hero")
        val others = listOf(base.copy(chipKey = "other_1"), base.copy(chipKey = "other_2"), base.copy(chipKey = "other_3"))
        val cut = evidences(EvidenceKind.CUT to 1).toList()

        assertEquals(listOf("no_quote", "other_1", "other_2", "other_3"), pick(listOf(fallbackQuoted, aiNoQuote) + others + cut, null))
        assertEquals(listOf("hero", "other_1", "other_2", "other_3"), pick(listOf(aiNoQuote, hero) + others + cut, null))
        assertEquals(listOf("other_0", "other_1", "other_2", "other_3"), pick(listOf(hero, base.copy(chipKey = "other_0")) + others + cut, "hero"))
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

    private fun pick(cards: List<RoastEvidence>, hero: String?): List<String> =
        RoastEvidences(cards).forRecap(passed = true, heroChipKey = hero).toList().filter { evidence -> evidence.kind == EvidenceKind.REASON }.map(RoastEvidence::chipKey)

    private fun filler(kind: EvidenceKind): RoastEvidence =
        RoastEvidence(kind, null, RoastEvidences.DIMENSION_KEY_PREFIX + "respect", RoastChip("존중 점수", "40점"), null, "산타인정상", "산타도 인정한다.", RoastSource.FALLBACK)

    private fun evidences(vararg counts: Pair<EvidenceKind, Int>): RoastEvidences = RoastEvidences(
        counts.flatMap { (kind, count) ->
            List(count) { index -> RoastEvidence(kind, index + 1, "${kind.key}_$index", RoastChip("칩", "${index + 1}번"), "말풍선", "산타인정상", "산타도 인정한다.", RoastSource.AI) }
        },
    )
}
