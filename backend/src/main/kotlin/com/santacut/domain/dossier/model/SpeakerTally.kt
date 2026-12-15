package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 방 안 한 사람의 집계(심판 덱 방 칭호·단체 판정표, 2026-12-15). 이름 대신 가린 화자 표시만 담는다.
 *
 * @property speaker 화자 표시. 본인은 [SELF], 다른 사람은 `상대1`, `상대2` 꼴이다.
 * @property messageCount 말풍선 수(자리표시 포함)
 * @property starterCount 대화를 연 말풍선 수. 방이 [JudgmentCounter.STARTER_GAP_MINUTES]분 넘게 조용하다가 처음 온 말풍선이다(파일 첫 말풍선 포함).
 * @property nightCount 0~5시(5시 전)에 보낸 말풍선 수
 * @property questionCount 물음표 말풍선 수([com.santacut.domain.analysis.model.ScoringMessage.asksQuestion])
 * @property medianReplyMinutes 다른 사람 말 바로 뒤에 3시간 안에 보낸 말풍선 간격의 중앙값(분). 표본이 [ReplyGaps.MIN_SAMPLES]개보다 적으면 null이다.
 */
data class SpeakerTally(
    val speaker: String,
    @JsonProperty("message_count") val messageCount: Int,
    @JsonProperty("starter_count") val starterCount: Int,
    @JsonProperty("night_count") val nightCount: Int,
    @JsonProperty("question_count") val questionCount: Int,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("median_reply_minutes") val medianReplyMinutes: Int? = null,
) {
    @JsonIgnore
    fun isSelf(): Boolean = speaker == SELF

    /** 0~5시 말풍선 비율(0~1). 말풍선이 없으면 0이다. */
    fun nightRatio(): Double = if (messageCount <= 0) 0.0 else nightCount.toDouble() / messageCount

    /** 물음표 말풍선 비율(0~1). 말풍선이 없으면 0이다. */
    fun questionRatio(): Double = if (messageCount <= 0) 0.0 else questionCount.toDouble() / messageCount

    companion object {
        /** 응답에 싣는 본인 화자 표시. */
        const val SELF = "본인"
    }
}
