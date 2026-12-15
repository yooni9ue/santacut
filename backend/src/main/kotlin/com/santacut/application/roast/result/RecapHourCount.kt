package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckHourCount

/** 활동 카드의 시간대별 본인 말풍선 수. [hour]는 0~23시다. */
data class RecapHourCount(val hour: Int, val count: Int) {
    fun toDeck(): RecapDeckHourCount = RecapDeckHourCount(hour, count)
}
