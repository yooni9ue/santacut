package com.santacut.application.analysis.runner

import com.santacut.application.analysis.result.RecapChangeResult
import com.santacut.application.global.TransactionRunner
import com.santacut.domain.analysis.model.AnalysisEvents
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.AnalysisPayload
import com.santacut.domain.analysis.model.AnalysisSubmission
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.IdempotencyKey
import com.santacut.domain.analysis.service.AnalysisJobService
import com.santacut.domain.analysis.service.AssessmentService
import com.santacut.domain.analysis.service.ScoreCacheService
import com.santacut.domain.dossier.service.DossierService
import com.santacut.domain.ranking.service.RankingService
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.service.RecapReportService
import com.santacut.domain.roast.service.RoastService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.willThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.context.ApplicationEventPublisher
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

/**
 * 리캡 시작 표시는 진행 단계 안내일 뿐이라, 표시에 실패해도 작업 흐름(리캡 쓰기와 결과 기록)을 막지 않는다.
 * 리캡 덱이나 장문 보고서를 반영하면 커밋 뒤 리캡 스트림에 알리고, 반영하지 않았으면 알리지 않는다.
 */
class HeldJobRunnerRecapTest {
    private val analysisJobService = mock(AnalysisJobService::class.java)
    private val roastService = mock(RoastService::class.java)
    private val recapReportService = mock(RecapReportService::class.java)
    private val eventPublisher = mock(ApplicationEventPublisher::class.java)
    private val runner = HeldJobRunner(
        analysisJobService, mock(AssessmentService::class.java), mock(ScoreCacheService::class.java), mock(DossierService::class.java), roastService,
        recapReportService, mock(RankingService::class.java), TransactionRunner(TransactionTemplate(NoTransactions)), eventPublisher, Clock.fixed(NOW, ZoneOffset.UTC),
    )
    private val participantId = UUID.randomUUID()
    private val job = AnalysisJob.enqueue(
        participantId, IdempotencyKey.from("key-recap-mark-failure"), AnalysisSubmission(DataSource.KAKAO, AnalysisEvents(emptyList())),
        AnalysisPayload("{}"), NOW,
    )

    @Test
    fun `리캡 덱 완성을 반영하면 그 참가자의 리캡이 바뀌었다고 알린다`() {
        given(roastService.complete(ASSESSMENT_ID, DRAFT)).willReturn(true)

        runner.finishRecap(job, ASSESSMENT_ID, DRAFT)

        verify(eventPublisher).publishEvent(RecapChangeResult(participantId))
    }

    @Test
    fun `리캡 덱을 반영하지 못했으면 알리지 않는다`() {
        given(roastService.complete(ASSESSMENT_ID, DRAFT)).willReturn(false)

        runner.finishRecap(job, ASSESSMENT_ID, DRAFT)

        verifyNoInteractions(eventPublisher)
    }

    @Test
    fun `보고서 대기를 남은 묶음 없이 끝냈을 때만 알린다`() {
        given(recapReportService.finish(ASSESSMENT_ID)).willReturn(false)
        runner.finishReport(job, ASSESSMENT_ID)
        verify(eventPublisher, never()).publishEvent(RecapChangeResult(participantId))

        given(recapReportService.finish(ASSESSMENT_ID)).willReturn(true)
        runner.finishReport(job, ASSESSMENT_ID)

        verify(eventPublisher).publishEvent(RecapChangeResult(participantId))
    }

    @Test
    fun `리캡 시작 표시를 저장하다 실패해도 예외를 밖으로 내지 않는다`() {
        willThrow(IllegalStateException("database is locked")).given(analysisJobService).startRecap(job, NOW)

        runner.startRecap(job)

        verify(analysisJobService).startRecap(job, NOW)
    }

    /** 트랜잭션 경계만 흉내 내는 관리자. 이 테스트는 DB를 쓰지 않는다. */
    private object NoTransactions : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()

        override fun commit(status: TransactionStatus) = Unit

        override fun rollback(status: TransactionStatus) = Unit
    }

    companion object {
        private val NOW: Instant = Instant.parse("2099-12-01T00:00:00Z")
        private const val ASSESSMENT_ID = "assessment"
        private val DRAFT = RoastDraft("{}", 1, "model")
    }
}
