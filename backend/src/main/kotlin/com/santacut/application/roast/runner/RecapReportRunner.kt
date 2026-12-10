package com.santacut.application.roast.runner

import com.santacut.application.global.Runner
import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.global.exception.ErrorCode
import com.santacut.domain.global.exception.SantaCutException
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.prompt.model.PromptName
import com.santacut.domain.prompt.service.PromptService
import com.santacut.domain.roast.model.RecapReportInput
import com.santacut.domain.roast.model.ReportDraft
import com.santacut.domain.roast.model.ReportPart
import com.santacut.domain.roast.model.ReportPolishWindow
import com.santacut.domain.roast.model.ReportSectionGroup
import com.santacut.domain.roast.model.Roast
import com.santacut.domain.roast.model.RoastBrief
import com.santacut.domain.roast.model.RoastPlan
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.service.RecapReportService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.DisposableBean
import java.time.Duration
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * 리캡 장문 보고서 호출을 팩폭 작가와 나란히 돌리는 실행기. [start]가 가상 스레드에서 보고서를 쓰기 시작하고, 끝난 몫([ReportPart])을 받는 쪽(deliver)에 바로 넘긴다.
 * 작가를 기다린 채점 스레드는 [await]로 모든 몫이 끝나길 기다린다.
 *
 * 나눠 쓰기가 켜져 있으면([RecapReportService.isParallel]) 묶음([RecapReportService.groups], 기본은 절마다 하나라 여섯 묶음)을 같은 입력(쓸 절만 다르다)으로
 * 동시에 부르고, 묶음마다 따로 쓰기 → 검증(떨어지면 그 묶음만 다시 부른다) → 윤문 → 넘기기를 한다. 판결 절을 쓰는 묶음이 끝내 실패하면 남은 묶음을 멈춘다(보고서 없이 끝난다).
 * 꺼져 있으면 예전처럼 보고서 전체를 한 번 쓰고 묶음 없는 몫 하나로 넘긴다.
 *
 * 첫 호출이 실패하거나(제공자 오류, 응답 읽지 못함) 검증에 떨어지면 같은 입력으로 한 번 더 부른다(많아야 [RecapReportService.maxAttempts]번).
 * 다시 부를 때도 비용을 따로 예약하고, 시작부터 걸린 시간에 앞 시도 시간을 더해도 리캡 대기([Roast.RECAP_WAIT]) 안일 때만 부른다. 예산 막힘은 다시 부르지 않는다.
 * 통과한 몫 가운데 윤문할 몫(기본은 검증이 문장을 뺀 몫)만 윤문 호출로 한 번 더 다듬는다([polishOrKeep]). 남은 시간([ReportPolishWindow])이 모자라면 건너뛰고,
 * 윤문이 실패하거나 떨어지거나 남은 시간 안에 끝나지 않으면 원본을 쓴다.
 * 무슨 이유로 실패하든(꺼짐, 재료 부족, 프롬프트 없음, 예산 막힘, 제공자 오류, 검증 탈락, 시간 초과, 끊김) 예외를 내지 않고 그 몫을 보고서 없음(null)으로 넘기거나 넘기지 않는다.
 * AI 비용 예약은 호출하는 쪽이 넘긴 spending(보고서 여유 예산을 따지는 비용 가드 함수)으로 호출마다 하고, 카드 작가가 먼저 예약할 때까지([start]의 writerReserved) 기다린 뒤 한다.
 * 보고서가 채점·카드 작가 몫의 예산을 먼저 차지하지 않게 하려는 것이다. 로그에는 작업 ID, 묶음, 시도 번호, 걸린 시간, 실패 종류만 남긴다.
 */
@Runner
class RecapReportRunner(
    private val recapReportService: RecapReportService,
    private val promptService: PromptService,
) : DisposableBean {
    private val logger = LoggerFactory.getLogger(RecapReportRunner::class.java)
    private val executor = Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name(THREAD_PREFIX, 0).factory())

    /**
     * 작가 준비물 [plan]으로 보고서를 부를지. 작가 입력이 있고, 보고서 호출이 켜져 있고, 재료([com.santacut.domain.roast.model.RoastBrief.hasReportMaterial])가 있어야 한다.
     * 참이면 리캡 조회가 보고서까지 다시 조회하게 한다.
     */
    fun isPlanned(plan: RoastPlan): Boolean = plan.brief?.hasReportMaterial() == true && recapReportService.isEnabled()

    /**
     * 보고서 쓰기를 따로 시작한다. 부르지 않으면([isPlanned] 거짓) 바로 끝난 빈 결과다. 조서 [dossier]는 덧붙는 사실의 재료다.
     * 비용 예약은 카드 작가가 먼저 예약했거나 끝났다는 신호 [writerReserved]가 온 뒤에 한다(늦어도 [MAX_WAIT]까지 기다린다).
     * 끝난 몫은 끝나는 대로 [deliver]에 넘긴다(보고서를 쓰는 가상 스레드에서 부른다). 돌려준 결과는 모든 몫이 끝나면 끝난다.
     */
    fun start(
        plan: RoastPlan,
        dossier: DossierDraft?,
        writerReserved: Future<*>,
        spending: (ModelUsage, ((ModelUsage) -> Unit) -> ReportDraft?) -> ReportDraft?,
        deliver: (ReportPart) -> Unit,
    ): Future<*> {
        if (!isPlanned(plan)) return CompletableFuture.completedFuture(Unit)
        val submitted = System.nanoTime()
        return executor.submit { write(plan, dossier, writerReserved, Spender(spending, deliver, submitted)) }
    }

    /** [start]로 시작한 보고서를 [MAX_WAIT]까지 기다린다. 시간이 지나거나 끊기면 남은 묶음을 멈춘다(끊긴 스레드의 인터럽트 표시는 되살린다). */
    fun await(call: Future<*>, jobId: String) {
        try {
            call.get(MAX_WAIT.toMillis(), TimeUnit.MILLISECONDS)
        } catch (exception: TimeoutException) {
            call.cancel(true)
            logger.warn("분석 작업 {} 장문 보고서가 {}초 안에 끝나지 않아 남은 묶음 없이 둔다", jobId, MAX_WAIT.toSeconds())
        } catch (exception: ExecutionException) {
            logger.warn("분석 작업 {} 장문 보고서 실행 실패: {}", jobId, exception.cause?.javaClass?.simpleName)
        } catch (exception: CancellationException) {
            logger.warn("분석 작업 {} 장문 보고서가 취소됐다", jobId)
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            call.cancel(true)
            logger.warn("분석 작업 {} 장문 보고서를 기다리다 끊겼다", jobId)
        }
    }

    private fun write(plan: RoastPlan, dossier: DossierDraft?, writerReserved: Future<*>, spender: Spender) {
        val brief = plan.brief ?: return
        try {
            val prompt = promptService.latest(PromptName.RECAP_REPORT)
            val writing = Writing(plan.jobId, brief, recapReportService.input(brief, dossier, plan.lowConfidence), prompt, spender)
            waitForWriter(writerReserved)
            if (recapReportService.isParallel()) writeGroups(writing) else spender.deliver(ReportPart(null, writePart(writing, null)))
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            logger.warn("분석 작업 {} 장문 보고서가 끊겨 보고서 없이 둔다", plan.jobId)
        } catch (exception: Exception) {
            logger.warn("분석 작업 {} 장문 보고서 실패, 보고서 없이 둔다: {}", plan.jobId, (exception as? SantaCutException)?.logReason() ?: exception.javaClass.simpleName)
        }
    }

    /**
     * 묶음들을 동시에 쓰고 끝나는 대로 넘긴다. 판결 절을 쓰는 묶음이 실패하면(보고서가 보이지 않으므로) 남은 묶음을 멈춘다.
     * 이 스레드가 끊기면(기다림 시간 초과) 모든 묶음을 멈춘다.
     */
    private fun writeGroups(writing: Writing) {
        val calls = recapReportService.groups().associateWith { group ->
            executor.submit<RoastReport?> { writePart(writing, group).also { report -> writing.spender.deliver(ReportPart(group, report)) } }
        }
        try {
            if (outcomeOf(calls.getValue(calls.keys.single(ReportSectionGroup::writesHead))) == null) calls.values.forEach { call -> call.cancel(true) }
            calls.values.forEach(::outcomeOf)
        } catch (exception: InterruptedException) {
            calls.values.forEach { call -> call.cancel(true) }
            throw exception
        }
    }

    /** 묶음 호출 [call]의 결과. 실패했거나 멈췄으면 null이다. */
    private fun outcomeOf(call: Future<RoastReport?>): RoastReport? = try {
        call.get()
    } catch (exception: ExecutionException) {
        null
    } catch (exception: CancellationException) {
        null
    }

    /**
     * 묶음 [group](null이면 전체) 한 몫을 쓴다. 떨어지거나 실패하면 리캡 대기 안에서 다시 부르고, 통과하면 윤문한다. 끝내 못 쓰면 null이다.
     */
    private fun writePart(writing: Writing, group: ReportSectionGroup?): RoastReport? {
        val label = group?.name ?: WHOLE
        try {
            val input = recapReportService.inputFor(writing.input, group)
            val estimate = recapReportService.estimateUsage(input, writing.prompt, group)
            val maxAttempts = recapReportService.maxAttempts()
            for (attempt in 1..maxAttempts) {
                val attemptStarted = System.nanoTime()
                val draft = attemptOnce(writing.jobId, label, attempt) {
                    writing.spender.spend(estimate) { record -> recapReportService.ask(input, writing.brief, writing.prompt, writing.jobId, attempt, group, record) }
                }
                val attemptTook = Duration.ofNanos(System.nanoTime() - attemptStarted)
                val elapsed = writing.spender.elapsed()
                logger.info("분석 작업 {} 장문 보고서 {} 시도 {} 단계 {}ms(누적 {}ms)", writing.jobId, label, attempt, attemptTook.toMillis(), elapsed.toMillis())
                if (draft != null) return polishOrKeep(Polishing(writing, input, group, draft), attemptTook)
                if (Thread.currentThread().isInterrupted) break
                if (attempt < maxAttempts && elapsed.plus(attemptTook) > RETRY_DEADLINE) {
                    logger.warn("분석 작업 {} 장문 보고서 {} 다시 부를 시간이 모자라 그 몫 없이 둔다(누적 {}ms)", writing.jobId, label, elapsed.toMillis())
                    break
                }
            }
        } catch (exception: Exception) {
            if (exception is InterruptedException) Thread.currentThread().interrupt()
            logger.warn("분석 작업 {} 장문 보고서 {} 실패, 그 몫 없이 둔다: {}", writing.jobId, label, (exception as? SantaCutException)?.logReason() ?: exception.javaClass.simpleName)
        }
        return null
    }

    /**
     * 보고서 호출 한 번. 제공자 오류 같은 예외는 시도 번호와 실패 종류만 남기고 null로 돌려 다시 부를 수 있게 한다.
     * 예산 막힘([ErrorCode.AI_BUDGET_EXCEEDED])은 다시 불러도 막히므로 그대로 던져 멈춘다.
     */
    private fun attemptOnce(jobId: String, label: String, attempt: Int, call: () -> ReportDraft?): ReportDraft? = try {
        call()
    } catch (exception: SantaCutException) {
        if (exception.errorCode == ErrorCode.AI_BUDGET_EXCEEDED) throw exception
        logger.warn("분석 작업 {} 장문 보고서 {} 시도 {} 실패: {}", jobId, label, attempt, exception.logReason())
        null
    } catch (exception: RuntimeException) {
        logger.warn("분석 작업 {} 장문 보고서 {} 시도 {} 실패: {}", jobId, label, attempt, exception.javaClass.simpleName)
        null
    }

    /**
     * 검증을 통과한 몫을 윤문 호출로 한 번 다듬는다. 윤문이 꺼졌거나 그 몫이 윤문할 몫이 아니면([RecapReportService.needsPolish], 기본은 검증이 문장을 뺀 몫만),
     * 또는 리캡 대기 안에 남은 시간이 모자라면 건너뛴다. 비용 예약은 보고서 호출과 같은 spending으로 한다.
     * 윤문은 남은 시간과 윤문 상한([RecapReportService.polishTimeout]) 중 짧은 쪽까지만 기다리고, 무슨 이유로든 윤문본이 없으면 원본을 쓴다.
     */
    private fun polishOrKeep(polishing: Polishing, reportTook: Duration): RoastReport {
        val original = polishing.draft.report
        if (!recapReportService.needsPolish(polishing.draft)) return original
        val writing = polishing.writing
        val label = polishing.group?.name ?: WHOLE
        val window = ReportPolishWindow.of(writing.spender.elapsed(), reportTook)?.coerceAtMost(recapReportService.polishTimeout())
            ?: return original.also { logger.info("분석 작업 {} 장문 보고서 {} 윤문을 시간이 모자라 건너뛴다(보고서 호출 {}ms)", writing.jobId, label, reportTook.toMillis()) }
        val started = System.nanoTime()
        val polished = awaitPolish(writing.jobId, window) {
            val prompt = promptService.latest(PromptName.RECAP_REPORT_POLISH)
            writing.spender.spend(recapReportService.estimatePolishUsage(polishing.draft, prompt, polishing.group)) { record ->
                recapReportService.polish(polishing.draft, polishing.input, writing.brief, prompt, writing.jobId, polishing.group, record)
            }
        }
        val outcome = if (polished == null) "원본 유지" else "반영"
        logger.info(
            "분석 작업 {} 장문 보고서 {} 윤문 {}: {}ms(기다릴 수 있던 시간 {}ms)", writing.jobId, label, outcome, Duration.ofNanos(System.nanoTime() - started).toMillis(), window.toMillis(),
        )
        return polished?.report ?: original
    }

    /** 윤문 호출 [polish]를 따로 돌려 [window]까지 기다린다. 시간이 지나면 멈추고, 실패하거나 끊기면 null이다(끊긴 스레드의 인터럽트 표시는 되살린다). */
    private fun awaitPolish(jobId: String, window: Duration, polish: () -> ReportDraft?): ReportDraft? {
        val call = executor.submit<ReportDraft?>(polish)
        return try {
            call.get(window.toMillis(), TimeUnit.MILLISECONDS)
        } catch (exception: TimeoutException) {
            call.cancel(true)
            null.also { logger.warn("분석 작업 {} 장문 보고서 윤문이 {}ms 안에 끝나지 않아 원본을 쓴다", jobId, window.toMillis()) }
        } catch (exception: ExecutionException) {
            val reason = (exception.cause as? SantaCutException)?.logReason() ?: exception.cause?.javaClass?.simpleName
            null.also { logger.warn("분석 작업 {} 장문 보고서 윤문 실패, 원본을 쓴다: {}", jobId, reason) }
        } catch (exception: CancellationException) {
            null
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            call.cancel(true)
            null
        }
    }

    /** 카드 작가가 먼저 예약할 때까지 기다린다. 신호가 [MAX_WAIT] 안에 오지 않거나 작가 쪽이 실패해도 보고서는 이어 간다(예약 순서만 늦출 뿐이다). */
    private fun waitForWriter(writerReserved: Future<*>) {
        try {
            writerReserved.get(MAX_WAIT.toMillis(), TimeUnit.MILLISECONDS)
        } catch (exception: TimeoutException) {
            return
        } catch (exception: ExecutionException) {
            return
        } catch (exception: CancellationException) {
            return
        }
    }

    /** 비용 예약 함수, 끝난 몫을 받는 함수, 실행기 시작 시각(나노초). 다시 부르기와 윤문의 시간 상한은 이 시각부터 센다. */
    private class Spender(
        private val spending: (ModelUsage, ((ModelUsage) -> Unit) -> ReportDraft?) -> ReportDraft?,
        val deliver: (ReportPart) -> Unit,
        private val submitted: Long,
    ) {
        fun spend(estimate: ModelUsage, calls: ((ModelUsage) -> Unit) -> ReportDraft?): ReportDraft? = spending(estimate, calls)

        fun elapsed(): Duration = Duration.ofNanos(System.nanoTime() - submitted)
    }

    /** 보고서 몫 하나를 쓰는 데 필요한 재료: 작업 ID, 작가 입력, 보고서 입력(쓸 절은 묶음마다 정한다), 보고서 프롬프트, 비용 예약. */
    private class Writing(val jobId: String, val brief: RoastBrief, val input: RecapReportInput, val prompt: Prompt, val spender: Spender)

    /** 윤문 호출 한 번에 필요한 재료: 쓰는 재료, 그 몫의 보고서 입력, 묶음(전체면 null), 검증을 통과한 몫. */
    private class Polishing(val writing: Writing, val input: RecapReportInput, val group: ReportSectionGroup?, val draft: ReportDraft)

    override fun destroy() = executor.shutdownNow().let { }

    companion object {
        private const val THREAD_PREFIX = "recap-report-"

        /** 로그에 적는 한 번에 쓴 보고서 이름. */
        private const val WHOLE = "전체"

        /** 보고서를 기다리는 최대 시간. 호출 하나의 시간 상한(작가 호출 상한, 기본 90초)에 여유를 더했다. */
        private val MAX_WAIT: Duration = Duration.ofMinutes(3)

        /** 다시 부를지 정하는 시간 상한. 시작부터 지금까지 걸린 시간에 앞 시도 시간을 한 번 더 더해도 리캡 보고서 대기([Roast.RECAP_WAIT])를 넘지 않아야 부른다. */
        private val RETRY_DEADLINE: Duration = Roast.RECAP_WAIT
    }
}
