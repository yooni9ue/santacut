package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDateTime

/**
 * 장면 사실([SceneFact])의 앞뒤 창 메시지 하나(recap-report 13판). 본문은 싣지 않고 때와 간격, 끼어든 사람만 싣는다.
 *
 * @property order 창 자리 표시(`앞1`, `뒤2`, [ContextLine.orderTagOf])
 * @property time 보낸 한국 시각(분 단위로 자른 것). 작가 입력에는 [at]으로만 싣는다.
 * @property gapMinutes 가운데 줄에서 이 메시지까지 분(앞이면 음수). 두 시각을 분 단위로 자른 뒤 잰다.
 * @property otherBetween 가운데 줄과 이 메시지 사이에 본인이 아닌 사람이 보낸 메시지가 있는지(있으면 '연달아'가 아니다)
 * @property sameBurst 이 메시지가 가운데 줄과 같은 연달아 묶음 안의 본인 메시지인지
 */
data class SceneNeighbor(
    val order: String,
    @get:JsonIgnore val time: LocalDateTime,
    @get:JsonProperty("gap_minutes") val gapMinutes: Long,
    @get:JsonProperty("other_between") val otherBetween: Boolean,
    @get:JsonProperty("same_burst") val sameBurst: Boolean,
) {
    /** 작가 입력 꼴 보낸 때(`03-17 14:38`). */
    val at: String
        get() = SceneFact.format(time)
}
