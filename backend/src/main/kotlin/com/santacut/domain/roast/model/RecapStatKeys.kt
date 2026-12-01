package com.santacut.domain.roast.model

/**
 * 기록 카드 규칙이 쓰는 문구 템플릿 key(recap/stats.json의 templates). 규칙이 고르는 key와 문구 검사가 요구하는 key가 이 한 곳에서 나온다.
 * 스타일 카드 key(`STYLE.<지표 방향 key>`)는 문구가 있는 지표만 고르므로 여기서 요구하지 않는다.
 */
object RecapStatKeys {
    const val TIME_DAWN = "TIME.dawn"
    const val TIME_EARLY = "TIME.early"
    const val TIME_MORNING = "TIME.morning"
    const val TIME_LUNCH = "TIME.lunch"
    const val TIME_AFTERNOON = "TIME.afternoon"
    const val TIME_EVENING = "TIME.evening"
    const val TIME_NIGHT = "TIME.night"
    const val HABIT_TOP_GAP = "HABIT.top_gap"
    const val HABIT_TOP_LEAD = "HABIT.top_lead"
    const val HABIT_TOP_CLOSE = "HABIT.top_close"
    const val HABIT_TOP_TIE = "HABIT.top_tie"
    const val HABIT_TOP_SOLO = "HABIT.top_solo"
    const val HABIT_SIGNATURE = "HABIT.signature"
    const val HABIT_LAUGH = "HABIT.laugh"
    const val HABIT_LAUGH_MID = "HABIT.laugh_mid"
    const val HABIT_LAUGH_LOW = "HABIT.laugh_low"
    const val HABIT_EMOJI = "HABIT.emoji"
    const val DAYS_BUSIEST_SMALL = "DAYS.busiest_small"
    const val DAYS_BUSIEST_MID = "DAYS.busiest_mid"
    const val DAYS_BUSIEST_BIG = "DAYS.busiest_big"
    const val DAYS_ATTEND_HIGH = "DAYS.attend_high"
    const val DAYS_ATTEND_MID = "DAYS.attend_mid"
    const val DAYS_ATTEND_LOW = "DAYS.attend_low"
    const val STYLE_PREFIX = "STYLE."

    /** 문구가 꼭 있어야 하는 key. 하나라도 없으면 앱을 띄우지 않는다. */
    val REQUIRED = setOf(
        TIME_DAWN, TIME_EARLY, TIME_MORNING, TIME_LUNCH, TIME_AFTERNOON, TIME_EVENING, TIME_NIGHT, HABIT_TOP_GAP, HABIT_TOP_LEAD, HABIT_TOP_CLOSE,
        HABIT_TOP_TIE, HABIT_TOP_SOLO, HABIT_SIGNATURE, HABIT_LAUGH, HABIT_LAUGH_MID, HABIT_LAUGH_LOW, HABIT_EMOJI, DAYS_BUSIEST_SMALL, DAYS_BUSIEST_MID,
        DAYS_BUSIEST_BIG, DAYS_ATTEND_HIGH, DAYS_ATTEND_MID, DAYS_ATTEND_LOW,
    )
}
