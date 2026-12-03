package com.santacut.domain.roast.model

/**
 * 숫자·기록 카드에 보조 사실을 나눠 싣는다(16차, 오너 요구: 카드마다 큰 숫자 + 비교 + 보조 사실 2~3개). 덱 앞에서부터 카드마다 [MAX_PER_CARD]개까지 고른다.
 * 한 사실은 덱에서 두 장을 넘지 않는다: 이미 다른 자리(기록 카드 큰 값·덧붙는 사실, 요약 칸, 특징, 근거 칩)에 [usedKeys] 나온 횟수와 보조 사실로 싣는 횟수를 함께 센다.
 * 그 카드가 이미 보여 주는 사실은 싣지 않고, 그 카드 종류에 어울리는 사실을 먼저, 같은 어울림이면 덱에 덜 나온 사실을 먼저 고른다(16차 리뷰 L5). 숨긴 말 [hiddenWords](대표 입버릇)를 품은 사실은 싣지 않는다.
 * 고르면서 쓴 횟수를 기억하므로 덱 하나에 하나를 만들어 카드 순서대로 [next]를 부른다.
 */
class RecapDetails(
    private val pool: List<RecapDetail>,
    usedKeys: List<String>,
    private val hiddenWords: Set<String> = emptySet(),
) {
    private val uses: MutableMap<String, Int> = usedKeys.groupingBy { key -> key }.eachCount().toMutableMap()

    /** [kind] 카드(숫자 카드면 null)가 이미 보여 주는 사실 key [covered]를 뺀 보조 사실 줄. 모자라면 [MIN_PER_CARD]개보다 적을 수 있다. */
    fun next(kind: RecapStatKind?, covered: Set<String>): List<String> {
        val open = pool.filter { detail ->
            detail.fact.metricKey !in covered && (uses[detail.fact.metricKey] ?: 0) < MAX_CARDS_PER_FACT && hiddenWords.none(detail.fact.trait::contains)
        }
        val picked = open.sortedWith(compareBy({ detail -> if (detail.kind == kind) 0 else 1 }, { detail -> uses[detail.fact.metricKey] ?: 0 }))
            .distinctBy { detail -> detail.fact.metricKey }
            .take(MAX_PER_CARD)
        picked.forEach { detail -> uses.merge(detail.fact.metricKey, 1, Int::plus) }
        return picked.map { detail -> detail.fact.trait }
    }

    companion object {
        const val MIN_PER_CARD = 2
        const val MAX_PER_CARD = 3

        /**
         * 한 사실이 덱에 나와도 되는 카드 수(18차: 2 → 1). 보조 사실은 다른 자리(큰 값·덧붙는 사실·요약 칸·특징·근거 칩)가 이미 보여 준 사실이면 싣지 않고,
         * 보조 사실끼리도 한 번만 싣는다. 18차 심사: '주말 35%'·'피크 달 10월 · 63개'·'새벽 33%'가 두세 장의 보조 사실에 되풀이됐다.
         */
        const val MAX_CARDS_PER_FACT = 1

        val EMPTY = RecapDetails(emptyList(), emptyList())
    }
}
