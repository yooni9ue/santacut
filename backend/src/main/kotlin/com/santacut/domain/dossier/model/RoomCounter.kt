package com.santacut.domain.dossier.model

import com.santacut.domain.analysis.model.ScoringMessage

/**
 * 방 전체와 견줄 집계를 쌓는다. 화자 표시(`상대1` 등)별 말풍선 수는 순위·사람 수를 내는 데만 쓰고 저장하지 않는다.
 * 본인을 뺀 사람들의 메시지는 시간·요일 칸과 입버릇 사전 횟수만 더하고 본문은 남기지 않는다. 저장할 때는 시간대 칸 네 개([RoomBuckets])로 줄인다.
 */
class RoomCounter(private val catalog: DossierCatalog) {
    private val counts = HashMap<String, Int>()
    private val othersHourly = Counts.ofSize(HOURS)
    private val othersWeekday = Counts.ofSize(WEEKDAYS)
    private val othersPhrases = catalog.phrases.emptyCounts()
    private var othersTextCount = 0

    fun add(message: ScoringMessage) {
        counts.merge(message.speaker, 1, Int::plus)
        if (message.isSelf()) return
        othersHourly.add(message.localTime.hour)
        othersWeekday.add(DossierCalendar.dayOf(message).dayOfWeek.ordinal)
        if (message.isPlaceholder() || message.text.isBlank()) return
        othersTextCount++
        catalog.phrases.addCountsIn(message.normalizedFullText(), othersPhrases)
    }

    /**
     * 쌓은 방 집계. 본인 말이 없거나 다른 사람이 한 번도 말하지 않았으면 견줄 방이 없어 null이다.
     * 남들의 입버릇 횟수는 본인 입버릇 목록 [words]에 든 key만 남긴다.
     */
    fun stats(words: WordStats): RoomStats? {
        val self = counts[ScoringMessage.SELF] ?: return null
        val buckets = RoomBuckets.of(othersHourly.toList(), othersWeekday.toList())?.takeIf { found -> found.total > 0 } ?: return null
        val keys = (words.phrasesFrequent.toList() + words.phrasesDistinct.toList()).map(PhraseTally::key).toSet()
        return RoomStats(
            self + buckets.total, counts.size, counts.values.count { count -> count > self } + 1, othersTextCount, buckets,
            catalog.phrases.countsOf(othersPhrases).filterKeys(keys::contains),
            counts.filterKeys { speaker -> speaker != ScoringMessage.SELF }.values.count { count -> count >= RoomStats.ACTIVE_MIN_MESSAGES },
        )
    }

    companion object {
        private const val HOURS = 24
        private const val WEEKDAYS = 7
    }
}
