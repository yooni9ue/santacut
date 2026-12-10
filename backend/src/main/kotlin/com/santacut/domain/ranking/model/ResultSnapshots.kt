package com.santacut.domain.ranking.model

import com.santacut.domain.analysis.model.RepeatedSubmissions

/**
 * 순위 스냅숏 목록.
 */
class ResultSnapshots(private val values: List<ResultSnapshot>) {
    fun isEmpty(): Boolean = values.isEmpty()

    /**
     * 같은 제출로 합쳐져 순위표에서 빠진 평가 [repeated]마다, 남긴 평가의 스냅숏과 같은 순위·배송 값의 숨은 스냅숏([ResultSnapshot.mergedFor])을 더한다.
     * 남긴 평가가 순위에 오르지 못했으면(참가자나 지역이 없음) 숨은 스냅숏도 만들지 않는다.
     */
    fun plusMerged(repeated: RepeatedSubmissions): ResultSnapshots {
        val byAssessment = values.associateBy(ResultSnapshot::assessmentId)
        return ResultSnapshots(
            values + repeated.toList().mapNotNull { merged -> byAssessment[merged.keptAssessmentId]?.mergedFor(merged.userId, merged.assessmentId) },
        )
    }

    /** 저장에 넘길 방어 복사본. */
    fun toList(): List<ResultSnapshot> = values.toList()
}
