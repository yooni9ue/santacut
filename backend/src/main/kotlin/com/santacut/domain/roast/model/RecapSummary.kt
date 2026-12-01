package com.santacut.domain.roast.model

/**
 * 캐릭터 카드 특징과 결론 카드 요약 칸을 고른다. 덱에 실은 기록 카드가 이미 크게 보여 준 사실은 되풀이하지 않고, 덱에 싣지 못한 기록,
 * 최장 연속, 덧붙는 사실([RecapExtraFacts])을 먼저 쓴다. 그것만으로 모자랄 때만 기록 카드의 사실로 채운다. 숫자는 모두 조서 집계의 실제 값이다.
 *
 * @property shown 덱에 실은 기록 카드
 * @property unused 자리가 모자라 덱에 싣지 못한 기록 카드
 * @property numbers 조서 숫자. 집계가 없으면 null이다.
 * @property extras 덧붙는 사실
 */
class RecapSummary(
    private val shown: RecapStats,
    private val unused: RecapStats,
    private val numbers: RecapNumbers?,
    private val extras: List<RecapFact>,
) {
    /** 캐릭터 특징 많아야 [MAX_TRAITS]줄. 덱에 없는 기록, 최장 연속, 덧붙는 사실, 그다음 기록 카드 사실 순이다. */
    fun traits(): List<String> = (fresh(listOfNotNull(numbers?.streakFact())) + shown.facts()).distinctBy(RecapFact::metricKey)
        .take(MAX_TRAITS).map(RecapFact::trait)

    /**
     * 요약 칸 많아야 [MAX_HIGHLIGHTS]칸. 말풍선 수, 방 지분(방 집계가 있으면, 13차), 최장 연속(있으면), 그리고 기록 카드에 없는 사실로 채우고 모자라면 기록 카드 사실을 쓴다.
     * 조서 숫자가 없으면 빈 목록이다.
     */
    fun highlights(): List<RecapFact> {
        val found = numbers ?: return emptyList()
        val head = listOfNotNull(found.messageFact(), found.roomFact(), found.streakFact())
        return (head + fresh(emptyList()) + shown.facts()).distinctBy(RecapFact::metricKey).take(MAX_HIGHLIGHTS)
    }

    /** 기록 카드가 보여 주지 않은 사실: 덱에 없는 기록, [first], 기록 카드가 덧붙는 사실로 말하지 않은 덧붙는 사실 순. */
    private fun fresh(first: List<RecapFact>): List<RecapFact> {
        val covered = shown.coveredKeys()
        return (unused.facts() + first + extras).filterNot { fact -> fact.metricKey in covered }
    }

    companion object {
        const val MAX_TRAITS = 3
        const val MAX_HIGHLIGHTS = 4
    }
}
