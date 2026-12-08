package com.santacut.domain.roast.model

/**
 * 장문 보고서 검증이 기대는 근거. 작가 입력 하나에서 만든다.
 *
 * @property quoteOf 줄 번호로 고른 인용의 말풍선 표시([RoastBrief.reportQuoteOf]). 보여 줄 수 없는 줄이면 null이다.
 * @property partnerNameIn 글에 든 상대 이름 꼴 낱말([RoastBrief.partnerNameIn]). 없으면 null이다.
 * @property numbers 작가 입력 JSON에 나온 숫자(쉼표를 뗀 꼴). 보고서의 큰 숫자는 이 가운데 있어야 한다.
 */
class ReportGrounds(val quoteOf: (Int) -> String?, val partnerNameIn: (String) -> String?, val numbers: Set<String>) {
    /** [text]에 든 숫자 가운데 지어냈을 수 있는 첫 숫자. [FREE_NUMBER] 이하 수와 연도는 셈말·순번으로 보고 따지지 않는다. 없으면 null이다. */
    fun inventedNumberIn(text: String): String? = numbersIn(text).firstOrNull { number -> !isFree(number) && number !in numbers }

    private fun isFree(number: String): Boolean {
        val value = number.toDoubleOrNull() ?: return true
        return value <= FREE_NUMBER || (number.length == YEAR_DIGITS && value in YEARS)
    }

    companion object {
        /** 지어냈는지 따지지 않는 작은 수 상한(두 가지 제언, 3월 같은 셈말·달). */
        private const val FREE_NUMBER = 12.0
        private const val YEAR_DIGITS = 4
        private val YEARS = 2000.0..2100.0
        private val NUMBER = Regex("\\d[\\d,]*(?:\\.\\d+)?")

        /** [text]에 든 숫자(쉼표를 뗀 꼴). 끝이 0인 소수도 그대로 둔다. */
        fun numbersIn(text: String): Set<String> = NUMBER.findAll(text).map { match -> match.value.replace(",", "").trimEnd('.') }.toSet()
    }
}
