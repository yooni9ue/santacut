package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 본인과 가장 많이 주고받은 상대(심판 덱 관계 카드). 주고받은 횟수는 시각순으로 이웃한 두 말풍선이 본인과 그 상대 사이에서 바뀐 횟수다(어느 쪽 차례든 센다).
 *
 * @property speaker 가린 화자 표시(`상대1` 꼴)
 * @property exchangeCount 본인과 그 상대 사이에서 차례가 바뀐 횟수
 * @property medianReplyMinutes 그 상대 말 바로 뒤에 본인이 3시간 안에 답한 간격의 중앙값(분). 표본이 [ReplyGaps.MIN_SAMPLES]개보다 적으면 null이다.
 */
data class PartnerTally(
    val speaker: String,
    @JsonProperty("exchange_count") val exchangeCount: Int,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("median_reply_minutes") val medianReplyMinutes: Int? = null,
)
