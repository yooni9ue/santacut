package com.santacut.application.roast.result

/**
 * 결론 카드 요약 칸 하나. 숫자·기록 카드의 큰 값을 이름과 함께 한 칸에 찍는다.
 *
 * @property label 칸 이름(예: 말풍선, 출몰, 입버릇)
 * @property value 큰 값(예: 3,412개, 밤 11시, '빨리' 141번)
 */
data class RecapHighlightResult(val label: String, val value: String)
