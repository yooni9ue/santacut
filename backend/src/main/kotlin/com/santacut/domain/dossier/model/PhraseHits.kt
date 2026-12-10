package com.santacut.domain.dossier.model

/**
 * 본인 메시지에서 한 번 이상 나온 허용 어휘 목록. 많이 쓴 말과 남들보다 유독 많이 쓴 말(특이도)을 고른다.
 * 횟수나 특이도가 같으면 key 순서로 정해 늘 같은 결과를 낸다.
 */
class PhraseHits(private val values: List<PhraseHit>) {
    /** 많이 쓴 말 상위 [FREQUENT_LIMIT]개. [MIN_FREQUENT_COUNT]번 이상 쓴 말만. */
    fun frequent(): PhraseTallies = PhraseTallies(
        values.filter { hit -> hit.count >= MIN_FREQUENT_COUNT }
            .sortedWith(compareByDescending<PhraseHit> { hit -> hit.count }.thenBy { hit -> hit.key })
            .take(FREQUENT_LIMIT)
            .map(PhraseHit::toTally),
    )

    /**
     * 한 번 이상 쓴 말 전부(많이 쓴 순, 같으면 key 순, [COUNTED_LIMIT]개까지). 장문 보고서 작가에게 분석 기간 전체로 센 횟수를 사실로 주려는 것이다
     * (이슈 #217: TOP 5에 없는 'ㄱ?'를 작가가 일부만 뽑은 말풍선에서 세어 22번을 10번으로 썼다).
     */
    fun counted(): PhraseTallies = PhraseTallies(
        values.filter { hit -> hit.count > 0 }
            .sortedWith(compareByDescending<PhraseHit> { hit -> hit.count }.thenBy { hit -> hit.key })
            .take(COUNTED_LIMIT)
            .map(PhraseHit::toTally),
    )

    /** 특이도 상위 [DISTINCT_LIMIT]개. 메시지 [messageCount]개 기준 최소 횟수(max(5, 메시지 수/200))를 넘은 말만. */
    fun distinctive(messageCount: Int): PhraseTallies {
        if (messageCount == 0) return PhraseTallies(emptyList())
        val minimum = maxOf(MIN_DISTINCT_COUNT, messageCount / DISTINCT_DIVISOR)
        return PhraseTallies(
            values.filter { hit -> hit.count >= minimum }
                .sortedWith(compareByDescending<PhraseHit> { hit -> hit.specificity(messageCount) }.thenBy { hit -> hit.key })
                .take(DISTINCT_LIMIT)
                .map(PhraseHit::toTally),
        )
    }

    companion object {
        const val FREQUENT_LIMIT = 5
        const val MIN_FREQUENT_COUNT = 3
        const val DISTINCT_LIMIT = 3
        const val MIN_DISTINCT_COUNT = 5
        const val DISTINCT_DIVISOR = 200

        /** 보고서 작가에게 주는 입버릇 횟수 수 상한. 입력이 너무 길어지지 않게 한다. */
        const val COUNTED_LIMIT = 40
    }
}
