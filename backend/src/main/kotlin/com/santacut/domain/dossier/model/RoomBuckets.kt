package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 방 비교에 쓰는 시간대 칸 네 개의 말풍선 수와 그 분모. 시간대 비율 지표(새벽·아침·낮 시간·주말)와 같은 칸이고, 시간·요일 분포 전체는 담지 않는다.
 * 비율 대신 개수를 담아 0인지와 배수를 개수로 가린다(반올림한 비율 0.0은 실제 0번이 아닐 수 있다).
 *
 * @property total 분모(말풍선 수)
 * @property night 0~5시(5시 전) 말풍선 수
 * @property morning 6~9시(9시 전) 말풍선 수
 * @property officeHours 9~18시(18시 전) 말풍선 수
 * @property weekend 토·일요일(하루 경계 05:00) 말풍선 수
 */
data class RoomBuckets(
    val total: Int,
    val night: Int,
    val morning: Int,
    @JsonProperty("office_hours") val officeHours: Int,
    val weekend: Int,
) {
    /** 시간대 비율 지표 [metric]의 칸 수. 시간대 비율이 아니면 null이다. */
    fun countOf(metric: DossierMetric): Int? = when (metric) {
        DossierMetric.NIGHT_RATIO -> night
        DossierMetric.MORNING_RATIO -> morning
        DossierMetric.OFFICE_HOURS_RATIO -> officeHours
        DossierMetric.WEEKEND_RATIO -> weekend
        else -> null
    }

    companion object {
        /** 0시부터 5시 전까지. 조서의 새벽 비율과 같다. */
        val NIGHT_HOURS = 0..4

        /** 월요일이 0인 요일 칸에서 토·일요일. */
        val WEEKEND_DAYS = 5..6

        /** 시간대 분포 [hourly](24칸)와 요일 분포 [weekday](7칸)의 칸 수. 칸이 모자라면(옛 집계) null이다. */
        fun of(hourly: List<Int>, weekday: List<Int>): RoomBuckets? {
            if (hourly.size != HOURS || weekday.size != WEEKDAYS) return null
            return RoomBuckets(
                hourly.sum(), hourly.slice(NIGHT_HOURS).sum(), hourly.slice(DossierMetric.MORNING_HOURS).sum(),
                hourly.slice(DossierMetric.OFFICE_HOURS).sum(), weekday.slice(WEEKEND_DAYS).sum(),
            )
        }

        private const val HOURS = 24
        private const val WEEKDAYS = 7
    }
}
