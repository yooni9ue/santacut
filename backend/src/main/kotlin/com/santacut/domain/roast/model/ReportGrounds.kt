package com.santacut.domain.roast.model

import java.time.DateTimeException
import java.time.MonthDay

/**
 * 장문 보고서 검증이 기대는 근거. 작가 입력 하나에서 만든다.
 *
 * @property quoteOf 줄 번호로 고른 인용의 말풍선 표시([RoastBrief.reportQuoteOf]). 보여 줄 수 없는 줄이면 null이다.
 * @property partnerNameIn 글에 든 상대 이름 꼴 낱말([RoastBrief.partnerNameIn]). 없으면 null이다.
 * @property numbers 작가 입력 JSON에 나온 숫자(쉼표를 뗀 꼴). 보고서의 큰 숫자는 이 가운데 있어야 한다.
 * @property sceneOf 줄 번호의 장면 사실([RoastBrief.reportSceneOf], 13판). 시간 간격·연달아·날짜 검사([ReportSceneGuard])가 기댄다. 창이 없는 줄이면 null이다.
 * @property partnerFirstStems 줄 번호 창에서 다른 사람이 먼저 꺼낸 낱말 줄기([RoastBrief.reportPartnerFirstStemsOf], 13판). 제안 말 검사가 기댄다.
 * @property factText 대화 글을 뺀 서버 사실 입력 JSON([RecapReportInput.withoutChat], 13판). 날짜와 비교 말('전체 평균')은 여기 있어야 쓸 수 있다.
 * @property partnerCopyIn 문장이 다른 사람 말을 그대로 옮긴 구간([RoastBrief.partnerCopyIn]). 없으면 null이다.
 */
class ReportGrounds(
    val quoteOf: (Int) -> String?,
    val partnerNameIn: (String) -> String?,
    val numbers: Set<String>,
    private val factText: String = "",
    val sceneOf: (Int) -> SceneFact? = { null },
    val partnerFirstStems: (Int) -> Set<String> = { emptySet() },
    val partnerCopyIn: (String) -> String? = { null },
) {
    /** 서버 사실에 `N월 N일`로 적힌 날(월·일). 보고서 문장의 날짜는 인용한 줄의 날이거나 이 가운데 있어야 한다. */
    val factDates: Set<MonthDay> by lazy { datesIn(factText) }

    private val factNumbers: Set<String> by lazy { numbersIn(factText) }

    /**
     * [text]에 서버 사실이 받치지 않는 비교 말([COMPARISONS]: 전체 평균, 평균 점수, 보통 사람)이 있으면 그 말(13판). 서버 사실에 같은 말이 있고 문장의 숫자가 모두
     * 서버 사실에 있을 때만 받는다(작은 수도 따진다). 작가가 항목 점수를 평균 내거나 '보통 사람의 N배'를 만들어 썼다. 없으면 null이다.
     */
    fun unbackedComparisonIn(text: String): String? = COMPARISONS.firstOrNull(text::contains)
        ?.takeUnless { phrase -> phrase in factText && numbersIn(text).all(factNumbers::contains) }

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

        /**
         * 숫자 하나. 세 자리마다 쉼표를 찍은 수('3,412')를 먼저 보고, 아니면 쉼표 없는 수다. 쉼표로 늘어놓은 수('[12,15,18]', '13,14일')는 수마다 따로 읽는다.
         */
        /** 서버 사실에 같은 말이 있을 때만 쓸 수 있는 비교 말(13판). */
        private val COMPARISONS = listOf("전체 평균", "평균 점수", "보통 사람")

        /** 문장 속 날짜 `N월 N일`(13판). */
        private val DATE = Regex("(\\d{1,2})월\\s*(\\d{1,2})일")

        /** [text]에 `N월 N일`로 적힌 날. 없는 날짜(13월, 2월 30일)는 뺀다. */
        fun datesIn(text: String): Set<MonthDay> = DATE.findAll(text).mapNotNull { match ->
            try {
                MonthDay.of(match.groupValues[1].toInt(), match.groupValues[2].toInt())
            } catch (exception: DateTimeException) {
                null
            }
        }.toSet()

        private val NUMBER = Regex("\\d{1,3}(?:,\\d{3})+(?:\\.\\d+)?|\\d+(?:\\.\\d+)?")

        /** [text]에 든 숫자(쉼표를 뗀 꼴). 끝이 0인 소수도 그대로 둔다. */
        fun numbersIn(text: String): Set<String> = NUMBER.findAll(text).map { match -> match.value.replace(",", "") }.toSet()
    }
}
