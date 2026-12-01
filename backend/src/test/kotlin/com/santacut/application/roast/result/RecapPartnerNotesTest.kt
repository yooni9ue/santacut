package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckHighlight
import com.santacut.domain.share.model.RecapDeckHighlights
import com.santacut.domain.share.model.RecapDeckKind
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 13차: 1:1 덱의 공유 링크에는 상대 말에서 나온 비교를 싣지 않는다. 본인 화면 리캡은 그대로다. */
class RecapPartnerNotesTest {
    @Test
    fun `상대와 견준 비교와 내 말 지분은 빼고 본인 값만 남긴다`() {
        val card = RecapDeckCard(
            0, RecapDeckKind.STAT, "70.00", comparison = "상대의 8.8배", secondaryLine = "새벽 비율 33% · 상대는 0번", chipNote = "상대의 2배",
            highlights = RecapDeckHighlights(listOf(RecapDeckHighlight("말풍선", "115개"), RecapDeckHighlight("내 말 지분", "58%"))),
            traits = listOf("내 말 지분 58%", "최장 3일 연속"),
        )

        val shared = RecapPartnerNotes.publicOf(card)

        assertNull(shared.comparison)
        assertEquals("새벽 비율 33%", shared.secondaryLine)
        assertNull(shared.chipNote)
        assertEquals(listOf("말풍선 115개"), shared.highlights?.convertEach { highlight -> highlight.label + " " + highlight.value })
        assertEquals(listOf("최장 3일 연속"), shared.traits)
    }

    @Test
    fun `대화의 지분 문구와 보통 사람 비교는 각각 빼고 남긴다`() {
        val card = RecapDeckCard(0, RecapDeckKind.NUMBERS, "70.00", comparison = "대화의 58%가 내 말", secondaryLine = "보통 사람의 2.3배")

        val shared = RecapPartnerNotes.publicOf(card)

        assertNull(shared.comparison)
        assertEquals("보통 사람의 2.3배", shared.secondaryLine)
    }
}
