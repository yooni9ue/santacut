package com.santacut.domain.roast.model

/**
 * 기록 카드의 막대 그래프. [type]은 bar24(시간대 24칸)나 bar12(달 12칸)이고, [highlight]는 밝힐 칸 번호(0부터)다.
 */
data class RecapStatChart(val type: String, val values: List<Int>, val highlight: Int)
