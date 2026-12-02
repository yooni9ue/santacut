package com.santacut.domain.roast.model

/**
 * 작가가 쓰는 리캡 덱 문장 종류와 글자 수 범위(공백 포함, 코드 포인트).
 * 판정 한 줄 28자(작가 프롬프트 20판에 24자에서 늘렸다. 14차 실측에서 25~29자 판정 한 줄이 떨어진 사유 2위였다), 근거 라벨 8자, 근거 한 줄 50자(12차에 45자에서 늘렸다), 결론 칭호 8자, 결론 한 줄 22자, 산타의 한마디 40자가 상한이다. 결론 한 줄은 펀치라 8자부터,
 * 칭호는 상한을 [softSlack]자까지 넘기면 떨어뜨리지 않고 벌점([RoastSeverity.SOFT])만 준다(9차 실측에서 9~10자 칭호가 자주 떨어졌다).
 * 근거 한 줄은 관찰 한 마디와 펀치 한 마디의 두 박자([TextProblems.beatsOf])라 12자부터다. 작가가 쓴 근거 한 줄은 더 꽉 채워야 해
 * [EvidenceDraft.MIN_WRITTEN_LINE]자부터 받는다(대체 문장은 이 하한을 따르지 않는다). 캐릭터 한 줄(19판)은 캐릭터 카드에 칭호 아래 한 줄로 찍혀 12자에서 30자다.
 */
enum class RoastTextKind(val minLength: Int, val maxLength: Int, private val skipsQuoteMarks: Boolean = false, private val softSlack: Int = 0) {
    VERDICT_LINE(6, 28),
    LABEL(3, 8),
    EVIDENCE_LINE(12, 50),
    TITLE(2, 8, true, 2),
    FINAL_LINE(8, 22),
    SANTA_MEMO(10, 40),
    PERSONA_LINE(12, 30),
    ;

    /** [text]의 글자 수가 범위 밖이면 그 사유, 안이면 null이다. 칭호는 입버릇을 감싼 따옴표를 세지 않는다(''레전드' 감별사'는 7자). */
    fun lengthProblemOf(text: String): String? {
        val counted = if (skipsQuoteMarks) text.replace(QUOTE_MARKS, "") else text
        val length = counted.codePointCount(0, counted.length)
        return when (length) {
            in minLength..maxLength -> null
            in maxLength + 1..maxLength + softSlack -> "칭호가 조금 길다(${length}자, ${maxLength}자 안으로 줄인다)"
            else -> "글자 수 ${length}자(${minLength}~${maxLength}자)"
        }
    }

    companion object {
        private val QUOTE_MARKS = Regex("['\"‘’“”]")
    }
}
