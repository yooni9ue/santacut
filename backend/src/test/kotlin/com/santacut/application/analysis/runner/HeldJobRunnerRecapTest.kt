package com.santacut.application.analysis.runner

import com.santacut.application.global.TransactionRunner
import com.santacut.domain.analysis.model.AnalysisEvents
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.AnalysisPayload
import com.santacut.domain.analysis.model.AnalysisSubmission
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.IdempotencyKey
import com.santacut.domain.analysis.service.AnalysisJobService
import com.santacut.domain.analysis.service.AssessmentService
import com.santacut.domain.dossier.service.DossierService
import com.santacut.domain.ranking.service.RankingService
import com.santacut.domain.roast.service.RecapReportService
import com.santacut.domain.roast.service.RoastService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.willThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

/** 리캡 시작 표시는 진행 단계 안내일 뿐이라, 표시에 실패해도 작업 흐름(리캡 쓰기와 결과 기록)을 막지 않는다. */
class HeldJobRunnerRecapTest {
    private val analysisJobService = mock(AnalysisJobService::class.java)
    private val runner = HeldJobRunner(
        analysisJobService, mock(AssessmentService::class.java), mock(DossierService::class.java), mock(RoastService::class.java),
        mock(RecapReportService::class.java), mock(RankingService::class.java), TransactionRunner(TransactionTemplate(NoTransactions)), Clock.fixed(NOW, ZoneOffset.UTC),
    )

    @Test
    fun `리캡 시작 표시를 저장하다 실패해도 예외를 밖으로 내지 않는다`() {
        val job = AnalysisJob.enqueue(
            UUID.randomUUID(), IdempotencyKey.from("key-recap-mark-failure"), AnalysisSubmission(DataSource.KAKAO, AnalysisEvents(emptyList())),
            AnalysisPayload("{}"), NOW,
        )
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
    }
}
