package com.santacut.domain.analysis.model

/**
 * 평가 하나와 그 평가를 낸 작업의 두 해시. 리포지토리 조회 결과를 바로 담는다.
 *
 * @property digestHash 채점 입력 해시. 대화문 전체(본인 이름으로 가른 나·상대 표시 포함)와 모델·프롬프트·점수 규칙 판으로 내므로, 같은 파일도 파서·프롬프트·모델 판이
 *   바뀐 뒤 다시 내면 달라진다. 점수 재사용은 이 해시로만 한다. 해시가 없는 작업이면 null이다.
 * @property requestHash 요청 해시([AnalysisJob.requestHash]). 원본 파일 제출은 출처·본인 이름·원본 바이트, 이벤트 제출은 제출 본문의 해시라 판과 상관없다.
 *   순위에서 같은 제출을 합칠 때 쓴다(이슈 #226). 원문은 담지 않는다.
 */
data class AssessmentDigest(
    val assessmentId: String,
    val digestHash: String?,
    val requestHash: String,
)
