package com.santacut.domain.roast.model

/**
 * 검증을 통과한 장문 보고서 [report]와 그 보고서를 만든 작가 응답 [answer]. 저장은 [report]로 하고,
 * 윤문 호출은 인용 줄 번호까지 담긴 [answer]를 받아 문장만 다듬는다.
 */
class ReportDraft(val answer: ReportAnswer, val report: RoastReport)
