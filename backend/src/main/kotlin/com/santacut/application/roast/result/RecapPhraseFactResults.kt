package com.santacut.application.roast.result

import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.roast.model.PhraseFirstQuotes

/** 본인 입버릇 기록 목록(이슈 #226). 실제로 친 꼴의 횟수가 많은 순(같으면 조서 순서)이고 [LIMIT]개까지다. */
data class RecapPhraseFactResults(val values: List<RecapPhraseFactResult>) {
    companion object {
        /** 결과 화면 '입버릇 기록'에 싣는 말 수. */
        const val LIMIT = 10

        val EMPTY = RecapPhraseFactResults(emptyList())

        /**
         * 조서 집계 [stats]의 분석 기간 입버릇 횟수([com.santacut.domain.dossier.model.WordStats.phrasesCounted])로 만든다. 처음 쓴 말풍선 표시는 저장한 [firsts]에서 찾는다(이슈 #232).
         * 집계나 그 값이 없으면 빈 목록이다.
         */
        fun from(stats: DossierStats?, firsts: PhraseFirstQuotes? = null): RecapPhraseFactResults {
            val counted = stats?.words?.phrasesCounted ?: return EMPTY
            return RecapPhraseFactResults(
                counted.byShownCount().toList().take(LIMIT).map { tally ->
                    RecapPhraseFactResult(tally.shownPhrase(), tally.shownCount(), tally.firstAt, firsts?.of(tally.shownPhrase()))
                },
            )
        }
    }
}
