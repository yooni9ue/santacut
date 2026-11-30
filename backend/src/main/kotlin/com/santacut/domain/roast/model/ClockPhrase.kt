package com.santacut.domain.roast.model

/**
 * 시간대 낱말과 함께 쓴 시각 말('새벽 두 시', '밤 열한 시'). 숫자 검사([RoastRules.numberIn])는 셈말을 막지만, 고른 말풍선을 실제로 그 시간대에 보냈으면
 * 시각 말은 지어낸 수가 아니다. 말풍선을 보낸 시 [sentHour]가 시간대 낱말의 시간대 안이고 말한 시도 그 시간대 안이면 숫자 검사에서 뺀다.
 * 9차 실측에서 새벽에 보낸 말풍선을 '새벽 두 시'로 짚은 한 줄이 숫자 표현으로 떨어졌다.
 */
object ClockPhrase {
    private val CLOCK = Regex("(새벽|아침|오전|점심|낮|오후|저녁|밤) ?(열한|열두|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열) ?시(?![간작])")
    private const val WORD_GROUP = 1
    private const val HOUR_GROUP = 2
    private const val HALF_DAY = 12
    private const val SPACE = " "

    private val HOURS = mapOf(
        "한" to 1, "두" to 2, "세" to 3, "네" to 4, "다섯" to 5, "여섯" to 6, "일곱" to 7, "여덟" to 8, "아홉" to 9, "열" to 10, "열한" to 11, "열두" to 12,
    )

    /** 시간대 낱말마다의 시(0~23). [RoastBrief.timeWordsOfLine]의 시간대와 같은 경계다. */
    private val BUCKETS = mapOf(
        "새벽" to (0..4), "아침" to (5..8), "오전" to (9..11), "점심" to (12..13), "낮" to (12..17), "오후" to (12..17), "저녁" to (18..20),
    )
    private val NIGHT_HOURS = (21..23) + (0..4)

    /** [text]에서 [sentHour]가 받쳐 주는 시각 말을 지운 글. [sentHour]가 null이면 그대로다. */
    fun withoutSupported(text: String, sentHour: Int?): String {
        val hour = sentHour ?: return text
        return CLOCK.replace(text) { match -> if (supports(match.groupValues[WORD_GROUP], match.groupValues[HOUR_GROUP], hour)) SPACE else match.value }
    }

    private fun supports(word: String, spelled: String, sentHour: Int): Boolean {
        val hours = BUCKETS[word]?.toList() ?: NIGHT_HOURS
        val said = HOURS[spelled]?.mod(HALF_DAY) ?: return false
        return sentHour in hours && (said in hours || said + HALF_DAY in hours)
    }
}
