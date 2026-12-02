package com.santacut.domain.analysis.model

/**
 * 화면에 보여 줄 분석 진행 단계. 저장하는 작업 상태([AnalysisJobStatus])를 응답용 어휘로 바꾼 값이다.
 * [VALIDATING]은 올린 원본 파일을 검증·정규화하는 단계다. JSON 이벤트로 낸 작업은 이 단계를 거치지 않는다.
 * [RECAP]은 채점을 마치고 리캡 카드 덱(팩폭 작가·편집 호출, 검증, 대체 문장)을 만드는 단계로, 화면 순서로는 [ANALYZING] 다음이다.
 * 진행 상황 스트림의 이벤트 ID가 순번([ordinal])이라, 기존 단계의 번호를 바꾸지 않으려고 맨 뒤에 둔다.
 */
enum class AnalysisProgress {
    VALIDATING,
    QUEUED,
    ANALYZING,
    RANKING_PENDING,
    SUCCEEDED,
    FAILED,
    RECAP,
    ;

    /** 더 바뀌지 않는 단계. 진행 상황 스트림은 이 단계를 보낸 뒤 닫는다. */
    fun isTerminal(): Boolean = this == SUCCEEDED || this == FAILED
}
