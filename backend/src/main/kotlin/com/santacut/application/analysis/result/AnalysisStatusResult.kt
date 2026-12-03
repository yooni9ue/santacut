package com.santacut.application.analysis.result

import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.AnalysisProgress
import java.time.Instant

/**
 * 분석 작업의 현재 상태.
 *
 * @property status 응답용 진행 단계 이름([AnalysisProgress])
 * @property errorCode 실패 이유 이름. 실패하기 전에는 null이다.
 * @property eventId 진행 상황 스트림 이벤트 ID로 쓰는 진행 단계 순번([AnalysisProgress.ordinal])
 * @property terminal 더 바뀌지 않는 단계인지. 스트림은 이 단계를 보낸 뒤 닫는다.
 * @property nextChangeAt 최소 노출 시간([com.santacut.domain.analysis.model.AnalysisPacing]) 때문에 늦춰 보여 주는 단계가 다음에 바뀌는 시각.
 *   늦추고 있지 않으면 null이다. 응답에는 싣지 않고 진행 상황 스트림이 다시 보낼 때를 정하는 데만 쓴다.
 */
data class AnalysisStatusResult(
    val id: String,
    val status: String,
    val errorCode: String?,
    val assessmentId: String?,
    val createdAt: Instant,
    val finishedAt: Instant?,
    val eventId: Int,
    val terminal: Boolean,
    val nextChangeAt: Instant? = null,
) {
    companion object {
        /** 끝난 작업을 진행 중으로 늦춰 보여 줄 때([nextChangeAt]이 있을 때)는 평가 ID와 완료 시각도 아직 숨긴다. */
        fun from(job: AnalysisJob, progress: AnalysisProgress, nextChangeAt: Instant? = null): AnalysisStatusResult {
            val paced = nextChangeAt != null
            return AnalysisStatusResult(
                job.id, progress.name, job.errorCode?.name, job.assessmentId.takeUnless { paced }, job.createdAt,
                job.finishedAt.takeUnless { paced }, progress.ordinal, progress.isTerminal(), nextChangeAt,
            )
        }
    }
}
