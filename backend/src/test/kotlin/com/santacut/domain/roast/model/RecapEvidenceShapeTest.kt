package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 리캡 덱(2판) 근거 카드 모양. 누구나 같은 모양으로 조회할 때 자르고, 깎인 말 세 장인 덱은 없다. */
class RecapEvidenceShapeTest {
    @Test
    fun `선물 덱은 이유 둘과 깎인 말 하나다`() {
        val shaped = evidences(EvidenceKind.REASON to 3, EvidenceKind.CUT to 2).forRecap(passed = true, quiet = false)

        assertEquals(listOf(EvidenceKind.REASON, EvidenceKind.REASON, EvidenceKind.CUT), shaped.toList().map(RoastEvidence::kind))
        assertEquals(listOf("reason_0", "reason_1", "cut_0"), shaped.toList().map(RoastEvidence::chipKey))
    }

    @Test
    fun `컷 아래 덱은 깎인 말 둘과 살아남은 말 하나라 깎인 말 세 장인 덱은 없다`() {
        val shaped = evidences(EvidenceKind.CUT to 3, EvidenceKind.KEEP to 1).forRecap(passed = false, quiet = false)

        assertEquals(listOf(EvidenceKind.CUT, EvidenceKind.CUT, EvidenceKind.KEEP), shaped.toList().map(RoastEvidence::kind))
        assertEquals(RoastEvidences.RECAP_CARDS, shaped.size())
    }

    @Test
    fun `말수 적은 사람은 종류마다 한 장씩 두 장이다`() {
        val gift = evidences(EvidenceKind.REASON to 3, EvidenceKind.CUT to 2).forRecap(passed = true, quiet = true)
        val coal = evidences(EvidenceKind.CUT to 3, EvidenceKind.KEEP to 1).forRecap(passed = false, quiet = true)
        val reasonsOnly = evidences(EvidenceKind.REASON to 3).forRecap(passed = true, quiet = true)

        assertEquals(listOf(EvidenceKind.REASON, EvidenceKind.CUT), gift.toList().map(RoastEvidence::kind))
        assertEquals(listOf(EvidenceKind.CUT, EvidenceKind.KEEP), coal.toList().map(RoastEvidence::kind))
        assertEquals(listOf("reason_0", "reason_1"), reasonsOnly.toList().map(RoastEvidence::chipKey))
    }

    @Test
    fun `판정과 맞지 않는 종류는 싣지 않는다`() {
        val shaped = evidences(EvidenceKind.REASON to 1, EvidenceKind.CUT to 1, EvidenceKind.KEEP to 1).forRecap(passed = true, quiet = false)

        assertEquals(listOf(EvidenceKind.REASON, EvidenceKind.CUT), shaped.toList().map(RoastEvidence::kind))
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

    private fun evidences(vararg counts: Pair<EvidenceKind, Int>): RoastEvidences = RoastEvidences(
        counts.flatMap { (kind, count) ->
            List(count) { index -> RoastEvidence(kind, index + 1, "${kind.key}_$index", RoastChip("칩", "${index + 1}번"), "말풍선", "산타인정상", "산타도 인정한다.", RoastSource.AI) }
        },
    )
}
