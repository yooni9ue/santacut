package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.PhraseTallies
import com.santacut.domain.dossier.model.PhraseTally

/**
 * 입버릇마다 처음 쓴 본인 말풍선 표시(이슈 #232): 입버릇 꼴([PhraseTally.shownPhrase]) → 말풍선 표시. 결과 화면 '입버릇 기록'이 첫 ㄱㄱ의 날짜 옆에 그 말을 보여 준다.
 * 말풍선 표시는 근거 카드와 같은 지움·가림·자르기 규칙([QuoteText])을 거친 [LineQuote.text]라 이름을 가리고 20자 안이다. 원문은 담지 않는다.
 * 저장하는 팩폭 결과(roasts.content_json, [RoastContent.phraseFirsts])에 싣고 JSON에서는 객체 하나로 읽고 쓴다.
 */
class PhraseFirstQuotes @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    @field:JsonValue private val values: Map<String, String>,
) {
    fun isEmpty(): Boolean = values.isEmpty()

    /** 입버릇 꼴 [phrase]를 처음 쓴 말풍선 표시. 없으면 null이다. */
    fun of(phrase: String): String? = values[phrase]

    companion object {
        val EMPTY = PhraseFirstQuotes(emptyMap())

        /** 결과 화면 '입버릇 기록'에 싣는 입버릇 수와 같은 상한. */
        private const val LIMIT = 10

        /**
         * 입버릇 횟수 [tallies]의 많이 친 순 앞 [LIMIT]개마다 처음 쓴 때([PhraseTally.firstAt])에 보낸 본인 줄 말풍선 표시 [quotes]를 찾는다.
         * 처음 쓴 때가 없거나 그때 보낸 줄의 표시가 없으면 뺀다.
         */
        fun of(tallies: PhraseTallies?, quotes: LineQuotes): PhraseFirstQuotes = PhraseFirstQuotes(
            tallies?.byShownCount()?.toList().orEmpty().take(LIMIT).mapNotNull { tally ->
                tally.firstAt?.let { at -> quotes.firstAt(tally.shownPhrase(), at) }?.let { quote -> tally.shownPhrase() to quote }
            }.toMap(),
        )
    }
}
