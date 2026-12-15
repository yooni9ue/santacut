package com.santacut.application.analysis.runner

import com.santacut.application.analysis.result.RecapChangeResult
import com.santacut.application.analysis.result.SameDigestReuse
import com.santacut.application.global.Runner
import com.santacut.application.global.TransactionRunner
import com.santacut.domain.analysis.model.AnalysisFailureCode
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.ScoredAssessment
import com.santacut.domain.analysis.model.ScoringAttempt
import com.santacut.domain.analysis.model.ScoringFailure
import com.santacut.domain.analysis.service.AnalysisJobService
import com.santacut.domain.analysis.service.AssessmentService
import com.santacut.domain.analysis.service.ScoreCacheService
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.dossier.service.DossierService
import com.santacut.domain.ranking.service.RankingService
import com.santacut.domain.roast.model.ReportPart
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.service.RecapReportService
import com.santacut.domain.roast.service.RoastService
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import java.time.Clock
import java.time.Instant
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * 채점 작업을 리스로 잡고, 리스를 아직 쥔 동안에만 결과를 기록하는 실행기.
 *
 * 리스 획득, AI 호출, 결과 기록을 한 트랜잭션으로 묶으면 느린 AI 호출 동안 SQLite 쓰기 잠금을 쥐게 된다.
 * 그래서 만료 정리, 리스 획득, 재사용 확인, 결과 기록, 실패 정리를 각각 짧은 트랜잭션으로 나눈다.
 * 작업 잡기는 커밋까지 [claimLock] 안에서 해 두 스레드가 같은 작업을 잡지 않게 한다.
 * 리스 토큰은 잡은 작업([AnalysisJob.leaseToken])에 있다. 리스를 잃었으면(다른 작업자가 가져갔거나 이미 끝났으면) 아무것도 쓰지 않는다.
 * 리캡 덱 완성([finishRecap])과 장문 보고서 몫 반영([finishReportPart], [finishReport])은 같은 팩폭 결과 행을 고치므로, 커밋까지 [resultLock] 안에서 한 줄로 세운다.
 * 보고서 묶음은 보고서 스레드에서 끝나는 대로 반영되므로 이 잠금이 없으면 한 반영이 다른 반영을 덮어쓸 수 있다.
 * 이 셋은 반영이 커밋되면 리캡이 바뀌었다고([RecapChangeResult]) 알려, 열린 리캡 스트림이 새 리캡을 바로 보내게 한다.
 */
@Runner
class HeldJobRunner(
    private val analysisJobService: AnalysisJobService,
    private val assessmentService: AssessmentService,
    private val scoreCacheService: ScoreCacheService,
    private val dossierService: DossierService,
    private val roastService: RoastService,
    private val recapReportService: RecapReportService,
    private val rankingService: RankingService,
    private val transaction: TransactionRunner,
    private val eventPublisher: ApplicationEventPublisher,
    private val clock: Clock,
) {
    private val logger = LoggerFactory.getLogger(HeldJobRunner::class.java)
    private val claimLock = ReentrantLock()
    private val resultLock = ReentrantLock()

    /**
     * AI가 꺼져 있거나 비용 한도에 막혀도 리스가 끝난 실행 작업을 대기열로 되돌리고 24시간 넘게 기다린 작업은 정리한다(기획 §4.6).
     * 리스 획득과 따로 짧은 트랜잭션으로 연다.
     */
    fun expireOverdue() = transaction.run { analysisJobService.expireOverdueJobs(clock.instant()) }

    /**
     * 꺼낼 수 있는 다음 작업의 리스를 잡는다. 시즌이 마감됐으면 그 자리에서 AI 없이 끝낸다.
     * 찾기와 리스 기록을 한 트랜잭션에 두고 커밋까지 [claimLock]으로 묶어, 다른 스레드가 같은 작업을 동시에 찾지 못하게 한다.
     */
    fun claimNext(): AnalysisJob? {
        val lease = UUID.randomUUID().toString()
        return claimLock.withLock { transaction.call { analysisJobService.claimNext(lease, clock.instant()) } }
    }

    /**
     * 저장할 조서를 트랜잭션 밖에서 미리 만든다. 집계와 JSON 직렬화는 CPU만 쓰므로 쓰기 잠금을 쥐기 전에 하고,
     * 작업 성공이 제출 내용을 지우므로 그 전에 한다. 집계에 실패하면 null이고 조서 없이 결과를 저장한다.
     */
    fun draftDossier(job: AnalysisJob): DossierDraft? = dossierService.draft(job)

    /** 같은 채점 입력의 재제출에 지난 결과를 다시 쓸지. 거짓이면 [reuseIfSameDigest]를 거치지 않고 새로 채점한다. */
    fun reusesSameDigest(): Boolean = analysisJobService.reusesSameDigest()

    /**
     * 같은 참가자가 같은 채점 입력으로 낸 지난 작업이 있으면 그 결과와 조서([dossier]는 지난 조서가 없을 때 쓴다)로 이 작업을 끝낸다.
     * 리스를 잃었거나 시즌이 마감됐어도 더 할 일이 없으니 끝낸 것([SameDigestReuse.handled])으로 본다. 옮겨 적은 새 평가 ID도 돌려준다.
     * 이번 작업에서 장문 보고서를 새로 쓰면([reportPlanned]) 옮겨 적은 결과에 보고서 대기 표시를 남긴다.
     */
    fun reuseIfSameDigest(attempt: ScoringAttempt, dossier: DossierDraft?, roast: RoastDraft? = null, reportPlanned: Boolean = false): SameDigestReuse =
        transaction.call { reuseHeld(attempt, dossier, roast, reportPlanned) } ?: SameDigestReuse.NONE

    /**
     * 같은 채점 입력으로 성공한 지난 작업이 있는데 그 팩폭 결과를 그대로 옮길 수 없으면([RoastService.isReusable]) 지난 평가.
     * 그 밖에는 null이다. 시즌이 이미 마감됐으면 재사용이 SEASON_FROZEN으로 끝나므로 작가를 부르지 않게 null이다.
     * 호출하는 쪽은 이 평가의 총점과 항목 점수로 트랜잭션 밖에서 작가를 한 번 부르고 [reuseIfSameDigest]에 넘긴다.
     */
    fun assessmentNeedingRoast(attempt: ScoringAttempt): Assessment? = transaction.call {
        if (analysisJobService.isSeasonClosedAt(clock.instant())) return@call null
        val job = analysisJobService.findHeld(attempt.job) ?: return@call null
        val previousAssessmentId = analysisJobService.findSameDigest(job, attempt.digestHash)?.reusableAssessmentId() ?: return@call null
        if (roastService.isReusable(previousAssessmentId)) null else assessmentService.get(previousAssessmentId)
    }

    /**
     * 같은 채점 입력으로 성공한 지난 작업이 있는데 그 결과에 장문 보고서가 없으면(지난 보고서가 떨어졌거나 실패했거나 꺼져 있었으면) 지난 평가. 그 밖에는 null이다.
     * 지난 결과를 옮기기만 하면 이번 작업도 영영 보고서가 없으므로, 호출하는 쪽은 이 평가로 보고서를 이번 작업에서 새로 쓴다. 시즌이 이미 마감됐거나
     * 보고서 호출이 꺼져 있으면([RecapReportService.isEnabled]) null이다.
     */
    fun assessmentNeedingReport(attempt: ScoringAttempt): Assessment? = transaction.call {
        if (!recapReportService.isEnabled() || analysisJobService.isSeasonClosedAt(clock.instant())) return@call null
        val job = analysisJobService.findHeld(attempt.job) ?: return@call null
        val previousAssessmentId = analysisJobService.findSameDigest(job, attempt.digestHash)?.reusableAssessmentId() ?: return@call null
        if (roastService.hasReport(previousAssessmentId)) null else assessmentService.get(previousAssessmentId)
    }

    /**
     * 같은 입력 재사용 전에 작가를 부를 때(지난 팩폭 결과를 옮길 수 없을 때) 리캡 만들기를 시작한다고 짧은 트랜잭션으로 표시한다. 커밋 뒤 진행 상황 스트림이 RECAP 단계를 보낸다.
     * 작업은 재사용으로 끝날 때까지 실행 중으로 남는다. 새로 채점한 작업은 [complete]로 먼저 끝내고 작가를 그 뒤에 부르므로 이 표시를 쓰지 않는다.
     * 진행 단계 표시일 뿐이라 실패해도(DB 잠금 등) 작업을 실패시키지 않는다. 작업 ID와 예외 종류만 남기고 리캡 쓰기를 이어 간다.
     */
    fun startRecap(job: AnalysisJob) {
        try {
            transaction.run { analysisJobService.startRecap(job, clock.instant()) }
        } catch (exception: RuntimeException) {
            logger.warn("분석 작업 {} 리캡 시작 표시 실패, 표시 없이 이어 간다: {}", job.id, exception.javaClass.simpleName)
        }
    }

    /**
     * 평가와 미리 만든 조서([dossier]), 작가 문장을 기다리는 대체 문장 팩폭 결과([fallback])를 저장하고 작업을 성공으로 끝낸 뒤 같은 트랜잭션에서 순위 다시 계산을 요청한다.
     * 커밋 뒤 진행 상황이 RANKING_PENDING이 되어 결과 화면으로 넘어가고, 리캡 조회는 작가 문장이 올 때까지 숫자·기록 카드만 보여 준다.
     * 계산은 순위 다시 계산 작업자가 모아서 한다. 시즌이 이미 마감됐으면 작업 쪽 규칙에 따라 실패로 끝내고 평가를 저장하지 않는다.
     * 장문 보고서도 부르면([reportPlanned]) 리캡 조회는 보고서까지 기다린다.
     * 저장한 평가의 ID를 돌려주고, 리스를 잃었거나 시즌이 마감돼 저장하지 않았으면 null이다(작가를 부를 필요가 없다).
     */
    fun complete(attempt: ScoringAttempt, scored: ScoredAssessment, dossier: DossierDraft?, fallback: RoastDraft, reportPlanned: Boolean = false): String? =
        completeWith(attempt, dossier, fallback, reportPlanned) { job, completedAt -> assessmentService.record(job, scored, completedAt) }

    /**
     * 같은 채점 입력으로 이미 점수를 받은 평가 [earlier](다른 닉네임의 것일 수 있다)의 총점·항목 점수·점수 규칙 판을 그대로 옮겨 이 작업의 평가로 저장하고,
     * 나머지(이번 조서, 대체 문장 리캡, 작업 성공, 순위 다시 계산 요청)는 [complete]와 같이 한다. 채점 AI는 부르지 않는다. 팩폭 작가와 장문 보고서는 호출하는 쪽이 새로 부른다.
     */
    fun completeWithScoreOf(attempt: ScoringAttempt, earlier: Assessment, dossier: DossierDraft?, fallback: RoastDraft, reportPlanned: Boolean = false): String? =
        completeWith(attempt, dossier, fallback, reportPlanned) { job, completedAt ->
            logger.info("분석 작업 {} 채점 입력이 평가 {}와 같아 그 점수를 다시 쓴다", job.id, earlier.id)
            assessmentService.reuse(job, earlier.id, completedAt)
        }

    /**
     * 같은 파일·같은 본인 이름으로 이미 점수를 받은 가장 최근 평가. 참가자(닉네임)와 상관없이 찾고, 없으면 null이다(새로 채점한다).
     * 같은 입력의 점수가 AI 표본에 따라 흔들리지 않게, 리캡 문장은 새로 쓰더라도 점수는 이 평가 것을 쓴다.
     */
    fun assessmentScoredAlike(attempt: ScoringAttempt): Assessment? = transaction.call { assessmentService.findScoredAlike(attempt.digestHash) }

    /**
     * 같은 채점 입력으로 처음 받은 점수([com.santacut.domain.analysis.model.ScoreCache])로 만든 채점 결과. 없으면 null이다(채점 AI를 부른다).
     * 참가자를 지워 [assessmentScoredAlike]로 찾을 평가가 없어도 남아 있어, 다시 가입해 같은 파일을 올려도 같은 총점이 나온다.
     */
    fun cachedScore(attempt: ScoringAttempt): ScoredAssessment? = transaction.call { scoreCacheService.findScored(attempt) }

    private fun completeWith(
        attempt: ScoringAttempt,
        dossier: DossierDraft?,
        fallback: RoastDraft,
        reportPlanned: Boolean,
        recordAssessment: (AnalysisJob, Instant) -> Assessment,
    ): String? = transaction.call {
        val job = analysisJobService.findHeld(attempt.job) ?: return@call null
        val completedAt = clock.instant()
        if (analysisJobService.freezeIfSeasonClosed(job, completedAt)) return@call null
        val assessment = recordAssessment(job, completedAt)
        scoreCacheService.remember(attempt.digestHash, assessment, completedAt)
        dossierService.record(assessment, dossier, completedAt)
        roastService.recordPending(assessment, fallback, completedAt, reportPlanned)
        analysisJobService.succeed(job, assessment.id, completedAt, attempt.digestHash)
        rankingService.requestRebuild()
        assessment.id
    }

    /**
     * 끝난 작업 [job]의 평가 [assessmentId]가 기다리던 작가 결과 [roast]를 짧은 트랜잭션으로 반영해 리캡 덱을 완성한다.
     * 작업은 이미 성공으로 끝나 리스와 상관없다. 반영하지 못해도(평가가 지워짐, DB 잠금 등) 대체 문장 덱이 대기 시간 뒤 완성본이 되므로 예외를 내지 않는다.
     */
    fun finishRecap(job: AnalysisJob, assessmentId: String, roast: RoastDraft) {
        try {
            val applied = resultLock.withLock { transaction.call { roastService.complete(assessmentId, roast) } } == true
            logger.info("분석 작업 {} 리캡 덱 완성 반영 {}", job.id, applied)
            if (applied) announceRecapChange(job)
        } catch (exception: RuntimeException) {
            logger.warn("분석 작업 {} 리캡 덱 완성 반영 실패, 대체 문장 덱으로 남는다: {}", job.id, exception.javaClass.simpleName)
        }
    }

    /**
     * 끝난 작업 [job]의 평가 [assessmentId]가 기다리던 장문 보고서 몫 [part](묶음 하나나 보고서 전체, 떨어졌거나 실패했으면 보고서 없음)를 짧은 트랜잭션으로 반영한다.
     * 보고서 스레드에서 끝나는 대로 부르며, [resultLock]으로 다른 반영과 한 줄로 세운다. 반영하지 못해도 예외를 내지 않는다(남은 몫이나 [finishReport]가 대기를 끝낸다).
     */
    fun finishReportPart(job: AnalysisJob, assessmentId: String, part: ReportPart) {
        val name = part.group?.name ?: "전체"
        try {
            val applied = resultLock.withLock { transaction.call { recapReportService.applyPart(assessmentId, part) } } == true
            logger.info("분석 작업 {} 장문 보고서 {} 반영 {}(보고서 {})", job.id, name, applied, part.report != null)
            if (applied) announceRecapChange(job)
        } catch (exception: RuntimeException) {
            logger.warn("분석 작업 {} 장문 보고서 {} 반영 실패: {}", job.id, name, exception.javaClass.simpleName)
        }
    }

    /**
     * 끝난 작업 [job]의 평가 [assessmentId]가 아직 보고서를 기다리면 남은 몫 없이 대기를 끝낸다(묶음이 시간 안에 끝나지 않았거나 반영에 실패했을 때).
     * 판결 묶음이 반영됐으면 그때까지 합친 보고서를 남기고, 아니면 보고서 없이 끝낸다. 모든 몫을 반영했으면 할 일이 없다. 끝내지 못해도 예외를 내지 않는다.
     */
    fun finishReport(job: AnalysisJob, assessmentId: String) {
        try {
            val finished = resultLock.withLock { transaction.call { recapReportService.finish(assessmentId) } } == true
            if (!finished) return
            logger.info("분석 작업 {} 장문 보고서를 남은 묶음 없이 마쳤다", job.id)
            announceRecapChange(job)
        } catch (exception: RuntimeException) {
            logger.warn("분석 작업 {} 장문 보고서 마치기 실패, 대기 시간 뒤 카드와 끝난 절만 보여 준다: {}", job.id, exception.javaClass.simpleName)
        }
    }

    /**
     * 리스를 아직 쥐고 있으면 실패 종류([ScoringFailure])에 따라 작업을 끝내거나 대기열로 되돌린다([AnalysisJob.settle]).
     * 받은 답에서 난 실패만 채점 입력 해시([digestHash])와 과금 여부([billed])를 넘긴다.
     */
    fun settle(job: AnalysisJob, failure: ScoringFailure, digestHash: String? = null, billed: Boolean = false) =
        transaction.run { analysisJobService.settleFailure(job, failure, digestHash, billed, clock.instant()) }

    /** 커밋한 리캡 변경을 알린다. 받는 쪽(리캡 스트림)은 스스로 실패를 삼키므로 반영 흐름을 막지 않는다. */
    private fun announceRecapChange(job: AnalysisJob) = eventPublisher.publishEvent(RecapChangeResult(UUID.fromString(job.userId)))

    private fun reuseHeld(attempt: ScoringAttempt, dossier: DossierDraft?, roast: RoastDraft?, reportPlanned: Boolean): SameDigestReuse {
        val job = analysisJobService.findHeld(attempt.job) ?: return SameDigestReuse.ENDED
        val previous = analysisJobService.findSameDigest(job, attempt.digestHash) ?: return SameDigestReuse.NONE
        logger.info("분석 작업 {} 채점 입력이 지난 작업 {}와 같아 채점 AI를 부르지 않는다(보고서 새로 씀 {})", job.id, previous.id, reportPlanned)
        val now = clock.instant()
        if (analysisJobService.freezeIfSeasonClosed(job, now)) return SameDigestReuse.ENDED
        return SameDigestReuse(true, finishLike(job, previous, attempt.digestHash, dossier, roast, reportPlanned, now))
    }

    /**
     * 지난 작업이 성공했으면 그 평가와 조서 집계, 팩폭 결과를 옮겨 적고 순위 다시 계산을 요청한 뒤 새 평가 ID를 돌려준다. 실패했으면 같은 이유로 끝내고 null이다.
     * 새로 쓴 팩폭 결과 [roast]가 있으면(지난 결과를 그대로 옮길 수 없을 때) 그것에 지난 장문 보고서를 붙여, 없으면 지난 결과를 통째로 옮겨 적는다.
     * 장문 보고서를 새로 쓰면([reportPlanned]) 보고서 대기 표시를 함께 남긴다. 보고서 호출이 꺼져 있으면 지난 장문 보고서를 옮기지 않는다(새 평가는 카드만).
     */
    private fun finishLike(
        job: AnalysisJob,
        previous: AnalysisJob,
        digestHash: String,
        dossier: DossierDraft?,
        roast: RoastDraft?,
        reportPlanned: Boolean,
        now: Instant,
    ): String? {
        val previousAssessmentId = previous.reusableAssessmentId()
        if (previousAssessmentId == null) {
            analysisJobService.fail(job, previous.reusableFailure() ?: AnalysisFailureCode.ANALYSIS_FAILED, now, digestHash)
            return null
        }
        val assessment = assessmentService.reuse(job, previousAssessmentId, now)
        scoreCacheService.remember(digestHash, assessment, now)
        dossierService.reuse(previousAssessmentId, assessment, dossier, now)
        val carryReport = recapReportService.isEnabled()
        if (roast != null) {
            roastService.record(assessment, roast, now, previousAssessmentId.takeIf { carryReport }, reportPlanned)
        } else {
            roastService.reuse(previousAssessmentId, assessment, dossier, now, reportPlanned, carryReport)
        }
        analysisJobService.succeed(job, assessment.id, now, digestHash)
        rankingService.requestRebuild()
        return assessment.id
    }
}
