package com.santacut.domain.analysis.model

/**
 * 같은 파일을 같은 본인 이름으로 다른 닉네임에서 다시 내 순위에서 빠지는 평가 하나.
 *
 * @property userId 빠지는 평가의 참가자
 * @property assessmentId 빠지는 평가
 * @property keptAssessmentId 그 제출로 순위에 남긴(가장 최근) 평가
 */
data class RepeatedSubmission(
    val userId: String,
    val assessmentId: String,
    val keptAssessmentId: String,
)
