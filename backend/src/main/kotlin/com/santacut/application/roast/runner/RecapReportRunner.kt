package com.santacut.application.roast.runner

import com.santacut.application.global.Runner
import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.global.exception.SantaCutException
import com.santacut.domain.prompt.model.PromptName
import com.santacut.domain.prompt.service.PromptService
import com.santacut.domain.roast.model.RoastPlan
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.service.RecapReportService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.DisposableBean
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * 리캡 장문 보고서 호출을 팩폭 작가와 나란히 돌리는 실행기. [start]가 가상 스레드에서 보고서를 쓰기 시작하고, 작가를 기다린 채점 스레드가 [await]로 결과를 받는다.
 * 무슨 이유로 실패하든(꺼짐, 프롬프트 없음, 예산 막힘, 제공자 오류, 검증 탈락, 시간 초과) 예외를 내지 않고 보고서 없음(null)을 돌려준다. 카드는 그대로 보인다.
 * AI 비용 예약은 호출하는 쪽이 넘긴 spending(작가와 같은 비용 가드 함수)으로 한다. 로그에는 작업 ID, 걸린 시간, 실패 종류만 남긴다.
 */
@Runner
class RecapReportRunner(
    private val recapReportService: RecapReportService,
    private val promptService: PromptService,
) : DisposableBean {
    private val logger = LoggerFactory.getLogger(RecapReportRunner::class.java)
    private val executor = Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name(THREAD_PREFIX, 0).factory())

    /** 작가 준비물 [plan]으로 보고서를 부를지. 작가 입력이 있고 보고서 호출이 켜져 있어야 한다. 참이면 리캡 조회가 보고서까지 기다린다. */
    fun isPlanned(plan: RoastPlan): Boolean = plan.brief != null && recapReportService.isEnabled()

    /** 보고서 쓰기를 따로 시작한다. 부르지 않으면([isPlanned] 거짓) 바로 끝난 빈 결과다. 조서 [dossier]는 덧붙는 사실의 재료다. */
    fun start(plan: RoastPlan, dossier: DossierDraft?, spending: (ModelUsage, ((ModelUsage) -> Unit) -> RoastReport?) -> RoastReport?): Future<RoastReport?> {
        if (!isPlanned(plan)) return CompletableFuture.completedFuture(null)
        return executor.submit<RoastReport?> { write(plan, dossier, spending) }
    }

    /** [start]로 시작한 보고서를 [MAX_WAIT]까지 기다린다. 시간이 지나면 멈추고 null이다. */
    fun await(call: Future<RoastReport?>, jobId: String): RoastReport? = try {
        call.get(MAX_WAIT.toMillis(), TimeUnit.MILLISECONDS)
    } catch (exception: TimeoutException) {
        call.cancel(true)
        logger.warn("분석 작업 {} 장문 보고서가 {}초 안에 끝나지 않아 보고서 없이 둔다", jobId, MAX_WAIT.toSeconds())
        null
    } catch (exception: ExecutionException) {
        logger.warn("분석 작업 {} 장문 보고서 실행 실패: {}", jobId, exception.cause?.javaClass?.simpleName)
        null
    }

    private fun write(plan: RoastPlan, dossier: DossierDraft?, spending: (ModelUsage, ((ModelUsage) -> Unit) -> RoastReport?) -> RoastReport?): RoastReport? {
        val brief = plan.brief ?: return null
        return try {
            val started = System.nanoTime()
            val prompt = promptService.latest(PromptName.RECAP_REPORT)
            val input = recapReportService.input(brief, dossier)
            spending(recapReportService.estimateUsage(input, prompt)) { record -> recapReportService.ask(input, brief, prompt, plan.jobId, record) }.also {
                logger.info("분석 작업 {} 장문 보고서 단계 {}ms", plan.jobId, Duration.ofNanos(System.nanoTime() - started).toMillis())
            }
        } catch (exception: Exception) {
            logger.warn("분석 작업 {} 장문 보고서 실패, 보고서 없이 둔다: {}", plan.jobId, (exception as? SantaCutException)?.logReason() ?: exception.javaClass.simpleName)
            null
        }
    }

    override fun destroy() = executor.shutdownNow().let { }

    companion object {
        private const val THREAD_PREFIX = "recap-report-"

        /** 보고서를 기다리는 최대 시간. 호출 하나의 시간 상한(작가 호출 상한, 기본 90초)에 여유를 더했다. */
        private val MAX_WAIT: Duration = Duration.ofMinutes(3)
    }
}
