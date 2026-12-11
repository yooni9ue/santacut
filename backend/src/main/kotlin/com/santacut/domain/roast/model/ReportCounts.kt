package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.PhraseTally

/**
 * 장문 보고서 작가에게 주는 분석 기간 전체로 센 숫자(작가 입력 count_facts). 작가가 받는 말풍선(transcript)과 앞뒤 창은 일부만 뽑은 것이라,
 * 거기서 입버릇 횟수나 물음표 비율을 세면 틀린다(이슈 #217: 'ㄱ?' 22번을 10번, 본인 244개를 192개로 썼다). 그래서 메시지 수, 화자별 수, 물음표 말풍선 수와 비율,
 * 한 번 이상 쓴 입버릇의 횟수를 모두 사실로 주고, [rule]로 이 값만 쓰게 한다. 보고서 검증([ReportGrounds.unbackedCountIn])도 이 값을 숫자 근거로 쓴다.
 * 이름은 담지 않고 화자 표시(본인, 상대, 상대1)만 담는다.
 *
 * @property facts `이름 값` 꼴 사실 목록
 * @property rule 작가에게 주는 셈 규칙과 금지 규칙
 */
data class ReportCounts(val facts: List<String>, val rule: String = RULE) {
    companion object {
        const val RULE = "횟수·비율·메시지 수는 facts와 stat_cards·extra_facts·count_facts에 있는 값만 그대로 쓴다. transcript와 contexts는 일부만 뽑은 말풍선이라 " +
            "거기서 세거나 '처음 쓴 날'을 짐작하지 않는다. 입버릇 횟수는 말풍선 안에 나온 자리를 모두 센 값이다(ㅇㅋㅇㅋ는 ㅇㅋ 2번이고 ㅇㅋㅇㅋ로도 따로 1번 센다). " +
            "물음표 비율은 물음표(? 또는 ？)가 든 본인 말풍선 수를 분석 기간 본인 말풍선 전부(사진·이모티콘 포함)로 나눈 값이고, " +
            "백분율은 소수 둘째 자리에서 반올림한 소수 첫째 자리 값을 count_facts 그대로 쓴다(정수로 다시 반올림하지 않는다). 사람 이름은 쓰지 않고 다른 사람은 '상대'로만 부른다."

        private const val PERCENT = 100.0
        private const val SELF = "본인"

        /** 조서 집계 [stats]로 만든다. 집계가 없으면 null이다. */
        fun of(stats: DossierStats?): ReportCounts? {
            stats ?: return null
            val scope = stats.scope
            val speakers = scope?.speakerCounts?.toList().orEmpty().map { count -> "${count.speaker} 말풍선 ${count.count}개" }
            val volume = listOfNotNull(
                scope?.let { range -> "분석 기간 전체 말풍선 ${range.analyzedMessageCount}개" },
                "$SELF 말풍선 ${stats.messageCount()}개(사진·이모티콘 포함)",
                "$SELF 글 말풍선 ${stats.textCount()}개(사진·이모티콘 제외)",
                stats.style.questionCount?.let { count -> "물음표 든 $SELF 말풍선 " + DossierFormat.countedShare(count, DossierFormat.percentTenth(stats.style.questionRatio * PERCENT)) },
            )
            val phrases = stats.words.phrasesCounted?.toList().orEmpty().map(::phraseFact)
            return ReportCounts(volume + speakers + phrases)
        }

        /** `'ㄱㄱ' 24번`. 묶어 센 표면형이 여럿이라 묶음 횟수가 다르면 묶음 횟수도 붙인다. */
        private fun phraseFact(tally: PhraseTally): String {
            val shown = "'${tally.shownPhrase()}' ${tally.shownCount()}번"
            return if (tally.count == tally.shownCount()) shown else "$shown('${tally.display}' 묶음 ${tally.count}번)"
        }
    }
}
