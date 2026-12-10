package com.santacut.domain.roast.model

/**
 * 검증을 통과한 장문 보고서 [report]와 그 보고서를 만든 작가 응답 [answer]. 저장은 [report]로 하고,
 * 윤문 호출은 인용 줄 번호까지 담긴 [answer]를 받아 문장만 다듬는다. [trimmed]는 검증이 [answer]에서 뺀 문장 수다(윤문할지 가르는 데 쓴다).
 */
class ReportDraft(val answer: ReportAnswer, val report: RoastReport, val trimmed: Int = 0) {
    /** 검증이 문장을 하나라도 뺐는지. 뺀 자리 때문에 앞뒤 문장이 끊겨 읽힐 수 있다. */
    fun isTrimmed(): Boolean = trimmed > 0
}
