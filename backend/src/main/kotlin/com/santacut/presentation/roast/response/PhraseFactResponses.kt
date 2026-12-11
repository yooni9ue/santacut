package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.application.roast.result.RecapPhraseFactResults
import java.time.format.DateTimeFormatter

/** 본인 입버릇 기록 목록. 실제로 친 꼴의 횟수가 많은 순이다. JSON에서는 배열 하나로 나간다. */
class PhraseFactResponses(@field:JsonValue private val values: List<PhraseFactResponse>) {
    companion object {
        private val MONTH_DAY_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")

        fun from(facts: RecapPhraseFactResults): PhraseFactResponses =
            PhraseFactResponses(
                facts.values.map { fact -> PhraseFactResponse(fact.phrase, fact.count, fact.firstAt?.format(MONTH_DAY_TIME), fact.firstText) },
            )
    }
}
