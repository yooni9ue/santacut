package com.santacut.domain.roast.model

/**
 * 심판 덱 선고 카드의 선물 이름. 규칙으로만 정한다: 컷 아래면 [COAL], 컷 위면 유형의 선물([JudgmentType.gift])에 총점 구간 꾸밈말을 붙인다.
 * [GOLD_HUNDREDTHS] 이상은 "황금", [SHINY_HUNDREDTHS] 이상은 "반짝이는", 그 아래는 꾸밈말 없이 쓴다.
 */
object GiftName {
    const val COAL = "석탄"
    const val GOLD_HUNDREDTHS = 8500
    const val SHINY_HUNDREDTHS = 7500
    private const val GOLD = "황금 "
    private const val SHINY = "반짝이는 "

    /** 총점 [hundredths](100분의 1점), 선물 여부 [passed], 유형 [type]의 선물 이름. */
    fun of(hundredths: Int, passed: Boolean, type: JudgmentType): String = when {
        !passed -> COAL
        hundredths >= GOLD_HUNDREDTHS -> GOLD + type.gift
        hundredths >= SHINY_HUNDREDTHS -> SHINY + type.gift
        else -> type.gift
    }
}
