package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckMonthCount

/** 활동 카드의 달별 본인 말풍선 수. [month]는 1~12다. */
data class RecapMonthCount(val month: Int, val count: Int) {
    fun toDeck(): RecapDeckMonthCount = RecapDeckMonthCount(month, count)
}
