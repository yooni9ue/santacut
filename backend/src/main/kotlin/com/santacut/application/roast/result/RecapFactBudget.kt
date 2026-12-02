package com.santacut.application.roast.result

/**
 * 조회 때 덱 전체에 거는 사실 되풀이 상한(17차). 한 사실(단위가 붙은 숫자 '16개'·'20.2자'·'8연타'·'18%', 입버릇 횟수 '44번')은 덱에서 많아야 [MAX_CARDS]장에만 나온다.
 * 입버릇 낱말 자체의 되풀이는 [RecapRepeatBudget]이 대표 말로 센다.
 * 16차 심사에서 '피크 달 11월 · 16개', '평균 20.2자', '최고 8연타', '고마워'가 보조 사실·특징·요약 칸·대표 칩에 되풀이되어 세 장 넘게 찍혔다.
 * 사실 key로 세는 [com.santacut.domain.roast.model.RecapDetails]·[com.santacut.domain.roast.model.RecapSummary]가 놓친 것(다른 key로 같은 값을 찍은 자리)을 보이는 글로 다시 센다.
 *
 * 큰 값·말풍선·작가 문장은 바꾸지 않고, 덜어 내도 카드가 서는 자리만 이 순서로 뺀다: 보조 사실 줄(덱 뒤 카드부터) → 결론 요약 칸(첫 칸 말풍선 수는 남김) → 캐릭터 특징
 * → 캐릭터 대표 칩 → 결론 대표 칩. 특징은 세 줄뿐이라 여섯 칸인 요약 칸보다 뒤에 덜어 낸다.
 * 덜어 낼 자리가 없으면 그대로 둔다.
 */
object RecapFactBudget {
    /** 한 사실이 나와도 되는 카드 수. */
    const val MAX_CARDS = 2

    /** 단위가 붙은 숫자. 시각·달(10시, 11월)은 카드 종류마다 다른 사실(피크 시각, 피크 달)을 이름 붙여 찍는 일이 많아 세지 않는다. */
    private val AMOUNT = Regex("[0-9][0-9,.]*(개|번|자|연타|%|일|배)(?![가-힣])")

    /** [cards]에서 세 장 넘게 나온 사실을 덜어 낸 덱. 카드 순서와 종류는 그대로다. */
    fun applyTo(cards: List<RecapCard>): List<RecapCard> =
        tokensOf(cards).fold(cards) { deck, token -> trimmed(deck, token) }

    private fun trimmed(cards: List<RecapCard>, token: String): List<RecapCard> {
        var deck = cards
        while (cardsWith(deck, token) > MAX_CARDS) {
            deck = withoutOne(deck, token) ?: return deck
        }
        return deck
    }

    private fun tokensOf(cards: List<RecapCard>): List<String> =
        cards.flatMap(RecapCardTexts::of).flatMap { text -> AMOUNT.findAll(text).map(MatchResult::value) }.distinct()

    private fun cardsWith(cards: List<RecapCard>, token: String): Int = cards.count { card -> RecapCardTexts.of(card).any { text -> mentions(text, token) } }

    /** [token]을 품은 덜어 낼 수 있는 자리 하나를 뺀 덱. 그런 자리가 없으면 null이다. */
    private fun withoutOne(cards: List<RecapCard>, token: String): List<RecapCard>? {
        val steps: List<(RecapCard) -> RecapCard?> = listOf(
            { card -> (card as? RecapStatCard)?.takeIf { it.details.any { line -> mentions(line, token) } }?.let { it.copy(details = it.details.filterNot { line -> mentions(line, token) }) } },
            { card -> (card as? RecapNumbersCard)?.takeIf { it.details.any { line -> mentions(line, token) } }?.let { it.copy(details = it.details.filterNot { line -> mentions(line, token) }) } },
            { card -> (card as? RecapConclusionCard)?.let(::withoutHighlight)?.invoke(token) },
            { card -> (card as? RecapPersonaCard)?.takeIf { it.traits.any { line -> mentions(line, token) } }?.let { it.copy(traits = it.traits.filterNot { line -> mentions(line, token) }) } },
            { card -> (card as? RecapPersonaCard)?.takeIf { it.heroChipText?.let { text -> mentions(text, token) } == true }?.copy(heroChipText = null) },
            { card -> (card as? RecapConclusionCard)?.takeIf { it.heroChipText?.let { text -> mentions(text, token) } == true }?.copy(heroChipText = null) },
        )
        for (step in steps) {
            val at = cards.indices.reversed().firstOrNull { index -> step(cards[index]) != null } ?: continue
            return cards.mapIndexed { index, card -> if (index == at) step(card) ?: card else card }
        }
        return null
    }

    /** [text]가 숫자 [token]을 품는지. 앞이 숫자인 자리('141번' 속 '1번')는 다른 숫자라 세지 않는다. */
    private fun mentions(text: String, token: String): Boolean = Regex("(?<![0-9.,])" + Regex.escape(token)).containsMatchIn(text)

    /** 요약 칸 첫 칸(말풍선 수)은 결론 카드의 기준 칸이라 남긴다. */
    private fun withoutHighlight(card: RecapConclusionCard): (String) -> RecapConclusionCard? = { token ->
        val head = card.highlights.values.take(1)
        val kept = head + card.highlights.values.drop(1).filterNot { highlight -> mentions(highlight.label + " " + highlight.value, token) }
        if (kept.size == card.highlights.values.size) null else card.copy(highlights = RecapHighlightResults(kept))
    }
}
