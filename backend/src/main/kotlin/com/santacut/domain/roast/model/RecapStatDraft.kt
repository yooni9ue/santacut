package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.Slots

/**
 * 문구를 고르기 전 기록 카드 하나의 서버 사실. 규칙([RecapTimeRule] 등)이 집계에서 만들고, [RecapStatTemplate]이 문구를 채워 [RecapStat]으로 바꾼다.
 *
 * @property templateKey recap/stats.json의 템플릿 key(예: TIME.dawn, HABIT.top_gap)
 * @property slots 문구 슬롯 값(서버가 단위까지 붙여 포맷한 값)
 * @property secondaryMetricKey 덧붙는 사실이 말하는 다른 지표 key. 없으면 null이다.
 * @property comparison 서버가 계산한 비교. 카드에 보이는 숫자와 같은 수로 계산하고, 정직하게 말할 거리가 없으면 null이다.
 * @property alsoShows 덧붙는 사실 줄에 함께 적힐 수 있는 다른 사실 key(입버릇 카드의 2위·3위 입버릇 등). 캐릭터·결론 카드가 이 사실을 되풀이하지 않게 한다.
 */
data class RecapStatDraft(
    val kind: RecapStatKind,
    val templateKey: String,
    val metricKey: String,
    val slots: Slots,
    val comparison: String?,
    val chart: RecapStatChart?,
    val secondaryMetricKey: String? = null,
    val alsoShows: Set<String> = emptySet(),
)
