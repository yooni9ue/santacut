package com.santacut.domain.roast.model

/**
 * 리캡 기록 카드(STAT)의 종류. 덱 안 순서는 선언 순서(시간대, 입버릇, 날짜, 스타일)다.
 * 덱에 자리가 모자라면 [priority]가 작은 것부터 남긴다. 입버릇이 가장 그 사람다운 카드라 먼저다.
 *
 * @property reveal 큰 값을 드러내는 연출 힌트
 * @property priority 자리가 모자랄 때 남기는 순서(작을수록 먼저)
 */
enum class RecapStatKind(val reveal: RecapReveal, val priority: Int) {
    TIME(RecapReveal.SLOT, 1),
    HABIT(RecapReveal.FLIP, 0),
    DAYS(RecapReveal.COUNT_UP, 2),
    STYLE(RecapReveal.FLIP, 3),
}
