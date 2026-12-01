package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierMetric

/**
 * 리캡 기록 카드(STAT)의 종류. 덱 안 순서는 선언 순서(시간대, 입버릇, 날짜, 스타일)다.
 * 덱에 자리가 모자라면 [priority]가 작은 것부터 남긴다. 입버릇이 가장 그 사람다운 카드라 먼저다.
 *
 * @property reveal 큰 값을 드러내는 연출 힌트
 * @property priority 자리가 모자랄 때 남기는 순서(작을수록 먼저)
 * @property alsoCovers 이 종류 카드가 덧붙는 사실로 늘 말하는 다른 사실 key. 캐릭터 특징·요약 칸이 같은 사실을 되풀이하지 않게 한다.
 */
enum class RecapStatKind(val reveal: RecapReveal, val priority: Int, val alsoCovers: Set<String> = emptySet()) {
    TIME(RecapReveal.SLOT, 1),
    HABIT(RecapReveal.FLIP, 0),
    DAYS(RecapReveal.COUNT_UP, 2, setOf(DossierMetric.ACTIVE_DAYS.key, RecapExtraFacts.TOP_WEEKDAY_KEY)),
    STYLE(RecapReveal.FLIP, 3),
}
