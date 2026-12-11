package com.santacut.domain.roast.model

/**
 * 장문 보고서 한 몫에서 일정 장면 줄(schedule_scenes, 이슈 #232)이 어떻게 됐는지. 로그에 사유 코드([code])만 남기고 문장·원문은 남기지 않는다.
 * 운영 보고서에서 11월 23일 일정 장면이 빠졌을 때 작가가 고르지 않았는지, 고른 장면을 검증이 뺐는지 가릴 수 없었다.
 *
 * @property code 로그에 적는 사유 코드
 */
enum class ScheduleSceneOutcome(val code: String) {
    /** 일정 장면 줄의 인용이 검증을 통과한 보고서에 남았다. */
    KEPT("kept"),

    /** 작가가 일정 장면 줄을 인용이나 line_ids로 가리켰지만 검증을 통과한 보고서에 그 인용이 없다(문장·문단·인용이 빠졌거나 몫이 떨어졌다). */
    DROPPED("dropped"),

    /** 작가가 일정 장면 줄을 가리키지 않았다. */
    NOT_PICKED("not_picked"),
    ;

    companion object {
        /** 일정 장면 줄 [scheduled]를 가리킨 줄 [referenced]와 검증을 통과한 보고서 인용 글 [keptQuotes], 줄의 인용 글 [quoteOf]로 판정한다. */
        fun of(scheduled: Collection<Int>, referenced: Set<Int>, keptQuotes: Set<String>, quoteOf: (Int) -> String?): ScheduleSceneOutcome = when {
            scheduled.any { lineId -> quoteOf(lineId)?.let(keptQuotes::contains) == true } -> KEPT
            scheduled.any(referenced::contains) -> DROPPED
            else -> NOT_PICKED
        }
    }
}
