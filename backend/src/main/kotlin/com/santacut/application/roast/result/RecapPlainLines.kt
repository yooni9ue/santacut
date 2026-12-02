package com.santacut.application.roast.result

import com.santacut.domain.dossier.model.Slots

/**
 * 조회 때 덱에 남은 서버 고정 문장([RecapReplacements.isGeneric])을 이 덱의 값(입버릇, 피크 시각)을 품은 문장으로 바꾼다(17차).
 * 16차 심사에서 '썰매 짐칸 예약 마쳤음.', '명장면은 산타가 수첩에 따로 적어 뒀음.', '바지 걸린 손님이야~', '썰매 좌석 확정임.', 칭호 '썰매 승객',
 * '굳이 하나 꼽자면 이 버릇임.' 같은 문장이 여러 덱에 똑같이 찍혔다. 바꾸는 자리는 판정 한 줄, 마지막 한 줄, 산타의 한마디, 칭호(캐릭터·결론 함께), 근거 카드 한 줄이다.
 *
 * 덱 값은 덱이 이미 보여 준 기록에서 읽는다: 입버릇 기록 카드의 순위 줄(없으면 큰 값)의 입버릇과 횟수, 시간대 카드의 피크 시각. 덱에서 이미 [MAX_CARDS]장에 나온 입버릇은 쓰지 않는다
 * (한 사실 두 장 규칙). 틀은 덱 시드 [seed]로 자리마다 다르게 골라 덱마다 다른 문장이 된다. 덱 값이 하나도 없거나 상한에 드는 문장이 없으면 그대로 둔다.
 * 산타의 한마디와 판정·근거 한 줄은 숫자를 쓰지 않는 자리라 숫자 없는 틀만 쓴다.
 *
 * @property replacements 고정 문장인지 가리는 서버 대체 글 묶음
 * @property seed 덱 시드
 */
class RecapPlainLines(private val replacements: RecapReplacements, private val seed: Int) {
    /** [cards]의 고정 문장을 바꾼 덱. 자리마다 덱을 다시 세어 한 입버릇이 두 장을 넘지 않게 한다. 카드 순서와 종류는 그대로다. */
    fun applyTo(cards: List<RecapCard>): List<RecapCard> =
        listOf(::withTitle, ::withVerdict, ::withFinal, ::withMemo, ::withEvidence).fold(cards) { deck, step -> step(deck) }

    /** 칭호는 캐릭터·결론 두 장에 함께 찍혀 덱에 아직 안 나온 입버릇만 쓴다. */
    private fun withTitle(cards: List<RecapCard>): List<RecapCard> {
        val title = cards.firstNotNullOfOrNull { card -> (card as? RecapConclusionCard)?.title ?: (card as? RecapPersonaCard)?.title }
        val fresh = title?.takeIf(replacements::isGeneric)?.let { Anchors.of(cards, TITLE_CARDS).fill(TITLES, MAX_TITLE, seed) } ?: return cards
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

    private fun withMemo(cards: List<RecapCard>): List<RecapCard> = cards.map { card ->
        if (card is RecapConclusionCard) card.copy(santaMemo = swapped(card.santaMemo, cards, MEMOS, MAX_MEMO, MEMO_OFFSET)) else card
    }

    private fun withEvidence(cards: List<RecapCard>): List<RecapCard> = cards.map { card -> if (card is RecapEvidenceCard) card.copy(line = evidenceLine(card)) else card }

    private fun swapped(text: String, cards: List<RecapCard>, templates: List<String>, maxLength: Int, offset: Int): String =
        if (replacements.isGeneric(text)) Anchors.of(cards, 1).fill(templates, maxLength, seed + offset) ?: text else text

    /** 근거 카드 고정 한 줄을 그 카드 칩의 입버릇(따옴표 든 말)이나 칩 이름을 품은 한 줄로 바꾼다. */
    private fun evidenceLine(card: RecapEvidenceCard): String {
        if (!replacements.isGeneric(card.line)) return card.line
        val phrase = QUOTED.find(card.chipText)?.groupValues?.get(1)
        val label = card.chipText.substringBeforeLast(SPACE, "").takeIf { phrase == null && it.isNotBlank() && !DIGIT.containsMatchIn(it) }
        val templates = when {
            phrase != null -> EVIDENCE_PHRASE.getValue(card.kind)
            label != null -> EVIDENCE_LABEL.getValue(card.kind)
            else -> return card.line
        }
        val slots = Slots.of(PHRASE to phrase, LABEL to label)
        return pickFilled(templates, slots, MAX_EVIDENCE, seed + card.ordinal) ?: card.line
    }

    /** 덱 값. 입버릇 [phrases](표기, 횟수 표시)와 피크 시각 [hour](예: 밤 10시), 그 때 [period](예: 밤). */
    private class Anchors(private val phrases: List<Pair<String, String?>>, private val hour: String?, private val period: String?) {
        /** [templates]를 덱 값으로 채워 [maxLength]자 안인 후보 가운데 [seed]로 하나. 입버릇 틀을 먼저, 없으면 시간 틀이다. */
        fun fill(templates: List<String>, maxLength: Int, seed: Int): String? = (phrases.map { (phrase, count) ->
            Slots.of(PHRASE to phrase, COUNT to count, HOUR to hour, PERIOD to period)
        } + Slots.of(HOUR to hour, PERIOD to period)).firstNotNullOfOrNull { slots -> pickFilled(templates, slots, maxLength, seed) }

        companion object {
            /** [cards]에서 읽은 덱 값. 새로 [adding]장에 더 찍어도 덱에서 [MAX_CARDS]장을 넘지 않는 입버릇만 남긴다. */
            fun of(cards: List<RecapCard>, adding: Int): Anchors {
                val stats = cards.filterIsInstance<RecapStatCard>()
                val habit = stats.firstOrNull { card -> card.stat == HABIT_STAT }
                val ranked = (habit?.ranking.orEmpty().ifEmpty { listOfNotNull(habit?.bigValue) })
                    .mapNotNull { text -> RANKED.find(text)?.let { match -> match.groupValues[1] to match.groupValues[2].ifBlank { null } } }
                val open = ranked.filter { (phrase, _) -> cardsWith(cards, phrase) + adding <= MAX_CARDS }
                val hour = stats.firstOrNull { card -> card.metricKey == PEAK_HOUR_KEY }?.bigValue?.takeIf { value -> HOUR_VALUE.matches(value) }
                val period = hour?.substringBefore(SPACE)?.let { word -> PERIODS[word] ?: word }
                return Anchors(open, hour, period)
            }

            private fun cardsWith(cards: List<RecapCard>, phrase: String): Int =
                cards.count { card -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, phrase) } }
        }
    }

    companion object {
        /** 한 사실이 덱에 나와도 되는 카드 수. */
        private const val MAX_CARDS = 2
        private const val TITLE_CARDS = 2
        private const val VERDICT_OFFSET = 0
        private const val FINAL_OFFSET = 1
        private const val MEMO_OFFSET = 2
        private const val MAX_TITLE = 8
        private const val MAX_VERDICT = 24
        private const val MAX_FINAL = 22
        private const val MAX_MEMO = 40
        private const val MAX_EVIDENCE = 50
        private const val HABIT_STAT = "HABIT"
        private const val PEAK_HOUR_KEY = "peak_hour"
        private const val SPACE = " "
        private const val PHRASE = "phrase"
        private const val COUNT = "count"
        private const val HOUR = "hour"
        private const val PERIOD = "period"
        private const val LABEL = "label"
        private val QUOTED = Regex("'([^']+)'")
        private val RANKED = Regex("^'([^']+)'\\s*([0-9,]+번)?")
        private val HOUR_VALUE = Regex("^(새벽|오전|낮|오후|저녁|밤) [0-9]{1,2}시$")
        private val DIGIT = Regex("[0-9]")

        /** 시간대 이름을 '~마다'에 붙일 때 쓰는 말. */
        private val PERIODS = mapOf("오전" to "아침", "오후" to "낮")

        private val TITLES = listOf("'{phrase}' 장인", "'{phrase}' 단골", "{period} 출몰러")
        private val VERDICTS = listOf(
            "'{phrase}' 소리에 산타가 먼저 반응함.", "'{phrase}' 한마디에 썰매 문이 열림.", "'{phrase}' 들고 썰매에 올라탐.",
            "{period}마다 켜진 말풍선, 산타가 다 봄.",
        )
        private val FINALS = listOf(
            "'{phrase}' {count} 싣고 썰매 출발.", "내년에도 '{phrase}' 기대함.", "'{phrase}' 한마디로 한 해 정리.",
            "{hour} 단골, 썰매도 그때 출발.", "{period}마다 켜진 말풍선, 접수.",
        )
        private val MEMOS = listOf(
            "'{phrase}' 소리 들리면 산타가 먼저 고개 돌림.", "내년에도 '{phrase}' 나오면 산타가 바로 알아봄.", "'{phrase}' 한마디는 산타 수첩 맨 앞장에 붙여 둠.",
            "{period}마다 켜진 말풍선, 산타가 하나도 안 빼고 읽었음.",
        )
        private val EVIDENCE_PHRASE = mapOf(
            RecapCardKind.REASON to listOf("'{phrase}' 한마디 덕에 착한 칸이 채워졌음.", "'{phrase}' 소리마다 산타 장부에 동그라미가 붙음."),
            RecapCardKind.CUT to listOf("'{phrase}' 버릇은 산타가 못 본 척 못 함.", "'{phrase}' 나올 때마다 산타 장부에 밑줄이 그어짐."),
            RecapCardKind.KEEP to listOf("'{phrase}' 버릇 덕에 아슬아슬하게 살아남음.", "'{phrase}' 하나로 장부에서 버팀."),
        )
        private val EVIDENCE_LABEL = mapOf(
            RecapCardKind.REASON to listOf("{label} 쪽은 산타가 착한 칸에 적어 둠.", "{label} 덕에 산타 장부가 훈훈해짐."),
            RecapCardKind.CUT to listOf("{label} 쪽은 산타가 장부에 밑줄 그어 둠.", "{label} 버릇은 산타가 못 본 척 못 함."),
            RecapCardKind.KEEP to listOf("{label} 덕에 아슬아슬하게 살아남음.", "{label} 하나로 장부에서 버팀."),
        )

        /** [templates]를 [slots]로 채울 수 있고 [maxLength]자 안인 후보 가운데 [seed] 자리부터 돌려 첫 후보. 숫자 없는 자리에 숫자가 들면 쓰지 않는다. */
        private fun pickFilled(templates: List<String>, slots: Slots, maxLength: Int, seed: Int): String? {
            val filled = templates.mapNotNull(slots::fillOrNull).filter { text -> text.codePointCount(0, text.length) <= maxLength }
            if (filled.isEmpty()) return null
            val start = seed.mod(filled.size)
            return (filled.drop(start) + filled.take(start)).first()
        }
    }
}
