package com.santacut.application.roast.result

/** 카드 한 장에서 사람이 보는 글(서버 글과 작가 글, 본인 말풍선). 덱 되풀이 상한([RecapRepeatBudget])이 센다. 결론 카드의 착한 짓·나쁜 짓 칸과 요약 목록은 말풍선과 칩을 센다. 상단 순위 표시처럼 모든 카드에 같은 글은 뺀다. */
object RecapCardTexts {
    fun of(card: RecapCard): List<String> = when (card) {
        is RecapNumbersCard -> listOfNotNull(card.bigValue, card.comparison, card.streakLine, card.santaAside, card.peakLine) + card.details + card.ranking
        is RecapStatCard -> listOfNotNull(card.bigValue, card.caption, card.comparison, card.secondaryLine, card.santaAside) + card.details + card.ranking
        is RecapEvidenceCard -> listOfNotNull(card.quote, card.chipText, card.label, card.line)
        is RecapPersonaCard -> listOfNotNull(card.title, card.personaLine, card.heroQuote, card.heroChipText) + card.traits
        is RecapVerdictCard -> listOf(card.verdictLine)
        is RecapConclusionCard -> listOfNotNull(card.title, card.heroQuote, card.heroChipText, card.finalLine, card.santaMemo) +
            card.highlights.values.map { highlight -> highlight.label + " " + highlight.value } +
            listOfNotNull(card.bestNice?.quote, card.bestNice?.chipText, card.worstNaughty?.quote, card.worstNaughty?.chipText) +
            (card.topNice + card.topNaughty).flatMap { pick -> listOfNotNull(pick.quote, pick.chipText) }
        is RecapJudgmentCard -> listOf(card.typeTitle, card.typeLine.spicy)
        is RecapSideTopCard -> listOfNotNull(card.label, card.quote, card.chipText, card.line.spicy)
        is RecapScoreBreakdownCard -> listOf(card.formula)
        is RecapRoomTitlesCard -> listOf(card.headline)
        is RecapSceneCard -> card.lines.map(RecapSceneLine::text) + card.line.spicy
        is RecapActivityCard -> listOf(card.bigValue, card.bigLabel)
        is RecapRelationCard -> listOf(card.line.spicy)
        is RecapGiftSentenceCard -> listOf(card.giftName, card.sentenceLine.spicy)
        is RecapShareSummaryCard -> listOfNotNull(card.typeTitle, card.headlineTitle, card.niceLabel, card.naughtyLabel)
        is RecapGroupTableCard -> card.rows.map(RecapGroupRow::typeTitle)
    }
}
