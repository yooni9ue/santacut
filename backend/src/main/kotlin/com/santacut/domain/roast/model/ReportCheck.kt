package com.santacut.domain.roast.model

/** 장문 보고서 검사 결과. 통과하면 [report]가 있고, 떨어지면 [reason](로그용, 글 원문 없음)이 있다. */
class ReportCheck private constructor(val report: RoastReport?, val reason: String?) {
    companion object {
        fun passed(report: RoastReport): ReportCheck = ReportCheck(report, null)

        fun rejected(reason: String): ReportCheck = ReportCheck(null, reason)
    }
}
