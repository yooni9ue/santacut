package com.santacut.application.roast.result

import com.santacut.domain.roast.model.ChipNote
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.share.model.RecapDeckCard

/**
 * 둘이 나눈 대화(1:1) 덱을 공유 링크에 저장할 때 상대 말에서 나온 비교를 빼는 규칙(개인정보 우선, 2026-12-02 결정).
 * "상대의 N배", "상대는 0번", "대화의 58%가 내 말", "내 말 지분" 같은 값은 본인 화면 리캡에만 보이고 남이 보는 공유 페이지에는 싣지 않는다.
 * 숫자 카드 비교는 보통 사람과 견준 값([RecapNumbers.publicComparison])으로 바꿔 두었고, 나머지 비교·덧붙는 사실·칩 비교·요약 칸·특징은 그 조각만 뺀다.
 */
object RecapPartnerNotes {
    private const val JOIN = " · "

    /** 공유 링크에 저장할 [card]. 상대 말에서 나온 조각을 뺀다. 남는 게 없으면 그 칸을 비운다. */
    fun publicOf(card: RecapDeckCard): RecapDeckCard = card.copy(
        comparison = card.comparison?.let(::stripped),
        secondaryLine = card.secondaryLine?.let(::stripped),
        chipNote = card.chipNote?.let(::stripped),
        highlights = card.highlights?.filtered { highlight -> !isPartnerDerived(highlight.label + highlight.value) },
        traits = card.traits?.filterNot(::isPartnerDerived),
    )

    private fun stripped(line: String): String? = line.split(JOIN).filterNot(::isPartnerDerived).joinToString(JOIN).ifEmpty { null }

    private fun isPartnerDerived(text: String): Boolean = ChipNote.isPartnerNote(text) || RecapNumbers.isPairShare(text)
}
