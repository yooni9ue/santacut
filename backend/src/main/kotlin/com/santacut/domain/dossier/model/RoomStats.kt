package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 방 전체와 견줄 때 쓰는 집계(분석 기간, 하루 경계 05:00). 견주는 데 필요한 개수만 담는다(개인정보 우선, 2026-12-02 결정):
 * 방 말풍선 수, 사람 수, 본인 순위, 남들의 시간대 칸 네 개([RoomBuckets]), 남들의 글 메시지 수, 본인 입버릇 목록에 든 말을 남들이 쓴 횟수.
 * 이름·화자 표시·남의 원문·시간대 분포 전체는 담지 않는다. 본인 말풍선 수는 [VolumeStats.messageCount]에 있다.
 * 새 필드라 이 값을 세기 전에 저장한 집계와 표본으로 다시 센 집계는 null이고, 기존 값의 규칙은 그대로라 집계 판([DossierStats.VERSION])은 올리지 않는다.
 *
 * "방 평균"은 늘 본인을 뺀 사람들의 평균이다. 말풍선 수와 입버릇 횟수는 남들 한 사람 평균과, 시간대는 남들 말풍선을 합친 비율과 견준다.
 * 한 사람 평균의 사람 수는 말풍선을 [ACTIVE_MIN_MESSAGES]개 이상 보낸 남들만 센다([averageDivisor]). 한두 마디만 남긴 사람이 많은 방에서 평균이 낮아져 배수가 부풀지 않게 한다(15차 리뷰).
 *
 * @property messageCount 방 전체 말풍선 수(본인 포함, 사진·이모티콘 자리표시 포함)
 * @property memberCount 분석 기간에 한 번이라도 말한 사람 수(본인 포함). 2면 둘이 나눈 대화다.
 * @property selfRank 말풍선 수로 본 본인 순위(1부터). 본인보다 많이 보낸 사람 수 + 1이라 같으면 같은 순위다.
 * @property othersTextCount 본인을 뺀 사람들의 글 메시지 수(자리표시·빈 메시지 제외). 입버릇을 견줄 만큼 표본이 있는지([comparesPhrases]) 가린다.
 * @property othersBuckets 본인을 뺀 사람들의 시간대 칸 수. 분모([RoomBuckets.total])는 그 사람들 말풍선 수다.
 * @property othersPhrases 본인 입버릇 목록(많이 쓴 말·특이도 상위)에 든 key마다 본인을 뺀 사람들이 쓴 횟수(같은 사전 표면형 합)
 * @property activeOthers 본인을 뺀 사람 가운데 말풍선을 [ACTIVE_MIN_MESSAGES]개 이상 보낸 사람 수. 이 값을 세기 전 집계면 null이라 남들 사람 수를 그대로 쓴다.
 */
data class RoomStats(
    @JsonProperty("message_count") val messageCount: Int,
    @JsonProperty("member_count") val memberCount: Int,
    @JsonProperty("self_rank") val selfRank: Int,
    @JsonProperty("others_text_count") val othersTextCount: Int,
    @JsonProperty("others_buckets") val othersBuckets: RoomBuckets,
    @JsonProperty("others_phrases") val othersPhrases: Map<String, Int> = emptyMap(),
    @JsonProperty("active_others") val activeOthers: Int? = null,
) {
    /** 둘이 나눈 대화인지. 저장하지 않는 계산 값이다. */
    @JsonIgnore
    fun isPair(): Boolean = memberCount == PAIR

    /** 말풍선 수로 방 1위인지(같으면 함께 1위). */
    fun leadsRoom(): Boolean = selfRank == FIRST_RANK

    /** 본인을 뺀 사람 수. */
    fun otherMembers(): Int = memberCount - 1

    /** 본인을 뺀 사람들의 말풍선 수. */
    fun othersCount(): Int = othersBuckets.total

    /** 본인 말풍선 [selfCount]개가 방 전체에서 차지하는 비율(0~1). 방에 말풍선이 없으면 null이다. */
    fun shareOf(selfCount: Int): Double? = if (messageCount <= 0) null else selfCount.toDouble() / messageCount

    /**
     * 방 평균을 내는 사람 수. 말풍선을 [ACTIVE_MIN_MESSAGES]개 이상 보낸 남들 수이고, 그런 사람이 없거나 세기 전 집계면 남들 사람 수다.
     */
    fun averageDivisor(): Int = activeOthers?.takeIf { count -> count > 0 } ?: otherMembers()

    /** 본인 말풍선 [selfCount]개가 남들 한 사람 평균(방 평균)의 몇 배인지. 남들 말풍선이 없으면 null이다. */
    fun averageMultipleOf(selfCount: Int): Double? =
        if (othersCount() <= 0 || averageDivisor() <= 0) null else selfCount.toDouble() * averageDivisor() / othersCount()

    /** 남들 글 메시지가 [MIN_SAMPLE]개 이상이라 입버릇 빈도를 견줄 만한지. 적으면 '나만 씀' 같은 말이 우연에 기대게 된다. */
    fun comparesPhrases(): Boolean = othersTextCount >= MIN_SAMPLE

    /** 남들 말풍선이 [MIN_SAMPLE]개 이상이라 시간대 비율을 견줄 만한지. */
    fun comparesBuckets(): Boolean = othersCount() >= MIN_SAMPLE

    /** 본인을 뺀 사람들이 입버릇 [key]를 쓴 횟수. 견주려고 센 말이 아니면(옛 집계, 목록 밖) null이다. */
    fun othersPhraseCount(key: String): Int? = othersPhrases[key]

    companion object {
        private const val PAIR = 2
        private const val FIRST_RANK = 1

        /** 방 평균의 사람 수에 넣는 최소 말풍선 수. */
        const val ACTIVE_MIN_MESSAGES = 10

        /** 방과 견주려면 남들 쪽에 이만큼의 말풍선(입버릇은 글 메시지)이 있어야 한다. */
        const val MIN_SAMPLE = 100
    }
}
