package com.santacut.domain.analysis.model

/**
 * 평가 하나와 그 평가를 낸 채점 입력 해시. 리포지토리 조회 결과를 바로 담는다.
 * 해시는 대화문 전체(본인 이름으로 가른 나·상대 표시 포함)와 모델·프롬프트·점수 규칙 판으로 내므로, 같은 파일을 같은 본인 이름으로 올렸을 때만 같다.
 */
data class AssessmentDigest(
    val assessmentId: String,
    val digestHash: String,
)
