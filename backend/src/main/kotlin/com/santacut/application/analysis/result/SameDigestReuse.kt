package com.santacut.application.analysis.result

/**
 * 같은 채점 입력 재사용([com.santacut.application.analysis.runner.HeldJobRunner.reuseIfSameDigest])의 결과.
 *
 * @property handled 재사용으로 이 작업을 더 할 일 없이 끝냈는지(리스를 잃었거나 시즌이 마감됐거나 지난 작업이 실패해 같은 이유로 끝낸 경우 포함)
 * @property assessmentId 지난 평가를 옮겨 적은 새 평가 ID. 옮겨 적지 않았으면 null이다.
 */
data class SameDigestReuse(val handled: Boolean, val assessmentId: String? = null) {
    companion object {
        /** 같은 입력의 지난 작업이 없어 새로 채점해야 한다. */
        val NONE = SameDigestReuse(false)

        /** 평가를 옮겨 적지 않고 끝냈다(리스 잃음, 시즌 마감, 지난 작업 실패). */
        val ENDED = SameDigestReuse(true)
    }
}
