package com.santacut.application.roast.result

import com.santacut.domain.dossier.model.Slots

/**
 * 조회 때 덱에 남은 서버 고정 문장([RecapReplacements.isGeneric])을 이 덱의 사실 문장으로 바꾸거나 뺀다(17차, 18차).
 * 18차 심사: 서버가 바꿔 넣은 '밤마다 켜진 말풍선, 산타가 다 봄.', "'진짜' 한마디로 한 해 정리.", "'뭐임' 나올 때마다 밑줄", 칭호 '밤 출몰러'가
 * 여러 덱에 똑같이 찍혀 가장 크게 깎였다. 그래서 서버 문장은 덱 값 두 개(입버릇과 횟수, 피크 시각, 말풍선 수, 최장 연속)를 엮은 사실 문장으로만 쓰고,
 * 엮을 값이 없으면 바꾸지 않거나(판정 한 줄·마지막 한 줄은 늘 있는 자리) 뺀다(산타의 한마디, 캐릭터 한 줄, 근거 한 줄).
 *
 * - 칭호: 고정 문장이거나 덱 숫자와 거꾸로인 방향 말([accepts], 예: 물음표 2%에 '물음표살포기', 새벽 2%에 '밤 출몰러')이면 덱 입버릇 칭호로 바꾼다.
 * - 판정 한 줄·마지막 한 줄: 자리마다 다른 사실 짝으로 만든 문장이라 두 자리가 같은 문장이 되지 않는다.
 * - 산타의 한마디·캐릭터 한 줄·근거 한 줄: 숫자를 쓰지 않거나 장면을 써야 하는 자리라 서버 고정 문장이면 뺀다(null).
 *
 * 덱 값은 덱이 이미 보여 준 기록에서 읽는다: 입버릇 기록 카드의 순위 줄(없으면 큰 값)의 입버릇과 횟수, 시간대 카드의 피크 시각, 날짜 카드의 가장 불탄 날,
 * 숫자 카드의 말풍선 수와 최장 연속. 덱에서 이미 [MAX_CARDS]장에 나온 입버릇·숫자는 쓰지 않는다(한 사실 두 장 규칙, [RecapFactBudget]). 피크 시각은 사실 되풀이 셈에 들지 않는다.
 * 칭호는 캐릭터·결론 두 장에 함께 찍히지만 한 자리로 센다. 틀은 덱 시드 [seed]로 자리마다 고른다.
 *
 * @property replacements 고정 문장인지 가리는 서버 대체 글 묶음
 * @property seed 덱 시드
 * @property accepts 글에 덱 숫자와 거꾸로인 방향 말이 없는지. 기록 카드 재료가 없으면 늘 참이다.
 */
class RecapPlainLines(private val replacements: RecapReplacements, private val seed: Int, private val accepts: (String) -> Boolean = { true }) {
    /** [cards]의 고정 문장을 바꾸거나 뺀 덱. 자리마다 덱을 다시 세어 한 입버릇이 두 장을 넘지 않게 한다. 카드 순서와 종류는 그대로다. */
    fun applyTo(cards: List<RecapCard>): List<RecapCard> =
        listOf(::withTitle, ::withVerdict, ::withFinal, ::withoutPlainLines).fold(cards) { deck, step -> step(deck) }

    /** 칭호는 캐릭터·결론 두 장에 함께 찍혀 덱에 아직 안 나온 입버릇을 먼저 쓴다. 방향이 거꾸로인 칭호는 이미 나온 입버릇이라도 바꾼다. */
    private fun withTitle(cards: List<RecapCard>): List<RecapCard> {
        val title = cards.firstNotNullOfOrNull { card -> (card as? RecapConclusionCard)?.title ?: (card as? RecapPersonaCard)?.title } ?: return cards
        val wrongWay = !accepts(title)
        if (!replacements.isGeneric(title) && !wrongWay) return cards
        val fresh = filled(cards, TITLES, MAX_TITLE, seed) ?: return cards
        return cards.map { card ->
            when (card) {
                is RecapConclusionCard -> card.copy(title = fresh)
                is RecapPersonaCard -> card.copy(title = fresh)
                else -> card
            }
        }
    }

    private fun withVerdict(cards: List<RecapCard>): List<RecapCard> = cards.map { card ->
        if (card is RecapVerdictCard) card.copy(verdictLine = swapped(card.verdictLine, cards, VERDICTS, MAX_VERDICT, VERDICT_OFFSET)) else card
    }

    private fun withFinal(cards: List<RecapCard>): List<RecapCard> = cards.map { card ->
        if (card is RecapConclusionCard) card.copy(finalLine = swapped(card.finalLine, cards, FINALS, MAX_FINAL, FINAL_OFFSET)) else card
    }

    /** 산타의 한마디·캐릭터 한 줄·근거 한 줄 가운데 서버 고정 문장을 뺀 덱. */
    private fun withoutPlainLines(cards: List<RecapCard>): List<RecapCard> = cards.map { card ->
        when {
            card is RecapConclusionCard && replacements.isGeneric(card.santaMemo) -> card.copy(santaMemo = null)
            card is RecapPersonaCard && replacements.isGeneric(card.personaLine) -> card.copy(personaLine = null)
            card is RecapEvidenceCard && replacements.isGeneric(card.line) -> card.copy(line = null)
            else -> card
        }
    }

    private fun swapped(text: String, cards: List<RecapCard>, templates: List<String>, maxLength: Int, offset: Int): String =
        if (replacements.isGeneric(text)) filled(cards, templates, maxLength, seed + offset) ?: text else text

    /**
     * [templates]를 덱 값으로 채운 문장. 한 사실 두 장 규칙을 지키는 값으로 먼저 채우고, 안 되면 입버릇 상한을 풀고(덜 나온 입버릇부터),
     * 그래도 안 되면 숫자 상한도 푼다. 고정 문장이 남는 것보다 사실 되풀이가 낫다(18차). 숫자 되풀이는 뒤에서 [RecapFactBudget]이 덜어 낸다.
     */
    private fun filled(cards: List<RecapCard>, templates: List<String>, maxLength: Int, seed: Int): String? =
        Budget.entries.firstNotNullOfOrNull { budget -> Facts.of(cards, budget).fill(templates, maxLength, seed) }

    /** 덱 값을 고를 때의 상한. 한 사실 두 장 규칙을 다 지키거나, 입버릇만 풀거나, 다 푼다. */
    private enum class Budget { STRICT, PHRASES_OPEN, ALL_OPEN }

    /** 덱 값. 입버릇 [phrases](표기, 횟수 표시)와 피크 시각 [hour](예: 밤 10시), 가장 불탄 날 [busiest](예: 하루 14개), 말풍선 수 [messages](예: 592개), 최장 연속 [streak](예: 3일). */
    private class Facts(
        private val phrases: List<Pair<String, String?>>,
        private val hour: String?,
        private val busiest: String?,
        private val messages: String?,
        private val streak: String?,
    ) {
        /** [templates]를 덱 값으로 채워 [maxLength]자 안인 후보 가운데 [seed]로 하나. 입버릇을 품은 틀을 먼저 본다. 빈 자리가 남는 틀은 쓰지 않는다. */
        fun fill(templates: List<String>, maxLength: Int, seed: Int): String? = (phrases.map { (phrase, count) ->
            Slots.of(PHRASE to phrase, COUNT to count, HOUR to hour, BUSIEST to busiest, MESSAGES to messages, STREAK to streak)
        } + Slots.of(HOUR to hour, BUSIEST to busiest, MESSAGES to messages, STREAK to streak)).firstNotNullOfOrNull { slots -> pickFilled(templates, slots, maxLength, seed) }

        companion object {
            /**
             * [cards]에서 읽은 덱 값. [budget]이 [Budget.STRICT]면 새로 한 장에 더 찍어도 덱에서 [MAX_CARDS]장을 넘지 않는 입버릇·숫자만 남기고,
             * 입버릇 상한을 풀면 덜 나온 입버릇부터, 같으면 순위가 낮은 입버릇부터 둔다(대표 입버릇이 덱에 또 찍히지 않게). 칭호는 캐릭터·결론 두 장에 함께 찍히지만 한 자리로 센다.
             */
            fun of(cards: List<RecapCard>, budget: Budget): Facts {
                val stats = cards.filterIsInstance<RecapStatCard>()
                val habit = stats.firstOrNull { card -> card.stat == HABIT_STAT }
                val numbers = cards.filterIsInstance<RecapNumbersCard>().firstOrNull()
                val ranked = (habit?.ranking.orEmpty().ifEmpty { listOfNotNull(habit?.bigValue) }.ifEmpty { numbers?.ranking.orEmpty() })
                    .mapNotNull { text -> RANKED.find(text)?.let { match -> match.groupValues[1] to match.groupValues[2].ifBlank { null } } }
                val open = if (budget == Budget.STRICT) {
                    ranked.filter { (phrase, _) -> cardsWith(cards, phrase) < MAX_CARDS }
                } else {
                    ranked.withIndex().sortedWith(compareBy({ entry -> cardsWith(cards, entry.value.first) }, { entry -> -entry.index })).map { entry -> entry.value }
                }
                val hour = (stats.firstOrNull { card -> card.metricKey == PEAK_HOUR_KEY }?.bigValue ?: numbers?.peakValue)?.takeIf { value -> HOUR_VALUE.matches(value) }
                val busiest = stats.firstOrNull { card -> card.stat == DAYS_STAT }?.bigValue?.takeIf { value -> value.startsWith(DAY_PREFIX) }
                val streak = numbers?.longestStreakDays?.takeIf { days -> days >= MIN_STREAK }?.let { days -> "$days$DAY_UNIT" }
                val fresh = { value: String? -> value?.takeIf { found -> budget == Budget.ALL_OPEN || cardsWithAmount(cards, found) < MAX_CARDS } }
                return Facts(open, hour, fresh(busiest), fresh(numbers?.bigValue), fresh(streak))
            }

            /** [value]('592개', '하루 14개'에서는 '14개')의 숫자를 품은 카드 수. 사실 되풀이 셈([RecapFactBudget])과 같이 앞이 숫자인 자리는 세지 않는다. */
            private fun cardsWithAmount(cards: List<RecapCard>, value: String): Int {
                val pattern = Regex("(?<![0-9.,])" + Regex.escape(value.substringAfterLast(SPACE)))
                return cards.count { card -> RecapCardTexts.of(card).any(pattern::containsMatchIn) }
            }

            private fun cardsWith(cards: List<RecapCard>, phrase: String): Int =
                cards.count { card -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, phrase) } }
        }
    }

    companion object {
        /** 한 사실이 덱에 나와도 되는 카드 수. */
        private const val MAX_CARDS = 2
        private const val VERDICT_OFFSET = 0
        private const val FINAL_OFFSET = 1
        private const val MAX_TITLE = 8
        private const val MAX_VERDICT = 28
        private const val MAX_FINAL = 22

        /** 최장 연속을 사실로 쓰는 최소 일수. 하루 연속은 사실이 아니다. */
        private const val MIN_STREAK = 2
        private const val DAY_UNIT = "일"
        private const val HABIT_STAT = "HABIT"
        private const val DAYS_STAT = "DAYS"
        private const val DAY_PREFIX = "하루 "
        private const val SPACE = " "
        private const val BUSIEST = "busiest"
        private const val PEAK_HOUR_KEY = "peak_hour"
        private const val PHRASE = "phrase"
        private const val COUNT = "count"
        private const val HOUR = "hour"
        private const val MESSAGES = "messages"
        private const val STREAK = "streak"
        private val RANKED = Regex("^'([^']+)'\\s*([0-9,]+번)?")
        private val HOUR_VALUE = Regex("^(새벽|오전|낮|오후|저녁|밤) [0-9]{1,2}시$")

        /** 칭호(8자 이하). 덱 입버릇을 품어 덱마다 다르다. 시간대 칭호('밤 출몰러')는 새벽 비율과 거꾸로 읽혀(18차) 쓰지 않는다. */
        private val TITLES = listOf("'{phrase}' 장인", "'{phrase}' 단골")

        /** 판정 한 줄. 덱 값 두 개를 엮는다(입버릇 횟수·피크 시각, 말풍선 수·입버릇 횟수, 말풍선 수·피크 시각, 피크 시각·가장 불탄 날). */
        private val VERDICTS = listOf(
            "'{phrase}' {count}, 피크는 {hour}.", "말풍선 {messages} 중 '{phrase}'{phrase:이} {count}.", "말풍선 {messages}, 피크는 {hour}.",
            "피크는 {hour}, 최고 기록은 {busiest}.",
        )

        /** 마지막 한 줄. 판정 한 줄과 다른 문장 꼴(입버릇 횟수, 말풍선 수·최장 연속, 피크 시각·최장 연속, 피크 시각·가장 불탄 날)이다. */
        private val FINALS = listOf(
            "'{phrase}' {count} 싣고 썰매 출발.", "{messages}에 최장 {streak} 연속 출석.", "{hour} 단골로 {streak} 연속 출석.", "{hour} 단골, {busiest}까지 찍음.",
        )

        /** [templates]를 [slots]로 채울 수 있고 [maxLength]자 안인 후보 가운데 [seed] 자리부터 돌려 첫 후보. */
        private fun pickFilled(templates: List<String>, slots: Slots, maxLength: Int, seed: Int): String? {
            val filled = templates.mapNotNull(slots::fillOrNull).filter { text -> text.codePointCount(0, text.length) <= maxLength }
            if (filled.isEmpty()) return null
            val start = seed.mod(filled.size)
            return (filled.drop(start) + filled.take(start)).first()
        }
    }
}
