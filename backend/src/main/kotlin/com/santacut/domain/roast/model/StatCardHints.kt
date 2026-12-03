package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.DossierMetric

/**
 * 작가 입력의 기록 카드 사실 목록(stat_cards, 작가 프롬프트 19판). 숫자 카드와 기록 카드가 근거 카드보다 먼저 크게 찍는 서버 값이다.
 * 리캡 2판 13차 심사에서 같은 대표 숫자('레전드' 34번)가 카드 서너 장에 되풀이돼 알찬 내용 점수가 깎였다. 작가에게 이 목록을 주고,
 * 근거 카드 한 줄이 이 숫자를 다시 말하면 떨어뜨리고 판정 한 줄·마지막 한 줄·산타의 한마디·캐릭터 한 줄은 벌점을 준다([restatedNumberIn]).
 * 숫자는 단위까지 함께 견준다('27번', '41%'). 순위('1위'), 사람 수('5명'), 달·날짜('8월 14일')는 사실을 되풀이한 것으로 보지 않는다.
 */
class StatCardHints(private val values: List<StatCardHint>) {
    @JsonValue
    fun toList(): List<StatCardHint> = values.toList()

    fun isEmpty(): Boolean = values.isEmpty()

    /**
     * 칩이 기록 카드에 이미 찍힌 지표인지. 칩 key가 카드의 지표 key이거나, 칩 글자(이름과 값, [chip])가 카드 글에 그대로 있으면 찍힌 것이다
     * (입버릇 카드 덧붙는 사실의 2위·3위 입버릇 "'아냐' 6번"). 작가 입력 칩에 표시(on_stat_card)를 붙인다.
     */
    fun covers(chipKey: String, chip: RoastChip? = null): Boolean =
        values.any { hint -> chipKey in hint.coveredKeys } || chip?.let { shown -> texts().any { text -> shown.label + SPACE + shown.value in text } } == true

    /** 기록 카드에 찍히는 글 전부. 캐릭터 한 줄의 숫자·근거 낱말 근거로 쓴다. */
    fun texts(): List<String> = values.flatMap(StatCardHint::texts)

    /**
     * 문장 [text]가 기록 카드에 이미 찍힌 수(단위까지)를 되풀이하면 그 수. 근거 글 [sources](고른 말풍선과 앞뒤 창, 기록 카드에 없는 제 칩 값)에 그대로 있는 수는
     * 장면의 사실이라 되풀이로 보지 않는다. 양쪽 모두 따옴표 인용은 빼고 센다. 없으면 null이다.
     */
    fun restatedNumberIn(text: String, sources: List<String> = emptyList()): String? {
        val shown = shownCache ?: texts().flatMap(::amountsIn).toSet().also { built -> shownCache = built }
        if (shown.isEmpty()) return null
        val allowed = sources.flatMap(::amountsIn).toSet()
        return amountsIn(text).firstOrNull { amount -> amount in shown && amount !in allowed }
    }

    @Volatile
    private var shownCache: Set<String>? = null

    companion object {
        val EMPTY = StatCardHints(emptyList())

        /** 되풀이로 보는 가장 작은 수. 0과 1은 '한 번', '1분 만에'처럼 장면에 흔하다. */
        private const val MIN_RESTATED = 2.0
        private const val NUMBERS_KIND = "NUMBERS"
        private const val STREAK_KEY = "longest_streak_days"
        private const val SPACE = " "
        private const val JOIN = " · "

        /** 기록 카드 사실로 견주는 단위. 기록 카드 글에 새 단위가 생기면 여기나 [IGNORED_UNITS]에 넣는다(테스트가 본다). */
        val COUNTED_UNITS = listOf("연타", "번", "개", "일", "%", "배", "자")

        /** 사실의 되풀이로 보지 않는 단위: 순위(위), 사람 수(명), 달(월), 시각(시). */
        val IGNORED_UNITS = listOf("위", "명", "월", "시")

        /** 사실로 보는 수와 단위([COUNTED_UNITS]). 날짜('8월 14일')의 일은 뺀다. */
        private val AMOUNT = Regex(
            "(?<![0-9.,])(?<!월 )(?<!월)([0-9][0-9,]*(?:\\.[0-9]+)?)\\s?(" + COUNTED_UNITS.joinToString("|") { unit -> Regex.escape(unit) } + ")(?!월)",
        )

        /** [text]에서 따옴표 인용을 뺀 수와 단위('27번', '3412개'). [MIN_RESTATED] 아래 수는 뺀다. */
        private fun amountsIn(text: String): List<String> =
            AMOUNT.findAll(TextProblems.QUOTE.replace(text, SPACE)).mapNotNull { match ->
                val number = match.groupValues[1].replace(",", "")
                (number + match.groupValues[2]).takeIf { (number.toDoubleOrNull() ?: 0.0) >= MIN_RESTATED }
            }.toList()

        /**
         * 숫자 카드 [numbers](없으면 null)와 기록 카드 [stats]로 만든다. 대화 종류 [groupChat](둘이면 false)은 연속 줄 문구(단톡·갠톡)에 쓰고,
         * 둘이 나눈 대화면 상대 말에서 나온 비교("대화의 58%가 내 말", "상대의 N배", "상대는 0번")를 빼고 공유 링크와 같은 공개 값만 싣는다.
         * 작가가 그 비교를 캐릭터 한 줄 같은 공유되는 글에 옮기지 않게 하려는 것이다.
         * 기록 카드는 덱 자리에 따라 일부만 실리지만, 실리지 않은 카드의 사실도 캐릭터 특징·요약 칸에 나오므로 모두 싣는다.
         */
        fun of(numbers: RecapNumbers?, stats: RecapStats, groupChat: Boolean? = null): StatCardHints {
            val chat = numbers?.groupChatOf(groupChat) ?: groupChat
            val pair = chat == false
            val head = numbers?.let { found ->
                StatCardHint(
                    NUMBERS_KIND, DossierMetric.MESSAGE_COUNT.key, found.bigValue(), if (pair) found.publicComparison() else found.comparison(),
                    found.streakLine(chat), setOf(DossierMetric.MESSAGE_COUNT.key, STREAK_KEY),
                )
            }
            val cards = stats.toList().map { stat ->
                StatCardHint(
                    stat.kind.name, stat.metricKey, stat.bigValue, stat.comparison?.let { line -> publicOf(line, pair) },
                    stat.secondaryLine?.let { line -> publicOf(line, pair) }, stat.coveredKeys(),
                )
            }
            return StatCardHints(listOfNotNull(head) + cards)
        }

        /** 둘이 나눈 대화([pair])면 [line]에서 상대 말에서 나온 조각을 뺀 것. 남는 게 없으면 null이다. 여럿이면 그대로다. */
        private fun publicOf(line: String, pair: Boolean): String? =
            if (!pair) line else line.split(JOIN).filterNot { part -> ChipNote.isPartnerNote(part) || RecapNumbers.isPairShare(part) }.joinToString(JOIN).ifEmpty { null }
    }
}
