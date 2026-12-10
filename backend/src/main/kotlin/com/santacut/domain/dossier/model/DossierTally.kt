package com.santacut.domain.dossier.model

import com.santacut.domain.analysis.model.AnalysisScope

/**
 * 메시지에서 센 조서 집계값과 톤. 위기 표현 횟수는 톤을 정하는 데만 쓰고 담지 않는다.
 * 원본 파일 제출에서는 작업 페이로드에도 실린다([com.santacut.domain.analysis.model.AnalysisSubmission.dossier]).
 */
data class DossierTally(val stats: DossierStats, val tone: DossierTone) {
    /** 지금 집계 규칙 판으로 센 값인지. 배포 전에 대기열에 들어간 작업의 집계는 판이 다를 수 있다. */
    fun isCurrentVersion(): Boolean = stats.version == DossierStats.VERSION

    /**
     * 방 집계를 뺀 값. 제출 한도에 맞춰 고른 표본 이벤트로 다시 센 집계는 남들 메시지가 잘려 방 비교가 실제와 어긋나므로 이것을 쓴다.
     */
    fun withoutRoom(): DossierTally = copy(stats = stats.copy(room = null))

    /** 원본 파일 가운데 실제로 분석한 범위 [scope]를 담은 집계. */
    fun withScope(scope: AnalysisScope): DossierTally = copy(stats = stats.copy(scope = scope))

    /** 저장할 조서. [statsJson]은 [stats]를 JSON으로 쓴 것이다. */
    fun toDraft(statsJson: String): DossierDraft = DossierDraft(statsJson, tone, stats.version)
}
