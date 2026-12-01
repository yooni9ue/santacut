package com.santacut.domain.roast.model

/**
 * 리캡 기록 카드가 큰 값을 드러내는 연출 힌트. 화면은 이 값에 맞춰 숫자를 올리거나(COUNT_UP), 슬롯처럼 돌리거나(SLOT), 카드를 뒤집는다(FLIP).
 * 모르는 값이면 연출 없이 그려도 된다.
 */
enum class RecapReveal {
    COUNT_UP,
    SLOT,
    FLIP,
}
