package com.santacut.application.roast.result

import com.santacut.domain.roast.model.DeckWordProblems

/**
 * 덱 전체 되풀이 상한(16차). 대표 입버릇·대표 버릇([heroWords], 예: '빨리', 'ㄱ?', 'ㅋ 밀도')은 덱에서 많아야 [MAX_CARDS]장의 보이는 글에만 나온다.
 * 16차 판정: '빨리'가 입버릇·깎인 말 칩·깎인 말 한 줄·칭호·대표 말·판정·마지막 한 줄·한마디 여덟 군데에 나와 한 가지 농담만 도는 덱이 됐다.
 *
 * 서버 기록 카드(큰 값)와 근거 카드(본인 말풍선·칩)는 바꿀 수 없는 글이라 남기고, 뒤쪽 카드의 글을 바꿀 수 있는 순서대로 대체 글 [replacements]로 바꾼다:
 * 산타의 한마디 → 마지막 한 줄 → 판정 한 줄 → 캐릭터 한 줄 → 캐릭터 대표 말·칩 → 결론 대표 칩 → 칭호(캐릭터·결론 함께) → 결론 대표 말풍선.
 * 대체 글도 그 말을 품으면 바꾸지 않는다. 덱이 상한 안에 들면 멈춘다.
 * 지표 이름('ㅋ 밀도')을 그대로 말한 작가 글(한마디, 마지막 한 줄, 판정 한 줄, 캐릭터 한 줄, 칭호)은 덱 장수와 상관없이 같은 대체 글로 바꾼다.
 * 근거 카드 칩이 기록 카드나 숫자 카드에 이미 찍힌 숫자(같은 입버릇·같은 횟수)를 되풀이하면 칩 자리에 칩 비교 문구를 올린다(16차: 입버릇 카드와 깎인 말 칩에 같은 '빨리' 41번).
 *
 * @property heroWords 덱에서 되풀이를 세는 대표 말. 비었으면 칩 되풀이만 고친다.
 * @property replacements 되풀이를 줄일 때 쓰는 대체 글
 */
class RecapRepeatBudget(private val heroWords: List<String>, private val replacements: RecapReplacements) {
    /** [cards]에 상한을 적용한 덱. 카드 순서와 종류는 그대로다. */
    fun applyTo(cards: List<RecapCard>): List<RecapCard> {
        val chipped = withoutRepeatedChips(cards)
        val budgeted = heroWords.fold(chipped) { deck, word -> steps.fold(deck) { current, step -> if (cardsWith(current, word) <= MAX_CARDS) current else step(current, word) } }
        return DeckWordProblems.METRIC_NAMES.fold(budgeted) { deck, name -> textSteps.fold(deck) { current, step -> step(current, name) } }
    }

    private fun cardsWith(cards: List<RecapCard>, word: String): Int = cards.count { card -> RecapCardTexts.of(card).any { text -> mentions(text, word) } }

    private fun withoutRepeatedChips(cards: List<RecapCard>): List<RecapCard> {
        val shown = cards.filter { card -> card is RecapStatCard || card is RecapNumbersCard }.flatMap(RecapCardTexts::of).map(::compact)
        return cards.map { card ->
            if (card !is RecapEvidenceCard || card.chipText.isBlank() || shown.none { text -> compact(card.chipText) in text }) card
            else card.chipNote?.let { note -> card.copy(chipText = note, chipNote = null) } ?: card
        }
    }

    private fun mentions(text: String?, word: String): Boolean = text != null && mentionsWord(text, word)

    /** 바꿀 수 있는 글 한 자리를 [word] 없는 대체 글로 바꾸는 단계. */
    private fun interface Step {
        operator fun invoke(cards: List<RecapCard>, word: String): List<RecapCard>
    }

    private val memoStep = Step { cards, word ->
        cards.map { card ->
            if (card is RecapConclusionCard && mentions(card.santaMemo, word)) card.copy(santaMemo = replacements.memo?.takeUnless { mentions(it, word) } ?: card.santaMemo) else card
        }
    }

    private val finalStep = Step { cards, word ->
        cards.map { card ->
            if (card is RecapConclusionCard && mentions(card.finalLine, word)) card.copy(finalLine = replacements.finalLine?.takeUnless { mentions(it, word) } ?: card.finalLine) else card
        }
    }

    private val verdictStep = Step { cards, word ->
        cards.map { card ->
            if (card is RecapVerdictCard && mentions(card.verdictLine, word)) card.copy(verdictLine = replacements.verdictLine?.takeUnless { mentions(it, word) } ?: card.verdictLine)
            else card
        }
    }

    private val personaLineStep = Step { cards, word ->
        cards.map { card ->
            if (card is RecapPersonaCard && mentions(card.personaLine, word)) {
                card.copy(personaLine = RecapPersonaCard.fallbackLineOf(card.traits.filterNot { trait -> mentions(trait, word) }, card.archetypeName))
            } else {
                card
            }
        }
    }

    private val personaHeroStep = Step { cards, word ->
        cards.map { card ->
            if (card is RecapPersonaCard && (mentions(card.heroQuote, word) || mentions(card.heroChipText, word))) card.copy(heroQuote = null, heroChipText = null) else card
        }
    }

    private val conclusionChipStep = Step { cards, word ->
        cards.map { card -> if (card is RecapConclusionCard && mentions(card.heroChipText, word)) card.copy(heroChipText = null) else card }
    }

    private val titleStep = Step { cards, word ->
        val title = replacements.title?.takeUnless { mentions(it, word) }
        if (title == null) {
            cards
        } else {
            cards.map { card ->
                when {
                    card is RecapPersonaCard && mentions(card.title, word) -> card.copy(title = title)
                    card is RecapConclusionCard && mentions(card.title, word) -> card.copy(title = title)
                    else -> card
                }
            }
        }
    }

    private val conclusionQuoteStep = Step { cards, word ->
        cards.map { card -> if (card is RecapConclusionCard && mentions(card.heroQuote, word)) card.copy(heroQuote = null) else card }
    }

    private val steps = listOf(memoStep, finalStep, verdictStep, personaLineStep, personaHeroStep, conclusionChipStep, titleStep, conclusionQuoteStep)

    /**
     * 지표 이름([DeckWordProblems.METRIC_NAMES], 'ㅋ 밀도')을 그대로 말한 작가 글을 늘 바꾸는 단계(16차: '산타 기록엔 ㅋ 밀도.', 칭호 '낮은ㅋ밀도왕').
     * 저장한 옛 결과에도 조회 때 적용한다. 칩·특징·요약 칸 같은 서버 글은 지표 이름을 이름표로 쓰므로 건드리지 않는다.
     */
    private val textSteps = listOf(memoStep, finalStep, verdictStep, personaLineStep, titleStep)

    companion object {
        /** 대표 말이 나와도 되는 카드 수. */
        const val MAX_CARDS = 2

        private val HANGUL = Regex("[가-힣]")
        private val SPACES = Regex("\\s")

        /**
         * [text]가 대표 말 [word]를 말하는지. 띄어쓰기를 빼고 견준다. 한글 한 글자짜리 말('왜', '와')은 따옴표로 들었거나 앞뒤가 한글이 아닐 때만 그 말로 본다
         * ('왜냐면'의 '왜'는 세지 않는다).
         */
        fun mentionsWord(text: String, word: String): Boolean {
            val target = compact(word)
            if (target.isEmpty()) return false
            if (HANGUL.findAll(target).count() > 1 || !HANGUL.containsMatchIn(target)) return target in compact(text)
            return Regex("(?<![가-힣])" + Regex.escape(target) + "(?![가-힣])").containsMatchIn(text)
        }

        private fun compact(text: String): String = SPACES.replace(text, "")
    }
}
