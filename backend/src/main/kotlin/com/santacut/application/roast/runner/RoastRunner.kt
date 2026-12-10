package com.santacut.application.roast.runner

import com.santacut.application.global.Runner
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.global.exception.SantaCutException
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.prompt.model.PromptName
import com.santacut.domain.prompt.service.PromptService
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.model.RoastPlan
import com.santacut.domain.roast.model.RoastSheet
import com.santacut.domain.roast.service.RoastService
import org.slf4j.LoggerFactory
import java.time.Duration

/**
 * 채점과 독립된 「팩폭 산타」 작가 호출을 감싸는 실행기. 무슨 이유로 실패하든(작가 꺼짐, 프롬프트 없음, 예산 막힘, 제공자 오류, 예외)
 * 예외를 밖으로 내지 않고 서버 대체 문장으로 채운 결과를 돌려준다. 채점 결과 저장과 작업 성공을 막지 않으려는 것이다.
 *
 * AI 비용 예약은 호출하는 쪽이 넘긴 [write]의 spending(채점과 같은 비용 가드 실행기의 함수)으로 한다. 다른 실행기를 주입받지 않기 위해서다.
 * 로그에는 작업 ID와 실패 종류, 작가 단계·입력 조립에 걸린 시간만 남긴다.
 */
@Runner
class RoastRunner(
    private val roastService: RoastService,
    private val promptService: PromptService,
) {
    private val logger = LoggerFactory.getLogger(RoastRunner::class.java)

    /**
     * 작업 [job]의 총점 [hundredths]와 항목 점수 [dimensions], 미리 만든 조서 [dossier]로 팩폭 문장을 쓴다([prepare] 뒤 [write]). 작업 페이로드를 읽으므로 작업 성공 전에 부른다.
     */
    fun write(
        job: AnalysisJob,
        hundredths: Int,
        dimensions: ScoreComponents,
        dossier: DossierDraft?,
        spending: (ModelUsage, ((ModelUsage) -> Unit) -> RoastSheet) -> RoastSheet,
    ): RoastDraft = write(prepare(job, hundredths, dimensions, dossier), spending)

    /**
     * 작가 호출 준비물([RoastPlan])을 만든다: 서버 대체 문장 결과와, 작가가 켜져 있으면 작업 페이로드로 조립한 작가 입력. 근거 부족 항목 [lowConfidence]는 보고서 입력에 표시한다.
     * 작업 성공이 페이로드를 지우므로 그 전에 부른다. 입력 조립에 실패하면 작가 입력 없이 대체 문장만 쓴다.
     */
    fun prepare(
        job: AnalysisJob,
        hundredths: Int,
        dimensions: ScoreComponents,
        dossier: DossierDraft?,
        lowConfidence: LowConfidenceDimensions = LowConfidenceDimensions.NONE,
    ): RoastPlan {
        val seed = roastService.seedOf(job.userId, job.createdAt)
        val fallback = fallback(job, hundredths, dimensions, dossier, seed)
        if (!roastService.isEnabled()) return RoastPlan(job.id, fallback, null, lowConfidence)
        return try {
            val started = System.nanoTime()
            val brief = roastService.brief(job, hundredths, dimensions, dossier, seed)
            logger.info("분석 작업 {} 팩폭 입력 조립 {}ms", job.id, Duration.ofNanos(System.nanoTime() - started).toMillis())
            RoastPlan(job.id, fallback, brief, lowConfidence)
        } catch (exception: Exception) {
            logger.warn("분석 작업 {} 팩폭 입력을 조립하지 못해 대체 문장으로 채운다: {}", job.id, reasonOf(exception))
            RoastPlan(job.id, fallback, null, lowConfidence)
        }
    }

    /**
     * 준비물 [plan]으로 작가를 부른다. 작가 입력이 없거나 실패하면 대체 문장 결과다. 작업 페이로드를 읽지 않으므로 작업을 끝낸 뒤에도 부를 수 있다.
     * [spending]은 어림 사용량을 예약한 채 작가 호출(호출마다 사용량을 기록하는 함수를 받는다)을 돌리고 예약을 푼다.
     */
    fun write(plan: RoastPlan, spending: (ModelUsage, ((ModelUsage) -> Unit) -> RoastSheet) -> RoastSheet): RoastDraft {
        val brief = plan.brief ?: return plan.fallback
        return try {
            val prompt = promptService.latest(PromptName.ROAST)
            val editor = editorPrompt(plan.jobId)
            val started = System.nanoTime()
            val sheet = spending(roastService.estimateUsage(brief, prompt)) { record -> roastService.ask(brief, prompt, editor, plan.jobId, record) }
            roastService.draft(brief, sheet, prompt).also {
                logger.info("분석 작업 {} 팩폭 작가 단계 {}ms", plan.jobId, Duration.ofNanos(System.nanoTime() - started).toMillis())
            }
        } catch (exception: Exception) {
            logger.warn("분석 작업 {} 팩폭 작가 실패, 대체 문장으로 채운다: {}", plan.jobId, reasonOf(exception))
            plan.fallback
        }
    }

    private fun reasonOf(exception: Exception): String = (exception as? SantaCutException)?.logReason() ?: exception.javaClass.simpleName

    /**
     * 편집 프롬프트(작가 프롬프트 17판과 함께 쓰는 roast-editor). 편집이 꺼져 있으면 읽지 않고 null이다. 읽다 실패해도(프롬프트 없음, DB 오류) null이고,
     * 작가는 편집 없이 첫 응답 후보를 서버 규칙으로만 고른다. 편집 프롬프트 때문에 작가 전체가 대체 문장으로 넘어가지 않게 한다.
     */
    private fun editorPrompt(jobId: String): Prompt? {
        if (!roastService.isEditorEnabled()) return null
        return try {
            promptService.latest(PromptName.ROAST_EDITOR)
        } catch (exception: Exception) {
            logger.warn("분석 작업 {} 편집 프롬프트를 읽지 못해 편집 없이 쓴다: {}", jobId, reasonOf(exception))
            null
        }
    }

    /** 대체 문장만으로 만든 결과. 조서 집계로 만들다 실패하면 집계 없이 다시 만들어, 채점 결과 저장을 막지 않는다. */
    private fun fallback(job: AnalysisJob, hundredths: Int, dimensions: ScoreComponents, dossier: DossierDraft?, seed: Int): RoastDraft =
        try {
            roastService.fallbackDraft(hundredths, dimensions, dossier, seed)
        } catch (exception: RuntimeException) {
            logger.warn("분석 작업 {} 조서 집계로 대체 문장을 만들지 못해 집계 없이 만든다: {}", job.id, exception.javaClass.simpleName)
            roastService.fallbackDraft(hundredths, dimensions, null, seed)
        }
}
