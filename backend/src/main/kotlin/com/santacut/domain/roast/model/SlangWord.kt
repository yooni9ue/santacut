package com.santacut.domain.roast.model

/**
 * 작가가 써도 되는 유행어 하나(roast/slang.json의 allowed). 작가 입력에는 표기와 뜻만 나가고(예문은 그대로 새지 않게 사람용으로만 둔다), 서버는 [stem]으로 센다.
 *
 * @property stem 활용형까지 잡으려고 세는 줄기(엔믹스하다 → 엔믹스)
 * @property source 이 유행어·밈 틀이 쓰인다는 근거(조사 출처와 날짜). 9차부터 더한 항목에 적는다. 작가에게 보내지 않는다.
 * @property pattern 줄기 대신 셀 정규식. 흔한 문법과 겹치는 틀('~하겠어', '~한 건 아님')을 문장 끝이나 틀 모양일 때만 센다. 없으면 [stem]을 글자 그대로 센다.
 * @property added 목록에 더한 날(YYYY-MM-DD). 밈 반감기(4~8주)를 보고 12월 갱신 때 뺄 항목을 고르는 데 쓴다. 작가에게 보내지 않는다.
 */
data class SlangWord(
    val word: String,
    val stem: String,
    val meaning: String,
    val example: String,
    val source: String = "",
    val added: String = "",
    val pattern: String? = null,
) {
    /** 셀 때 쓰는 정규식 조각. [pattern]이 없으면 [stem]을 글자 그대로 맞춘다. */
    fun countPattern(): String = pattern ?: Regex.escape(stem)
}
