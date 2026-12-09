package com.santacut.domain.roast.model

/**
 * 장문 보고서를 묶음으로 나누는 방식(`RECAP_REPORT_GROUPING`). [SECTION]은 절마다 따로 여섯 번, [TRIO]는 예전처럼 세 묶음으로 부른다.
 * 어느 쪽이든 판결 절을 쓰는 묶음이 하나뿐이고, 묶음의 절을 모으면 여섯 절이 한 번씩 나온다.
 */
enum class ReportGrouping(val groups: List<ReportSectionGroup>) {
    SECTION(
        listOf(
            ReportSectionGroup.RULING, ReportSectionGroup.NICE, ReportSectionGroup.NAUGHTY,
            ReportSectionGroup.SCENES, ReportSectionGroup.SCORES, ReportSectionGroup.ADVICE,
        ),
    ),
    TRIO(listOf(ReportSectionGroup.LEAD, ReportSectionGroup.DEEDS, ReportSectionGroup.EVIDENCE)),
}
