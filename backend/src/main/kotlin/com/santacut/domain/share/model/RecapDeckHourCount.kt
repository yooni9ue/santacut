package com.santacut.domain.share.model

/** 공유한 활동 카드의 시간대별 본인 말풍선 수(카드 내용 21판). [hour]는 0~23시다. */
data class RecapDeckHourCount(val hour: Int, val count: Int)
