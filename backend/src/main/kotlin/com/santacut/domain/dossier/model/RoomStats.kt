package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 방 전체와 견줄 때 쓰는 집계(분석 기간, 하루 경계 05:00). 사람마다 센 말풍선 수와 본인 뺀 사람들의 시각 분포, 본인 입버릇을 남들이 쓴 횟수만 담는다.
 * 이름·화자 표시·남의 원문은 담지 않는다. 본인 말풍선 수는 [VolumeStats.messageCount]에 있다.
 * 새 필드라 이 값을 세기 전에 저장한 집계는 null이고, 기존 값의 규칙은 그대로라 집계 판([DossierStats.VERSION])은 올리지 않는다.
 *
 * @property messageCount 방 전체 말풍선 수(본인 포함, 사진·이모티콘 자리표시 포함)
 * @property memberCount 분석 기간에 한 번이라도 말한 사람 수(본인 포함). 2면 둘이 나눈 대화다.
 * @property selfRank 말풍선 수로 본 본인 순위(1부터). 본인보다 많이 보낸 사람 수 + 1이라 같으면 같은 순위다.
 * @property othersClock 본인을 뺀 사람들 말풍선의 시각 분포. 비율의 분모는 그 사람들 말풍선 수다.
 * @property othersPhrases 본인 입버릇 목록(많이 쓴 말·특이도 상위)에 든 key마다 본인을 뺀 사람들이 쓴 횟수(같은 사전 표면형 합)
 */
data class RoomStats(
    @JsonProperty("message_count") val messageCount: Int,
    @JsonProperty("member_count") val memberCount: Int,
    @JsonProperty("self_rank") val selfRank: Int,
    @JsonProperty("others_clock") val othersClock: ClockStats,
    @JsonProperty("others_phrases") val othersPhrases: Map<String, Int> = emptyMap(),
) {
    /** 둘이 나눈 대화인지. */
    fun isPair(): Boolean = memberCount == PAIR

    /** 본인 말풍선 [selfCount]개가 방 전체에서 차지하는 비율(0~1). 방에 말풍선이 없으면 null이다. */
    fun shareOf(selfCount: Int): Double? = if (messageCount <= 0) null else selfCount.toDouble() / messageCount

    /** 본인 말풍선 [selfCount]개가 한 사람 평균(방 전체 ÷ 사람 수)의 몇 배인지. 방이 비었으면 null이다. */
    fun averageMultipleOf(selfCount: Int): Double? =
        if (messageCount <= 0 || memberCount <= 0) null else selfCount.toDouble() * memberCount / messageCount

    /** 본인을 뺀 사람 수. */
    fun otherMembers(): Int = memberCount - 1

    /** 본인을 뺀 사람들이 입버릇 [key]를 쓴 횟수. 견주려고 센 말이 아니면(옛 집계, 목록 밖) null이다. */
    fun othersPhraseCount(key: String): Int? = othersPhrases[key]

    /** 본인을 뺀 사람들의 시간대 비율 지표 [metric] 값(0~1). 시간대 비율(새벽·아침·낮 시간·주말)이 아니거나 그 사람들 말풍선이 없으면 null이다. */
    fun othersRatioOf(metric: DossierMetric): Double? = when (metric) {
        DossierMetric.NIGHT_RATIO -> othersClock.nightRatio.takeIf { othersClock.hourly.sum() > 0 }
        DossierMetric.MORNING_RATIO -> othersClock.hourShare(DossierMetric.MORNING_HOURS)
        DossierMetric.OFFICE_HOURS_RATIO -> othersClock.hourShare(DossierMetric.OFFICE_HOURS)
        DossierMetric.WEEKEND_RATIO -> othersClock.weekendRatio()
        else -> null
    }

    companion object {
        private const val PAIR = 2
    }
}
