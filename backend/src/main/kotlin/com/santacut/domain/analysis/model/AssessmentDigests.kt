package com.santacut.domain.analysis.model

/**
 * 평가별 채점 입력 해시 목록. 같은 파일을 같은 본인 이름으로 여러 번 낸 평가를 가려낼 때 쓴다.
 */
class AssessmentDigests(values: List<AssessmentDigest>) {
    private val values: Map<String, String> = values.associate { digest -> digest.assessmentId to digest.digestHash }

    /** 같은 제출로 묶는 열쇠. 해시를 모르는 평가는 자기 ID라 다른 평가와 묶이지 않는다. */
    fun submissionKeyOf(assessment: Assessment): String = values[assessment.id] ?: assessment.id

    companion object {
        val EMPTY = AssessmentDigests(emptyList())
    }
}
