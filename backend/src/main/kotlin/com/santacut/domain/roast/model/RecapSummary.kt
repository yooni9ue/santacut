package com.santacut.domain.roast.model

/**
 * 캐릭터 카드 특징, 결론 카드 요약 칸과 대표 칩을 고른다. 한 사실은 덱에서 많아야 두 장에만 나온다(15차 판정: '뭐임' 38번이 입버릇·캐릭터·결론 세 장에,
 * 최장 연속이 숫자·캐릭터·결론 세 장에 찍혀 덱마다 감점됐다). 그래서 덱에 실은 기록 카드가 이미 크게 보여 준 사실은 되풀이하지 않고, 덱에 싣지 못한 기록,
 * 덧붙는 사실([RecapExtraFacts])을 먼저 쓴다. 숫자 카드가 보여 주는 말풍선 수·방 지분·최장 연속은 요약 칸에만 한 번 더 싣고 특징에는 싣지 않는다.
 * 모자랄 때만 기록 카드의 사실로 채운다. 숫자는 모두 조서 집계의 실제 값이다.
 *
 * @property shown 덱에 실은 기록 카드
 * @property unused 자리가 모자라 덱에 싣지 못한 기록 카드
 * @property numbers 조서 숫자. 집계가 없으면 null이다.
 * @property extras 덧붙는 사실
 * @property chipKeys 덱 근거 카드의 칩 key. 입버릇 칩은 덧붙는 입버릇 사실과 같은 횟수를 찍으므로 그 입버릇 사실을 되풀이하지 않는다.
 * 지표 칩(ㅋ 밀도)은 덧붙는 사실(ㅋㅎ 개수)과 다른 숫자라 빼지 않는다.
 * @property heroKey 결론 대표 칩 key. 없으면 null이다. 대표 입버릇과 같은 입버릇 사실도 되풀이하지 않는다.
 */
class RecapSummary(
    private val shown: RecapStats,
    private val unused: RecapStats,
    private val numbers: RecapNumbers?,
    private val extras: List<RecapFact>,
    private val chipKeys: Set<String> = emptySet(),
    private val heroKey: String? = null,
) {
    /**
     * 캐릭터 특징 많아야 [MAX_TRAITS]줄. 요약 칸에 없는 덧붙는 사실, 그다음 요약 칸에 없는 기록 카드 사실 순이다. 요약 칸에 이미 있는 사실은 다시 싣지 않는다.
     * 숫자 카드의 최장 연속은 싣지 않고, 쓸 사실이 하나도 없을 때(기록 카드 재료가 없는 결과)만 싣는다.
     */
    fun traits(): List<String> = traitFacts().map(RecapFact::trait)

    /**
     * 요약 칸 많아야 [MAX_HIGHLIGHTS]칸(여섯 칸). 말풍선 수, 방 지분(방 집계가 있으면, 13차), 최장 연속(있으면), 그리고 기록 카드에 없는 사실로 채우고 모자라면 기록 카드 사실을 쓴다.
     * 덧붙는 입버릇 사실은 [MAX_HIGHLIGHT_PHRASES]칸까지만 쓴다(요약 칸이 입버릇으로 채워지지 않게, 15차 리뷰). 조서 숫자가 없으면 빈 목록이다.
     */
    fun highlights(): List<RecapFact> {
        val base = baseHighlights()
        if (base.isEmpty()) return base
        val taken = (base + traitFacts() + listOfNotNull(reservedSpare())).map(RecapFact::metricKey).toSet()
        val extra = (fresh() + shown.facts()).filterNot { fact -> fact.metricKey in taken || (isPhrase(fact) && base.any(::isPhrase)) }
        return (base + extra).distinctBy(RecapFact::metricKey).take(MAX_HIGHLIGHTS)
    }

    /**
     * 요약 칸 앞 [BASE_HIGHLIGHTS]칸(15차까지의 네 칸). 말풍선 수, 방 지분, 최장 연속, 기록 카드에 없는 사실, 기록 카드 사실 순이다. 특징은 이 네 칸에 없는 사실로 고르고,
     * 16차에 늘린 다섯·여섯째 칸은 특징에도 없는 사실(덧붙는 사실 먼저, 모자라면 기록 카드 큰 값)로 채워 특징이 줄지 않게 한다.
     */
    private fun baseHighlights(): List<RecapFact> {
        val found = numbers ?: return emptyList()
        val head = listOfNotNull(found.messageFact(), found.roomFact(), found.streakFact())
        val phrases = fresh().filter(::isPhrase).take(MAX_HIGHLIGHT_PHRASES).toSet()
        val spare = fresh().filter { fact -> !isPhrase(fact) || fact in phrases }
        return (head + spare + shown.facts()).distinctBy(RecapFact::metricKey).take(BASE_HIGHLIGHTS)
    }

    /**
     * 요약 칸·특징·대표 칩이 쓴 사실 key(카드마다 한 번). 보조 사실([RecapDetails])이 한 사실을 덱에서 두 장 넘게 싣지 않도록 센다(16차 리뷰 M4).
     * 요약 칸과 특징은 같은 사실을 함께 쓰지 않는다. 대표 칩은 되풀이가 아니면 캐릭터·결론 두 장에 찍히고, 되풀이면 결론 카드에 대신 찍는 사실 하나다.
     */
    fun usedKeys(): List<String> {
        val hero = if (repeatsHero()) listOfNotNull(reservedSpare()?.metricKey) else listOfNotNull(heroKey, heroKey)
        return (highlights() + traitFacts()).map(RecapFact::metricKey) + hero
    }

    /** 대표 칩([heroKey])이 덱의 기록 카드나 근거 카드가 이미 보여 준 사실인지. 그렇다면 캐릭터·결론 카드에 같은 숫자를 다시 찍지 않는다. */
    fun repeatsHero(): Boolean = heroKey != null && (heroKey in shown.coveredKeys() || heroKey in chipKeys)

    /**
     * 결론 카드 대표 칩 자리에 대신 찍을 사실(특징 꼴, 예: ㅋㅎ 639개). 대표 칩이 이미 다른 카드에 나왔을 때 쓴다([repeatsHero]).
     * 요약 칸에도 특징에도 없는 덧붙는 사실이다. 그런 사실이 없으면 이미 두 장에 나온 사실을 다시 쓰지 않게 null이다(15차 리뷰).
     */
    fun spareHeroFact(): String? = reservedSpare()?.trait

    /** 대표 칩이 되풀이될 때 결론 대표 칩 자리에 남겨 두는 사실. 앞 네 칸 요약 칸과 특징에 없는 첫 덧붙는 사실이고, 다섯·여섯째 요약 칸은 이 사실을 쓰지 않는다. */
    private fun reservedSpare(): RecapFact? {
        if (!repeatsHero()) return null
        val used = (baseHighlights() + traitFacts()).map(RecapFact::metricKey).toSet()
        return fresh().firstOrNull { fact -> fact.metricKey !in used }
    }

    private fun traitFacts(): List<RecapFact> {
        val highlighted = baseHighlights().map(RecapFact::metricKey).toSet()
        return (fresh() + shown.facts()).filterNot { fact -> fact.metricKey in highlighted }
            .distinctBy(RecapFact::metricKey).take(MAX_TRAITS).ifEmpty { listOfNotNull(numbers?.streakFact()) }
    }

    /** 기록 카드가 보여 주지 않은 사실: 덱에 없는 기록, 기록 카드가 덧붙는 사실로 말하지 않았고 근거 칩과 같은 입버릇도 아닌 덧붙는 사실 순. */
    private fun fresh(): List<RecapFact> {
        val covered = shown.coveredKeys()
        return (unused.facts() + extras).filterNot { fact -> fact.metricKey in covered || isChipPhrase(fact) }.distinctBy(RecapFact::metricKey)
    }

    private fun isPhrase(fact: RecapFact): Boolean = fact.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX)

    private fun isChipPhrase(fact: RecapFact): Boolean =
        fact.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX) && (fact.metricKey in chipKeys || fact.metricKey == heroKey)

    companion object {
        const val MAX_TRAITS = 3
        /** 요약 칸 상한(16차에 네 칸에서 여섯 칸으로 늘렸다, 오너 요구 "고봉밥처럼 꽉꽉"). */
        const val MAX_HIGHLIGHTS = 6

        /** 특징보다 먼저 고르는 요약 칸 수(15차까지의 상한). */
        private const val BASE_HIGHLIGHTS = 4

        /** 요약 칸에 싣는 덧붙는 입버릇 사실의 상한. */
        const val MAX_HIGHLIGHT_PHRASES = 1
    }
}
