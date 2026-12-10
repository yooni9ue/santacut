package com.santacut.domain.analysis.model

/**
 * 같은 제출로 합쳐져 순위에서 빠지는 평가 목록([Assessments.repeatedSubmissions]).
 */
class RepeatedSubmissions(private val values: List<RepeatedSubmission>) {
    /** 방어 복사본. */
    fun toList(): List<RepeatedSubmission> = values.toList()
}
