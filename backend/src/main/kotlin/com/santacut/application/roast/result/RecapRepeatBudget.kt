package com.santacut.application.roast.result

import com.santacut.domain.roast.model.ChipNote
import com.santacut.domain.roast.model.DeckWordProblems
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.SensitiveText

/**
 * 조회 때 덱 전체에 거는 16차 글 규칙. 저장한 옛 결과에도 같은 모양이 되게 조회할 때 적용한다.
 *
 * - 되풀이 상한: 대표 입버릇·대표 버릇([heroWords], 예: '빨리', 'ㄱ?', 'ㅋ 밀도')은 덱에서 많아야 [MAX_CARDS]장의 보이는 글에만 나온다.
 *   16차 판정: '빨리'가 입버릇·깎인 말 칩·깎인 말 한 줄·칭호·대표 말·판정·마지막 한 줄·한마디 여덟 군데에 나와 한 가지 농담만 도는 덱이 됐다.
 *   서버 기록 카드(큰 값)와 근거 카드(본인 말풍선·칩)는 바꿀 수 없는 글이라 남기고, 뒤쪽 카드의 글을 이 순서대로 대체 글 [replacements]로 바꾼다:
 *   산타의 한마디 → 마지막 한 줄 → 판정 한 줄 → 캐릭터 한 줄 → 캐릭터 대표 말풍선 → 캐릭터 대표 칩 → 결론 대표 칩 → 칭호(캐릭터·결론 함께) → 결론 대표 말풍선.
 *   대체 글도 그 말을 품으면 바꾸지 않는다. 덱이 상한 안에 들면 멈춘다.
 * - 지표 이름: 지표 이름('ㅋ 밀도', [DeckWordProblems.metricNameIn])을 그대로 말한 작가 맺음 글(한마디, 마지막 한 줄, 판정 한 줄, 캐릭터 한 줄, 칭호)은 늘 대체 글로 바꾼다.
 * - 민감한 글: 건강·돈 사정을 말한 글([SensitiveText.revealsInSentence])은 근거 카드 한 줄·라벨까지 대체 글로 바꾸고 말풍선은 뺀다(16차 리뷰 M2).
 * - 칩 되풀이: 근거 카드 칩이 기록 카드나 숫자 카드에 이미 찍힌 숫자(같은 입버릇·같은 횟수)를 되풀이하면 칩 이름에 칩 비교 문구를 붙여 칩 자리에 올린다
 *   ('빨리' 방 평균의 7배). 둘이 나눈 대화의 상대 말에서 나온 비교('상대의 2배', '대화의 58%가 내 말')는 올리지 않는다(16차 리뷰 H1).
 *
 * @property heroWords 덱에서 되풀이를 세는 대표 말. 비었으면 다른 규칙만 건다.
 * @property replacements 바꿀 때 쓰는 대체 글
 * @property pair 둘이 나눈 대화인지. 보통보다 적다는 칩 비교 문구를 뺄 때 쓴다.
 * @property sceneWords 근거 카드 말풍선의 장면 낱말(17차: '한우' 장면이 깎인 말·판정 한 줄·산타의 한마디 세 장에 되풀이됐다). 말풍선 밖 글에서 두 장까지만 두고,
 * 넘으면 맺음 글(한마디 → 마지막 한 줄 → 판정 한 줄 → 캐릭터 한 줄 → 칭호)만 대체 글로 바꾼다.
 */
class RecapRepeatBudget(
    private val heroWords: List<String>,
    private val replacements: RecapReplacements,
    private val pair: Boolean = false,
    private val sceneWords: List<String> = emptyList(),
) {
    /** [cards]에 규칙을 적용한 덱. 카드 순서와 종류는 그대로다. */
    fun applyTo(cards: List<RecapCard>): List<RecapCard> {
        val safe = withoutSensitive(withoutRepeatedChips(withoutLowNotes(cards)))
        val quotes = cards.filterIsInstance<RecapEvidenceCard>().mapNotNull(RecapEvidenceCard::quote).toSet()
        val heroBudgeted = heroWords.map(::wordMatcher).fold(safe) { deck, matcher -> withinBudget(deck, matcher, steps) }
        val budgeted = sceneWords.map { word -> sceneMatcher(word, quotes) }.fold(heroBudgeted) { deck, matcher -> withinBudget(deck, matcher, textSteps) }
        return textSteps.fold(budgeted) { current, step -> step(current, METRIC_MATCHER) }
    }

    /**
     * 보통보다 적다는 칩 비교 문구('보통 사람의 2분의 1', '하위 5%급')를 뺀 덱. 깎인 말 카드는 많이 한 버릇을 짚는 자리라 적다는 문구가 뜻이 맞지 않고,
     * 둘이 나눈 대화([pair])에서는 읽는 사람이 상대와 견줘 읽어 거꾸로 읽힌다(17차: 상대보다 열 배 웃는 사람의 ㅋ 칩에 '보통 사람의 2분의 1').
     */
    private fun withoutLowNotes(cards: List<RecapCard>): List<RecapCard> = cards.map { card ->
        val lowNote = card is RecapEvidenceCard && ChipNote.isLowSide(card.chipNote) && (pair || card.kind == RecapCardKind.CUT)
        if (lowNote && card is RecapEvidenceCard) card.copy(chipNote = null) else card
    }

    private fun withinBudget(cards: List<RecapCard>, matcher: Matcher, order: List<Step>): List<RecapCard> =
        order.fold(cards) { current, step -> if (cardsWith(current, matcher) <= MAX_CARDS) current else step(current, matcher) }

    private fun cardsWith(cards: List<RecapCard>, matcher: Matcher): Int = cards.count { card -> RecapCardTexts.of(card).any(matcher::matches) }

    private fun withoutRepeatedChips(cards: List<RecapCard>): List<RecapCard> {
        val shown = cards.filter { card -> card is RecapStatCard || card is RecapNumbersCard }.flatMap(RecapCardTexts::of).map(::compact)
        return cards.map { card ->
            if (card !is RecapEvidenceCard || card.chipText.isBlank() || shown.none { text -> compact(card.chipText) in text }) card
            else swappedChip(card)
        }
    }

    /** 칩 비교 문구를 칩 이름과 함께 칩 자리에 올린 카드. 비교 문구가 없거나 상대 말에서 나온 비교면 그대로다. */
    private fun swappedChip(card: RecapEvidenceCard): RecapEvidenceCard {
        val note = card.chipNote?.takeUnless(::isPartnerDerived) ?: return card
        val subject = card.chipText.substringBeforeLast(SPACE, "").ifBlank { null }
        return card.copy(chipText = listOfNotNull(subject, note).joinToString(SPACE), chipNote = null)
    }

    private fun withoutSensitive(cards: List<RecapCard>): List<RecapCard> {
        val evidenceSafe = cards.map { card ->
            if (card !is RecapEvidenceCard) {
                card
            } else {
                card.copy(
                    quote = card.quote?.takeUnless(SensitiveText::reveals),
                    label = card.label.takeUnless(SensitiveText::revealsInSentence) ?: replacements.evidenceLabelOf(card.kind) ?: card.label,
                    line = card.line.takeUnless(SensitiveText::revealsInSentence) ?: replacements.evidenceLineOf(card.kind) ?: card.line,
                )
            }
        }
        return (textSteps + listOf(personaQuoteStep, conclusionQuoteStep)).fold(evidenceSafe) { current, step -> step(current, SENSITIVE_MATCHER) }
    }

    /** 바꿀 수 있는 글 한 자리를 [Matcher]에 걸리지 않는 대체 글로 바꾸는 단계. */
    private fun interface Step {
        operator fun invoke(cards: List<RecapCard>, matcher: Matcher): List<RecapCard>
    }

    /** 글 하나가 규칙에 걸리는지. */
    private fun interface Matcher {
        fun matches(text: String?): Boolean
    }

    private fun clean(candidate: String?, matcher: Matcher): String? = candidate?.takeUnless(matcher::matches)

    private val memoStep = Step { cards, matcher ->
        cards.map { card ->
            if (card is RecapConclusionCard && matcher.matches(card.santaMemo)) card.copy(santaMemo = clean(replacements.memo, matcher) ?: card.santaMemo) else card
        }
    }

    private val finalStep = Step { cards, matcher ->
        cards.map { card ->
            if (card is RecapConclusionCard && matcher.matches(card.finalLine)) card.copy(finalLine = clean(replacements.finalLine, matcher) ?: card.finalLine) else card
        }
    }

    private val verdictStep = Step { cards, matcher ->
        cards.map { card ->
            if (card is RecapVerdictCard && matcher.matches(card.verdictLine)) card.copy(verdictLine = clean(replacements.verdictLine, matcher) ?: card.verdictLine) else card
        }
    }

    private val personaLineStep = Step { cards, matcher ->
        cards.map { card ->
            if (card is RecapPersonaCard && matcher.matches(card.personaLine)) {
                card.copy(personaLine = RecapPersonaCard.fallbackLineOf(card.traits.filterNot(matcher::matches), card.archetypeName))
            } else {
                card
            }
        }
    }

    private val personaQuoteStep = Step { cards, matcher ->
        cards.map { card -> if (card is RecapPersonaCard && matcher.matches(card.heroQuote)) card.copy(heroQuote = null) else card }
    }

    private val personaChipStep = Step { cards, matcher ->
        cards.map { card -> if (card is RecapPersonaCard && matcher.matches(card.heroChipText)) card.copy(heroChipText = null) else card }
    }

    private val conclusionChipStep = Step { cards, matcher ->
        cards.map { card -> if (card is RecapConclusionCard && matcher.matches(card.heroChipText)) card.copy(heroChipText = null) else card }
    }

    private val titleStep = Step { cards, matcher ->
        val title = clean(replacements.title, matcher)
        if (title == null) {
            cards
        } else {
            cards.map { card ->
                when {
                    card is RecapPersonaCard && matcher.matches(card.title) -> card.copy(title = title)
                    card is RecapConclusionCard && matcher.matches(card.title) -> card.copy(title = title)
                    else -> card
                }
            }
        }
    }

    private val conclusionQuoteStep = Step { cards, matcher ->
        cards.map { card -> if (card is RecapConclusionCard && matcher.matches(card.heroQuote)) card.copy(heroQuote = null) else card }
    }

    private val steps = listOf(
        memoStep, finalStep, verdictStep, personaLineStep, personaQuoteStep, personaChipStep, conclusionChipStep, titleStep, conclusionQuoteStep,
    )

    /** 지표 이름·민감한 글처럼 덱 장수와 상관없이 늘 바꾸는 작가 맺음 글 단계. */
    private val textSteps = listOf(memoStep, finalStep, verdictStep, personaLineStep, titleStep)

    companion object {
        /** 대표 말이 나와도 되는 카드 수. */
        const val MAX_CARDS = 2

        /** 이 글자 수(한글 음절) 이하인 대표 말은 따옴표로 들었거나 앞뒤가 한글이 아닐 때만 그 말로 센다. */
        private const val SHORT_WORD = 3
        private const val SPACE = " "
        private val HANGUL = Regex("[가-힣]")
        private val SPACES = Regex("\\s")
        private val METRIC_MATCHER = Matcher { text -> text != null && DeckWordProblems.metricNameIn(text) != null }
        private val SENSITIVE_MATCHER = Matcher { text -> text != null && SensitiveText.revealsInSentence(text) }

        /**
         * [text]가 대표 말 [word]를 말하는지(16차 리뷰 M7). 한글 [SHORT_WORD]음절 이하인 말('왜', '빨리', '괜찮')은 따옴표로 들었거나 앞뒤가 한글이 아닐 때만 센다
         * ('왜냐면', '빨리빨리'의 일부, '괜찮아'는 세지 않는다). 그보다 길거나 한글이 아닌 말('ㄱ?', 'ㅋ 밀도')은 띄어쓰기를 빼고 품었는지 본다.
         */
        fun mentionsWord(text: String, word: String): Boolean {
            val target = compact(word)
            if (target.isEmpty()) return false
            val syllables = HANGUL.findAll(target).count()
            if (syllables == 0 || syllables > SHORT_WORD) return target in compact(text)
            val escaped = Regex.escape(target)
            return Regex("'$escaped'|(?<![가-힣])$escaped(?![가-힣])").containsMatchIn(text)
        }

        private fun wordMatcher(word: String): Matcher = Matcher { text -> text != null && mentionsWord(text, word) }

        /**
         * 장면 낱말('한우')이 어절 첫머리에 나오는지. 조사가 붙은 꼴('한우를')도 센다. 말풍선 [quotes] 자체(근거·캐릭터·결론의 대표 말풍선)는 세지 않고
         * 그 장면을 다시 말한 글만 센다. 대표 말풍선이 세 장에 찍히는 것은 덱 모양이라 장면 되풀이가 아니다.
         */
        private fun sceneMatcher(word: String, quotes: Set<String>): Matcher {
            val pattern = Regex("(?<![가-힣])" + Regex.escape(word))
            return Matcher { text -> text != null && text !in quotes && pattern.containsMatchIn(text) }
        }

        private fun isPartnerDerived(text: String): Boolean = ChipNote.isPartnerNote(text) || RecapNumbers.isPairShare(text)

        private fun compact(text: String): String = SPACES.replace(text, "")
    }
}
