package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 본인 메시지의 양.
 *
 * @property messageCount 본인 메시지 수(사진·이모티콘 같은 자리표시 포함)
 * @property textCount 자리표시와 빈 메시지를 뺀 글 메시지 수. 밀도·비율·특이도의 분모다.
 * @property charCount 글 메시지의 글자 수(코드 포인트, 이모지 하나가 한 글자)
 * @property activeDays 본인 메시지가 하나라도 있는 날 수(달력 날짜, 한국 시각 자정 경계. 이슈 #260 전 집계는 하루 경계 05:00으로 셌다)
 * @property busiestDay 메시지가 가장 많은 날의 개수와 그 달·날. 메시지가 없으면 null이다.
 * @property longestStreakDays 본인 메시지를 하루도 빠짐없이 보낸 가장 긴 연속 일수(하루 경계 05:00). 이 값을 세기 전에 저장한 집계는 null이다.
 *   새 필드를 더했을 뿐 기존 값의 규칙은 그대로라 집계 판([DossierStats.VERSION])은 올리지 않는다(올리면 옛 조서를 모두 못 읽는다).
 * @property mediaCount 본인이 보낸 사진 장 수와 이모티콘 수의 합(이슈 #260). 동영상·파일·음성·삭제 안내·빈 메시지는 넣지 않는다.
 *   예전 카드는 자리표시 전부(말풍선 수 - 글 메시지 수)를 '사진·이모티콘'으로 찍어 2개를 3개로 셌다. 이 값을 세기 전 집계는 null이다.
 */
data class VolumeStats(
    @JsonProperty("message_count") val messageCount: Int,
    @JsonProperty("text_count") val textCount: Int,
    @JsonProperty("char_count") val charCount: Int,
    @JsonProperty("active_days") val activeDays: Int,
    @JsonProperty("busiest_day") val busiestDay: BusiestDay?,
    @JsonProperty("longest_streak_days") val longestStreakDays: Int? = null,
    @JsonProperty("media_count") val mediaCount: Int? = null,
) {
    /** 사진·이모티콘 같은 자리표시와 빈 메시지의 비율(0~1). 메시지가 없으면 null이다. */
    fun mediaRatio(): Double? = if (messageCount == 0) null else DossierRatios.ratio(messageCount - textCount, messageCount)

    /** 말풍선을 보낸 날 하루에 보낸 평균 개수. 활동일이 없으면 null이다. */
    fun messagesPerDay(): Double? = if (activeDays == 0) null else DossierRatios.average(messageCount.toLong(), activeDays)

    /** 가장 많이 보낸 날의 개수가 활동일 하루 평균의 몇 배인지(소수 첫째 자리). 메시지가 없으면 null이다. */
    fun busiestDayMultiple(): Double? = busiestDay?.takeIf { messageCount > 0 }?.let { day ->
        DossierRatios.tenth(day.count.toDouble() * activeDays / messageCount)
    }
}
