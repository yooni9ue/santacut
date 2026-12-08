package com.santacut.domain.roast.model

/**
 * 장문 보고서 검사 결과. 통과하면 [report]가 있고, 떨어지면 [reason](로그용, 글 원문 없음)이 있다.
 * [dropped]는 통과한 보고서에서 뺀 문장 수(민감한 문장, 입력에 없는 숫자, 다른 사람 말 옮김)다. 로그에만 남긴다.
 */
class ReportCheck private constructor(val report: RoastReport?, val reason: String?, val dropped: Int = 0) {
    companion object {
        fun passed(report: RoastReport, dropped: Int = 0): ReportCheck = ReportCheck(report, null, dropped)

        fun rejected(reason: String): ReportCheck = ReportCheck(null, reason)
    }
}
