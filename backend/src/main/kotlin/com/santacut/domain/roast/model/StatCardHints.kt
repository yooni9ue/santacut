package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.DossierMetric

/**
 * 작가 입력의 기록 카드 사실 목록(stat_cards, 작가 프롬프트 19판). 숫자 카드와 기록 카드가 근거 카드보다 먼저 크게 찍는 서버 값이다.
 * 리캡 2판 13차 심사에서 같은 대표 숫자('레전드' 34번)가 카드 서너 장에 되풀이돼 알찬 내용 점수가 깎였다. 작가에게 이 목록을 주고,
 * 근거 카드 한 줄이 이 숫자를 다시 말하면 떨어뜨리고 마지막 한 줄·산타의 한마디·캐릭터 한 줄은 벌점을 준다([restatedNumberIn]).
 */
class StatCardHints(private val values: List<StatCardHint>) {
    @JsonValue
    fun toList(): List<StatCardHint> = values.toList()

    fun isEmpty(): Boolean = values.isEmpty()

    /** 칩 [chipKey]가 기록 카드에 이미 찍힌 지표인지. 작가 입력 칩에 표시(on_stat_card)를 붙인다. */
    fun covers(chipKey: String): Boolean = values.any { hint -> chipKey in hint.coveredKeys }

    /** 기록 카드에 찍히는 글 전부. 캐릭터 한 줄의 숫자·근거 낱말 근거로 쓴다. */
    fun texts(): List<String> = values.flatMap(StatCardHint::texts)

    /**
     * 문장 [text]가 기록 카드에 이미 찍힌 수를 되풀이하면 그 수. 근거 글 [sources](고른 말풍선, 그 앞뒤 창)에 그대로 있는 수는 장면의 사실이라 되풀이로 보지 않는다.
     * [MIN_RESTATED] 아래 수와 시각('밤 11시', 장면을 말할 때 시각은 자연스럽다)은 보지 않는다. 없으면 null이다.
     */
    fun restatedNumberIn(text: String, sources: List<String> = emptyList()): String? {
        val shown = numbers()
        if (shown.isEmpty()) return null
        return NUMBER.findAll(HOUR.replace(text, " ")).map { match -> normalized(match.value) }
            .filter { number -> number in shown }
            .firstOrNull { number -> sources.none { source -> numbersIn(source).contains(number) } }
    }

    private fun numbers(): Set<String> = numbersCache ?: values.flatMap(StatCardHint::texts).flatMap(::numbersIn).toSet().also { built -> numbersCache = built }

    @Volatile
    private var numbersCache: Set<String>? = null

    companion object {
        val EMPTY = StatCardHints(emptyList())

        /** 되풀이로 보는 가장 작은 수. 0과 1은 '한 번', '1분 만에'처럼 장면에 흔하다. */
        private const val MIN_RESTATED = 2.0
        private const val NUMBERS_KIND = "NUMBERS"
        private const val STREAK_KEY = "longest_streak_days"
        private val NUMBER = Regex("[0-9][0-9,]*(?:\\.[0-9]+)?")
        private val HOUR = Regex("[0-9]+시(?!간)")

        private fun numbersIn(text: String): Set<String> =
            NUMBER.findAll(HOUR.replace(text, " ")).map { match -> normalized(match.value) }.filter { number -> (number.toDoubleOrNull() ?: 0.0) >= MIN_RESTATED }.toSet()

        private fun normalized(raw: String): String = raw.replace(",", "").trimEnd('.')

        /**
         * 숫자 카드 [numbers](없으면 null)와 기록 카드 [stats]로 만든다. 대화 종류 [groupChat]은 연속 줄 문구에만 쓴다.
         * 기록 카드는 덱 자리에 따라 일부만 실리지만, 실리지 않은 카드의 사실도 캐릭터 특징·요약 칸에 나오므로 모두 싣는다.
         */
        fun of(numbers: RecapNumbers?, stats: RecapStats, groupChat: Boolean? = null): StatCardHints {
            val head = numbers?.let { found ->
                StatCardHint(
                    NUMBERS_KIND, DossierMetric.MESSAGE_COUNT.key, found.bigValue(), found.comparison(), found.streakLine(groupChat),
                    setOf(DossierMetric.MESSAGE_COUNT.key, STREAK_KEY),
                )
            }
            val cards = stats.toList().map { stat ->
                StatCardHint(stat.kind.name, stat.metricKey, stat.bigValue, stat.comparison, stat.secondaryLine, stat.coveredKeys())
            }
            return StatCardHints(listOfNotNull(head) + cards)
        }
    }
}
