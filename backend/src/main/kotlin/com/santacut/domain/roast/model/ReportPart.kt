package com.santacut.domain.roast.model

/**
 * 끝난 장문 보고서 한 몫. 묶음으로 나눠 쓰면 [group]이 그 묶음이고, 한 번에 다 쓰면(나눠 쓰기를 끈 예전 흐름) null이다.
 * [report]는 검증(과 윤문)을 통과한 그 몫의 보고서이고, 떨어졌거나 실패했으면 null이다.
 */
class ReportPart(val group: ReportSectionGroup?, val report: RoastReport?) {
    /** 판결 묶음이 실패해 보고서 전체를 보고서 없이 끝내야 하는지. 한 번에 다 쓴 보고서가 실패한 때도 같다. */
    fun dropsReport(): Boolean = report == null && (group == null || group == ReportSectionGroup.LEAD)
}
