package com.santacut.domain.roast.model

/**
 * 장문 보고서 한 몫의 일정 장면 로그 재료(이슈 #232): 작가 입력 [brief], 보고서 입력 [input], 묶음 [group](전체면 null), 판정 [outcome]. 로그에는 수와 사유 코드만 남긴다.
 */
class ScheduleLog(val brief: RoastBrief, val input: RecapReportInput, val group: ReportSectionGroup?, val outcome: ScheduleSceneOutcome)
