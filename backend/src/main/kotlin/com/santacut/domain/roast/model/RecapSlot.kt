package com.santacut.domain.roast.model

/**
 * 기록 카드 문구(recap/stats.json)의 슬롯 이름. 규칙이 채우는 이름과 문구 검사가 받는 이름이 이 한 곳에서 나온다.
 * [CROWD]는 값이 없는 표시 슬롯이다. 여럿이 있는 대화에서만 빈 글로 채워지고 둘이 나눈 대화에서는 비어 있어, 이 슬롯을 단 문구('다들', '방이 술렁임')는 둘이면 고르지 않는다.
 */
object RecapSlot {
    const val ROOM = "room"
    const val CROWD = "crowd"
    const val HOUR = "hour"
    const val PEAK_COUNT = "peak_count"
    const val PEAK_SHARE = "peak_share"
    const val RATIO_LABEL = "ratio_label"
    const val RATIO_VALUE = "ratio_value"
    const val RATIO_NOTE = "ratio_note"
    const val PHRASE = "phrase"
    const val COUNT = "count"
    const val PHRASE2 = "phrase2"
    const val COUNT2 = "count2"
    const val PHRASE3 = "phrase3"
    const val COUNT3 = "count3"
    const val TOP_PHRASE = "top_phrase"
    const val TOP_COUNT = "top_count"
    const val ALT_PHRASE = "alt_phrase"
    const val ALT_COUNT = "alt_count"
    const val LAUGH = "laugh"
    const val RUN = "run"
    const val RUN_MONTH = "run_month"
    const val RUN_HOUR = "run_hour"
    const val EMOJI = "emoji"
    const val EMOJI_COUNT = "emoji_count"
    const val EMOJI2 = "emoji2"
    const val EMOJI2_COUNT = "emoji2_count"
    const val BUSIEST = "busiest"
    const val MONTH = "month"

    /** 최다일 날짜(3월 17일, 이슈 #260). 날을 세기 전 집계면 달(3월)이다. */
    const val BUSIEST_DATE = "busiest_date"
    const val ACTIVE = "active"
    const val WEEKDAY = "weekday"
    const val BUSY_MONTH = "busy_month"
    const val BUSY_MONTH_COUNT = "busy_month_count"
    const val VALUE = "value"
    const val CHIP = "chip"
    const val BURST = "burst"
    const val BURST_AVG = "burst_avg"
    const val AVG = "avg"
    const val LONGEST = "longest"
    const val KIND = "kind"
    const val THANKS = "thanks"

    /** 문구에 쓸 수 있는 슬롯 이름. 여기 없는 슬롯을 쓰면 앱을 띄우지 않는다. */
    val ALL = setOf(
        ROOM, CROWD, HOUR, PEAK_COUNT, PEAK_SHARE, RATIO_LABEL, RATIO_VALUE, RATIO_NOTE, PHRASE, COUNT, PHRASE2, COUNT2, PHRASE3, COUNT3, TOP_PHRASE,
        TOP_COUNT, ALT_PHRASE, ALT_COUNT, LAUGH, RUN, RUN_MONTH, RUN_HOUR, EMOJI, EMOJI_COUNT, EMOJI2, EMOJI2_COUNT, BUSIEST, MONTH, BUSIEST_DATE, ACTIVE, WEEKDAY,
        BUSY_MONTH, BUSY_MONTH_COUNT, VALUE, CHIP, BURST, BURST_AVG, AVG, LONGEST, KIND, THANKS,
    )
}
