package com.santacut.domain.roast.model

/**
 * 장문 보고서 검사 결과. 통과하면 [report]가 있고, 떨어지면 [reason](로그용, 글 원문 없음)이 있다.
 * [dropped]는 통과한 보고서에서 뺀 문장 수(민감한 문장, 입력에 없는 숫자, 다른 사람 말 옮김, 장면 사실과 어긋난 말)이고, [dropReasons]는 그 수를 사유별로 나눈 것이다.
 * 로그에만 남긴다(문장 원문은 남기지 않는다).
 */
class ReportCheck private constructor(val report: RoastReport?, val reason: String?, val dropped: Int = 0, val dropReasons: Map<String, Int> = emptyMap()) {
    companion object {
        fun passed(report: RoastReport, dropped: Int = 0, dropReasons: Map<String, Int> = emptyMap()): ReportCheck = ReportCheck(report, null, dropped, dropReasons)

        fun rejected(reason: String): ReportCheck = ReportCheck(null, reason)
    }
}
