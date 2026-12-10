package com.santacut.domain.roast.model

/**
 * 한 문장 안에서 "N분 뒤인 오후 2시 49분"처럼 간격을 붙여 쓴 시각이, 그 문장에서 바로 앞에 쓴 시각과 N분 차이인지 본다.
 * dev 보고서가 "2시 30분에 제안 → 5분 뒤인 2시 49분"처럼 다른 기준(상대 거절 2시 44분)의 간격을 두 시각 사이에 끼워 써서 읽는 사람을 속였다(#226).
 */
object ClockGapClaim {
    private const val MINUTES_PER_HALF_DAY = 12 * 60
    private const val MINUTES_PER_HOUR = 60
    /** 시각. '4시간'의 '4시'는 시각이 아니다. */
    private val CLOCK = Regex("(\\d{1,2})시(?!간)(?: (\\d{1,2})분| 반)?")
    private val GAP_BEFORE_CLOCK = Regex("(\\d+)분 (?:뒤|후|만)(?:인|에|)? (?:(?:오전|오후|새벽|저녁|밤|낮|아침) )?(\\d{1,2})시(?: (\\d{1,2})분| 반)?")

    /** [sentence]의 "N분 뒤인 시각"이 바로 앞 시각과 N분 차이가 아니면 참. 앞 시각이 없으면 따지지 않는다. */
    fun misstatedIn(sentence: String): Boolean = GAP_BEFORE_CLOCK.findAll(sentence).any { claim ->
        val previous = CLOCK.findAll(sentence.substring(0, claim.range.first)).lastOrNull() ?: return@any false
        val claimedGap = claim.groupValues[1].toInt()
        val actualGap = Math.floorMod(minutesOf(claim.groupValues[2], claim.groupValues[3], claim.value) - minutesOf(previous), MINUTES_PER_HALF_DAY)
        actualGap != claimedGap
    }

    private fun minutesOf(clock: MatchResult): Int = minutesOf(clock.groupValues[1], clock.groupValues[2], clock.value)

    private fun minutesOf(hour: String, minute: String, text: String): Int {
        val minutes = when {
            minute.isNotEmpty() -> minute.toInt()
            text.endsWith("반") -> MINUTES_PER_HOUR / 2
            else -> 0
        }
        return (hour.toInt() % 12) * MINUTES_PER_HOUR + minutes
    }
}
