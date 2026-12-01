package com.santacut.domain.roast.model

/**
 * 캐릭터 카드 특징과 결론 카드 요약 칸에 쓰는 사실 하나. 숫자는 모두 조서 집계의 실제 값이다.
 *
 * @property metricKey 사실이 말하는 지표 key. 같은 key는 한 목록에 한 번만 나온다.
 * @property label 요약 칸 이름(6자 이하, 예: 출몰, 출석)
 * @property value 요약 칸 값(10자 이하, 숫자와 단위가 있다, 예: 밤 11시, 187일)
 * @property trait 캐릭터 특징 한 줄(12자 이하, 예: 출석 187일)
 */
data class RecapFact(val metricKey: String, val label: String, val value: String, val trait: String)
