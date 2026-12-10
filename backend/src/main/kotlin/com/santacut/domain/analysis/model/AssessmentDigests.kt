package com.santacut.domain.analysis.model

/**
 * 평가별 해시 목록. 같은 파일을 같은 본인 이름으로 여러 번 낸 평가를 가려낼 때 쓴다.
 * 요청 해시(판과 상관없는 원본 해시)가 같거나 채점 입력 해시가 같은 평가를 한 제출로 묶고, 묶임은 이어진다(A와 B가 요청 해시로, B와 C가 채점 입력 해시로 같으면 셋이 한 제출).
 * 이슈 #226: 채점 입력 해시만 보면 파서를 고치기 전에 낸 평가(현시기 69.26점)와 뒤에 낸 평가(현시기1 70.63점)가 같은 파일인데도 따로 순위에 올랐다.
 * 요청 해시는 작업 행에 처음부터 있던 값이라 옛 평가도 따로 채우지 않고 묶인다.
 */
class AssessmentDigests(values: List<AssessmentDigest>) {
    private val keys: Map<String, String> = submissionKeysOf(values)

    /** 같은 제출로 묶는 열쇠. 해시를 모르는 평가는 자기 ID라 다른 평가와 묶이지 않는다. */
    fun submissionKeyOf(assessment: Assessment): String = keys[assessment.id] ?: assessment.id

    companion object {
        val EMPTY = AssessmentDigests(emptyList())

        private const val REQUEST_PREFIX = "request:"
        private const val DIGEST_PREFIX = "digest:"

        /** 평가 ID마다 그 평가가 든 묶음의 대표 열쇠. 두 해시를 마디로 이은 묶음마다 가장 작은 열쇠를 대표로 삼아 늘 같은 결과를 낸다. */
        private fun submissionKeysOf(values: List<AssessmentDigest>): Map<String, String> {
            val parents = mutableMapOf<String, String>()
            values.forEach { digest -> digest.digestHash?.let { hash -> union(parents, REQUEST_PREFIX + digest.requestHash, DIGEST_PREFIX + hash) } }
            return values.associate { digest -> digest.assessmentId to root(parents, REQUEST_PREFIX + digest.requestHash) }
        }

        private fun union(parents: MutableMap<String, String>, first: String, second: String) {
            val (low, high) = listOf(root(parents, first), root(parents, second)).sorted()
            if (low != high) parents[high] = low
        }

        private tailrec fun root(parents: Map<String, String>, key: String): String {
            val parent = parents[key] ?: return key
            return if (parent == key) key else root(parents, parent)
        }
    }
}
