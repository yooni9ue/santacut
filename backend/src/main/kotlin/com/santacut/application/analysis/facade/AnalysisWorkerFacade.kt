package com.santacut.application.analysis.facade

import com.santacut.application.analysis.runner.AiBudgetRunner
import com.santacut.application.analysis.runner.AnalysisWorkerRunner
import com.santacut.application.analysis.runner.HeldJobRunner
import com.santacut.application.global.Facade
import com.santacut.application.roast.runner.RecapReportRunner
import com.santacut.application.roast.runner.RoastRunner
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.ScoredAssessment
import com.santacut.domain.analysis.model.ScoringAttempt
import com.santacut.domain.analysis.model.ScoringFailure
import com.santacut.domain.analysis.service.AnalysisScoringService
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.global.exception.SantaCutException
import com.santacut.domain.prompt.model.PromptName
import com.santacut.domain.prompt.service.PromptService
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.model.ReportPart
import com.santacut.domain.roast.model.RoastPlan
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Future

/**
 * 대기 중인 분석 작업을 꺼내 AI 점수를 매기고 순위 다시 계산을 요청하는 백그라운드 작업자.
 *
 * 흐름은 `작업 잡기 → 조서 준비 → (재사용을 켰고) 같은 입력이면 지난 결과 재사용, 아니면 채점 → 팩폭 준비 → 결과 기록(대체 문장 리캡) → 장문 보고서 시작 → 팩폭 쓰기 → 리캡 완성 → 보고서 반영`,
 * 실패하면 `정리`다. 장문 보고서([RecapReportRunner])는 팩폭 작가와 나란히 돌아 리캡 대기를 늘리지 않는다.
 * 채점이 끝나면 평가·조서와 서버 대체 문장으로 채운 리캡을 작가 대기 표시와 함께 한 트랜잭션에 저장하고 작업을 성공으로 끝낸다.
 * 그래서 작업이 RANKING_PENDING이 되면 결과 화면으로 바로 넘어가고, `GET /v1/me/recap`은 작가 문장이 올 때까지 숫자·기록 카드만 `recap_pending: true`로 돌려준다.
 * 같은 작업자가 이어서 팩폭 작가·편집 호출을 하고 그 결과로 리캡을 바꿔 저장한다. 작가가 실패하면 대체 문장 덱이, 작업자가 죽으면 대기 시간 뒤 같은 덱이 완성본이 된다.
 * 채점 스레드와 자리는 [AnalysisWorkerRunner], 리스와 트랜잭션은 [HeldJobRunner], 비용 가드와 잠금은 [AiBudgetRunner],
 * 채점과 독립된 팩폭 작가 호출(실패해도 대체 문장)은 [RoastRunner]가 맡는다.
 *
 * AI를 부를 때마다 채점 프롬프트(`score`)의 최신 판을 DB에서 읽는다. 캐시하지 않으므로 관리자 API로 저장한 새 판이
 * 다음 작업부터 바로 쓰인다. 프롬프트가 하나도 없으면 작업은 ANALYSIS_FAILED로 실패하고 로그에 PROMPT_NOT_FOUND가 남는다.
 * 비용 한도에 닿았거나 제공자 문제로 멈춘 동안에는 작업을 잡지 않는다.
 * 로그에는 프롬프트 판 번호와 토큰 수 같은 숫자만 남긴다. 프롬프트, 제출 메시지, 모델 응답은 남기지 않는다.
 */
@Facade
class AnalysisWorkerFacade(
    private val scoring: AnalysisScoringService,
    private val promptService: PromptService,
    private val workers: AnalysisWorkerRunner,
    private val heldJobs: HeldJobRunner,
    private val budget: AiBudgetRunner,
    private val roasts: RoastRunner,
    private val reports: RecapReportRunner,
) {
    private val logger = LoggerFactory.getLogger(AnalysisWorkerFacade::class.java)

    /** 오래 기다린 작업을 정리하고, 빈 채점 스레드마다 작업을 하나씩 잡아 넘긴다. */
    @Scheduled(fixedDelayString = "\${santacut.ai.poll-delay-ms:${DEFAULT_POLL_DELAY_MS}}")
    fun dispatchJobs() {
        heldJobs.expireOverdue()
        workers.dispatch(::claimNext, ::process)
    }

    /** 작업 하나를 이 스레드에서 바로 잡아 채점한다. 잡을 작업이 없으면 아무것도 하지 않는다. */
    fun processNextJob() {
        heldJobs.expireOverdue()
        process(claimNext() ?: return)
    }

    /** AI를 쓸 수 있고 비용 가드가 막지 않을 때만 다음 작업을 잡는다. */
    private fun claimNext(): AnalysisJob? =
        if (scoring.isEnabled() && !budget.isBlocked()) heldJobs.claimNext() else null

    /**
     * 작업 하나를 채점한다. 실패하면 실패 종류에 따라 작업을 정리한다.
     * 스택 넘침([StackOverflowError])은 입력이 정한 실패라 그 작업만 ANALYSIS_FAILED로 끝낸다. 잡지 않으면 리스가 끝날 때마다
     * 같은 작업을 다시 잡아 시도를 다 쓸 때까지 되풀이한다.
     * 메모리 부족([OutOfMemoryError])은 잡지 않는다. JVM 옵션(ExitOnOutOfMemoryError)이 프로세스를 내리고 다시 띄우게 둔다.
     * 제공자 응답 본문이나 제출 메시지는 로그에 남기지 않는다. 실패한 작업은 새 요청으로만 다시 시도한다.
     */
    private fun process(job: AnalysisJob) {
        try {
            reuseOrScore(job)
        } catch (exception: Exception) {
            settle(job, ScoringFailure.of(exception), (exception as? SantaCutException)?.logReason() ?: exception.javaClass.simpleName)
        } catch (error: StackOverflowError) {
            settle(job, ScoringFailure.INPUT_REJECTED, error.javaClass.simpleName)
        }
    }

    /**
     * 조서를 미리 만들어 두고, 재사용을 켰고(santacut.analysis.reuse-same-digest) 채점 입력이 지난번과 같으면 지난 결과를 다시 쓴다. 아니면 같은 파일·같은 본인 이름으로 이미 받은 점수가
     * (어느 닉네임이든) 있으면 그 점수를 그대로 쓴다. 그 평가가 참가자 삭제로 사라졌어도 같은 입력으로 처음 받은 점수(점수 캐시)가 남아 있으면 그 숫자를 쓰고,
     * 둘 다 없을 때만 AI 점수를 받는다. 어느 쪽이든 결과를 먼저 기록한 뒤 팩폭 문장을 써 리캡을 완성한다.
     * 재사용은 기본으로 꺼져 있어, 같은 파일을 다시 올려도 팩폭 작가·장문 보고서는 새로 부른다. 점수만 처음 받은 값으로 고정한다.
     * 팩폭 준비(작가 입력 조립)는 작업 성공이 제출 원문을 지우기 전에 한다.
     * 지난 결과를 다시 쓸 때 지난 팩폭 결과를 그대로 옮길 수 없으면(없음, 모두 대체 문장) 트랜잭션 밖에서 작가를 한 번 부른 뒤 재사용한다.
     * 팩폭 쓰기는 실패해도 대체 문장으로 채우므로 채점 결과 기록을 막지 않는다. 장문 보고서는 작가와 나란히 쓰고, 끝난 몫(묶음)부터 보고서 스레드에서 반영한다.
     * 작가 결과를 반영한 뒤 남은 몫을 기다리고, 그때도 남은 몫이 있으면 그 몫 없이 보고서를 마친다.
     * 보고서 비용 예약은 작가가 먼저 예약한 뒤([writerReserved] 신호, 작가가 예약 없이 끝나도 보낸다) 보고서 여유 예산을 따져 한다([AiBudgetRunner.spendingOnReport]).
     */
    private fun reuseOrScore(job: AnalysisJob) {
        val attempt = scoring.prepare(job, promptService.latest(PromptName.SCORE))
        val dossier = heldJobs.draftDossier(job)
        if (heldJobs.reusesSameDigest() && reuseSameDigest(job, attempt, dossier)) return
        val earlier = heldJobs.assessmentScoredAlike(attempt)
        if (earlier != null) return keepEarlierScore(job, attempt, earlier, dossier)
        recordScore(job, attempt, heldJobs.cachedScore(attempt) ?: scoreFresh(attempt), dossier)
    }

    /**
     * 같은 파일·같은 본인 이름으로 이미 받은 점수 [earlier](다른 닉네임 것일 수 있다)를 그대로 쓰고 채점 AI는 부르지 않는다.
     * 같은 입력의 총점이 AI 표본에 따라 흔들리지 않게 하려는 것이다. 팩폭 작가와 장문 보고서는 새로 부른다(같은 파일 재업로드는 AI 문장을 새로 쓴다).
     */
    private fun keepEarlierScore(job: AnalysisJob, attempt: ScoringAttempt, earlier: Assessment, dossier: DossierDraft?) {
        val plan = roasts.prepare(job, earlier.scoreHundredths, earlier.dimensionScores(), dossier, earlier.lowConfidenceDimensions())
        val assessmentId = heldJobs.completeWithScoreOf(attempt, earlier, dossier, plan.fallback, reports.isPlanned(plan)) ?: return
        writeRecap(job, plan, assessmentId, dossier)
    }

    /**
     * AI 점수를 받는다. 같은 입력을 다른 작업이 동시에 채점해 그사이 점수 캐시가 생겼으면 먼저 남은 그 점수를 쓴다.
     * 같은 파일을 거의 동시에 올려도 결과가 하나로 모이게 하려는 것이다.
     */
    private fun scoreFresh(attempt: ScoringAttempt): ScoredAssessment {
        val fresh = score(attempt)
        budget.recordSuccess()
        return heldJobs.cachedScore(attempt) ?: fresh
    }

    /** 채점 결과 [scored](AI 답이나 점수 캐시)를 먼저 기록한 뒤 리캡을 쓴다. */
    private fun recordScore(job: AnalysisJob, attempt: ScoringAttempt, scored: ScoredAssessment, dossier: DossierDraft?) {
        val plan = roasts.prepare(job, scored.score.hundredths, scored.score.components, dossier, scored.score.lowConfidence)
        val assessmentId = heldJobs.complete(attempt, scored, dossier, plan.fallback, reports.isPlanned(plan)) ?: return
        writeRecap(job, plan, assessmentId, dossier)
    }

    /** 장문 보고서를 작가와 나란히 시작하고, 작가 문장으로 리캡 덱을 완성한 뒤 남은 보고서 몫을 기다려 마친다. */
    private fun writeRecap(job: AnalysisJob, plan: RoastPlan, assessmentId: String, dossier: DossierDraft?) {
        val writerReserved = CompletableFuture<Unit>()
        val report = reports.start(plan, dossier, writerReserved, budget::spendingOnReport) { part -> heldJobs.finishReportPart(job, assessmentId, part) }
        val draft = writeRoast(plan, writerReserved)
        heldJobs.finishRecap(job, assessmentId, draft)
        reports.await(report, job.id)
        heldJobs.finishReport(job, assessmentId)
    }

    /**
     * 채점 입력이 지난번과 같으면 지난 결과를 다시 써 이 작업을 끝내고 참을 돌려준다. 지난 작업이 없으면 거짓이다(새로 채점한다).
     * 지난 팩폭 결과를 그대로 옮길 수 없으면 작가를 한 번 새로 부르고, 지난 결과에 장문 보고서가 없으면(지난 보고서가 떨어졌거나 꺼져 있었으면)
     * 보고서도 이번 작업에서 새로 쓴다. 보고서는 새로 채점할 때처럼 작가와 나란히 쓰고, 결과를 옮겨 적을 때 보고서 대기 표시를 남긴다.
     * 옮겨 적기 전에 끝난 몫은 옮겨 적은 평가 ID가 정해질 때까지([reused]) 기다렸다가 반영한다.
     */
    private fun reuseSameDigest(job: AnalysisJob, attempt: ScoringAttempt, dossier: DossierDraft?): Boolean {
        val needingRoast = heldJobs.assessmentNeedingRoast(attempt)
        val needingReport = heldJobs.assessmentNeedingReport(attempt)
        val previous = needingRoast ?: needingReport ?: return heldJobs.reuseIfSameDigest(attempt, dossier).handled
        val plan = roasts.prepare(job, previous.scoreHundredths, previous.dimensionScores(), dossier, previous.lowConfidenceDimensions())
        val reportPlanned = needingReport != null && reports.isPlanned(plan)
        val writerReserved = CompletableFuture<Unit>()
        val reused = CompletableFuture<String?>()
        val report = if (reportPlanned) reports.start(plan, dossier, writerReserved, budget::spendingOnReport) { part -> deliverReused(job, reused, part) } else null
        try {
            val freshRoast = needingRoast?.let {
                heldJobs.startRecap(job)
                writeRoast(plan, writerReserved)
            }
            writerReserved.complete(Unit)
            val reuse = heldJobs.reuseIfSameDigest(attempt, dossier, freshRoast, reportPlanned)
            reused.complete(reuse.assessmentId)
            if (report != null) finishReusedReport(job, reuse.assessmentId, report)
            return reuse.handled
        } finally {
            reused.complete(null)
        }
    }

    /** 옮겨 적은 평가 ID([reused])가 정해지면 끝난 보고서 몫 [part]를 반영한다. 옮겨 적지 않았으면(리스 잃음, 시즌 마감, 실패) 버린다. */
    private fun deliverReused(job: AnalysisJob, reused: Future<String?>, part: ReportPart) {
        reused.get()?.let { assessmentId -> heldJobs.finishReportPart(job, assessmentId, part) }
    }

    /** 재사용으로 옮겨 적은 평가 [assessmentId]에 새로 쓰는 장문 보고서 [report]를 기다려 마친다. 옮겨 적지 않았으면(리스 잃음, 시즌 마감) 보고서를 멈춘다. */
    private fun finishReusedReport(job: AnalysisJob, assessmentId: String?, report: Future<*>) {
        if (assessmentId == null) {
            report.cancel(true)
            return
        }
        reports.await(report, job.id)
        heldJobs.finishReport(job, assessmentId)
    }

    /** 준비물 [plan]으로 팩폭 작가를 부른다. 작가가 비용을 예약하는 순간(또는 예약 없이 끝나면) [writerReserved]로 장문 보고서에 알린다. */
    private fun writeRoast(plan: RoastPlan, writerReserved: CompletableFuture<Unit>): RoastDraft = try {
        roasts.write(plan) { estimate, calls ->
            budget.spendingOnRoast(estimate) { record ->
                writerReserved.complete(Unit)
                calls(record)
            }
        }
    } finally {
        writerReserved.complete(Unit)
    }

    /**
     * 어림 비용을 예약한 채 AI에 묻고, 받은 답으로 평가할 결과를 만든다. 받은 답 때문에 실패하면 채점 입력 해시와
     * 과금 여부를 아는 이 자리에서 작업을 먼저 정리한 뒤 예외를 다시 던진다.
     */
    private fun score(attempt: ScoringAttempt): ScoredAssessment {
        val answers = budget.spendingOnScore(scoring.estimateUsage(attempt)) { record -> scoring.ask(attempt, record) }
        try {
            return scoring.assess(attempt, answers)
        } catch (exception: SantaCutException) {
            heldJobs.settle(attempt.job, ScoringFailure.of(exception), attempt.digestHash, answers.isBilled())
            throw exception
        }
    }

    /** 리스를 아직 쥔 작업을 실패 종류대로 정리하고, 작업자를 멈출지는 비용 가드가 정한다. */
    private fun settle(job: AnalysisJob, failure: ScoringFailure, reason: String) {
        logger.warn("분석 작업 {} 실패: {}", job.id, reason)
        heldJobs.settle(job, failure)
        budget.recordFailure(failure)
    }

    companion object {
        /** `santacut.ai.poll-delay-ms`가 없을 때 작업자가 다음 작업을 찾기 전 쉬는 시간(밀리초). 제출 뒤 채점 시작까지 평균 0.5초를 기다린다. 빈 폴링은 만료 정리(조회 두 번)와 다음 작업 찾기(조회 한 번)를 짧은 트랜잭션으로 한다. */
        private const val DEFAULT_POLL_DELAY_MS = 1000L
    }
}
