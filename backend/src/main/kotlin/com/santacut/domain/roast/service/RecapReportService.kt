package com.santacut.domain.roast.service

import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.roast.model.RecapReportInput
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatCopy
import com.santacut.domain.roast.model.ReportAnswer
import com.santacut.domain.roast.model.ReportDraft
import com.santacut.domain.roast.model.ReportGrounds
import com.santacut.domain.roast.model.RoastBrief
import com.santacut.domain.roast.model.RoastCatalog
import com.santacut.domain.roast.model.RoastReport
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper

/**
 * 리캡 장문 보고서 쓰기와 반영. 채점 뒤 팩폭 작가와 나란히 한 번 부르고(recap-report 프롬프트), 응답은 도메인 모델([ReportAnswer])이 검증한다.
 * 입력은 팩폭 작가와 같은 가린 재료([RoastBrief.reportInput])에 항목 점수와 덱이 싣지 못한 덧붙는 사실을 더한 것이다. 떨어지거나 실패하면 실행기가 같은 입력으로
 * 전체를 한 번 더 부르고([maxAttempts]), 그래도 안 되면 보고서 없이 둔다. 고쳐 쓰기 호출은 하지 않는다. 통과한 보고서는 윤문 호출([polish], recap-report-polish 프롬프트)로
 * 문장만 한 번 더 다듬을 수 있고, 윤문본도 같은 검증을 통과해야 쓴다. 로그에는 길이·절·인용 수와 떨어진 사유만 남기고 문장·원문은 남기지 않는다.
 */
@Service
class RecapReportService(
    private val roastRepository: RoastRepository,
    private val roastClient: RoastClient,
    private val catalog: RoastCatalog,
    private val dossierCatalog: DossierCatalog,
    private val statCopy: RecapStatCopy,
    private val objectMapper: ObjectMapper,
    private val properties: RoastModelProperties,
) {
    private val logger = LoggerFactory.getLogger(RecapReportService::class.java)

    /** 보고서 호출이 켜져 있고([RoastModelProperties.reportEnabled]) 작가 모델이 설정돼 있는지. */
    fun isEnabled(): Boolean = properties.reportEnabled && roastClient.isEnabled()

    /** 작가 입력 [brief]와 조서 [dossier]로 보고서 입력을 만든다. 덧붙는 사실은 덱의 보조 사실과 덧붙는 사실을 `이름 값`으로 적은 것이다. */
    fun input(brief: RoastBrief, dossier: DossierDraft?): RecapReportInput = brief.reportInput(extraFactsOf(dossier))

    /** 보고서 호출을 많아야 몇 번 하는지([RoastModelProperties.reportMaxAttempts]). 둘째 호출부터는 앞 호출이 떨어졌을 때만 한다. */
    fun maxAttempts(): Int = properties.reportMaxAttempts

    /** 검증을 통과한 보고서를 윤문 호출로 한 번 더 다듬는지([RoastModelProperties.reportPolishEnabled]). */
    fun isPolishEnabled(): Boolean = properties.reportPolishEnabled

    /** 호출 전 비용 확인에 쓰는 어림 사용량(호출 한 번). */
    fun estimateUsage(input: RecapReportInput, prompt: Prompt): ModelUsage = roastClient.estimateReportUsage(prompt.content, objectMapper.writeValueAsString(input))

    /**
     * [prompt] 판으로 보고서를 한 번 쓰게 하고 검증을 통과한 보고서를 작가 응답과 함께 돌려준다. 실패하거나 떨어지면 null이다. 사용량은 [recordUsage]에 넘긴다.
     * 인용과 상대 이름 검사는 작가 입력 [brief]에 기댄다. [attempt]는 로그에 남길 시도 번호(1부터)다.
     */
    fun ask(input: RecapReportInput, brief: RoastBrief, prompt: Prompt, jobId: String, attempt: Int = 1, recordUsage: (ModelUsage) -> Unit): ReportDraft? {
        val userText = objectMapper.writeValueAsString(input)
        val answer = roastClient.report(prompt.content, userText)
        recordUsage(answer.usage)
        val text = answer.text ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 시도 {} 호출 실패(끝 사유 {})", jobId, attempt, answer.usage.finishReason) }
        val parsed = parse(text) ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 시도 {} 응답을 읽지 못함(끝 사유 {})", jobId, attempt, answer.usage.finishReason) }
        val check = parsed.review(groundsOf(brief, userText))
        val report = check.report ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 시도 {} 떨어짐: {}", jobId, attempt, check.reason) }
        logger.info(
            "분석 작업 {} 장문 보고서(시도 {}): 프롬프트 {}판, {}자, 절 {}개, 인용 {}개, 뺀 문장 {}개, 출력 토큰 {}, 생각 토큰 {}",
            jobId, attempt, prompt.version, report.length(), report.sections.size, report.sections.sumOf { section -> section.quotes.size }, check.dropped,
            answer.usage.outputTokens, answer.usage.thoughtTokens,
        )
        return ReportDraft(parsed, report)
    }

    /** 윤문 호출 한 번의 어림 사용량. 출력은 보고서 호출과 같은 어림 출력 토큰 수로 잡는다(윤문본도 보고서만큼 길다). */
    fun estimatePolishUsage(draft: ReportDraft, prompt: Prompt): ModelUsage = roastClient.estimateReportUsage(prompt.content, objectMapper.writeValueAsString(draft.answer))

    /**
     * 검증을 통과한 보고서 [draft]를 [prompt](recap-report-polish) 판으로 한 번 윤문하게 한다. 윤문본이 원본 짜임을 지키고([ReportAnswer.keepsShapeOf])
     * 보고서와 같은 검증을 통과하면 돌려주고, 실패하거나 떨어지면 null이다(호출하는 쪽이 원본을 쓴다). 숫자 검사는 원래 보고서 입력 [input]에 기댄다.
     */
    fun polish(draft: ReportDraft, input: RecapReportInput, brief: RoastBrief, prompt: Prompt, jobId: String, recordUsage: (ModelUsage) -> Unit): ReportDraft? {
        val answer = roastClient.polish(prompt.content, objectMapper.writeValueAsString(draft.answer))
        recordUsage(answer.usage)
        val text = answer.text ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 윤문 호출 실패(끝 사유 {})", jobId, answer.usage.finishReason) }
        val parsed = parse(text) ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 윤문 응답을 읽지 못함(끝 사유 {})", jobId, answer.usage.finishReason) }
        if (!parsed.keepsShapeOf(draft.answer)) return null.also { logger.warn("분석 작업 {} 장문 보고서 윤문 떨어짐: shape", jobId) }
        val check = parsed.review(groundsOf(brief, objectMapper.writeValueAsString(input)))
        val report = check.report ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 윤문 떨어짐: {}", jobId, check.reason) }
        logger.info(
            "분석 작업 {} 장문 보고서 윤문: 프롬프트 {}판, {}자 → {}자, 뺀 문장 {}개, 출력 토큰 {}, 생각 토큰 {}",
            jobId, prompt.version, draft.report.length(), report.length(), check.dropped, answer.usage.outputTokens, answer.usage.thoughtTokens,
        )
        return ReportDraft(parsed, report)
    }

    /**
     * [assessmentId] 평가가 기다리던 보고서 결과 [report]를 반영한다(null이면 보고서 없이 대기만 끝낸다, [com.santacut.domain.roast.model.Roast.completeReport]).
     * 반영했으면 참이고, 결과가 없거나 보고서를 기다리지 않았으면 거짓이다.
     */
    fun complete(assessmentId: String, report: RoastReport?): Boolean =
        roastRepository.findByAssessmentId(assessmentId)?.completeReport(report?.toJson(objectMapper)) == true

    /** 인용 줄·상대 이름·다른 사람 말 검사는 작가 입력 [brief]에, 숫자 검사는 보고서 입력 글 [userText]에 기댄 검증 근거. */
    private fun groundsOf(brief: RoastBrief, userText: String): ReportGrounds =
        ReportGrounds(brief::reportQuoteOf, { sentence -> brief.partnerNameIn(sentence, catalog.rules) }, ReportGrounds.numbersIn(userText), brief::partnerCopyIn)

    private fun parse(text: String): ReportAnswer? = try {
        objectMapper.readValue(text, ReportAnswer::class.java)
    } catch (exception: RuntimeException) {
        null
    }

    private fun extraFactsOf(dossier: DossierDraft?): List<String> {
        val stats = dossier?.let(::statsOf) ?: return emptyList()
        return try {
            val builder = RecapStatBuilder.of(stats, dossierCatalog, statCopy)
            (builder.detailFacts().map { detail -> detail.fact } + builder.extraFacts()).map { fact -> "${fact.label} ${fact.value}" }.distinct()
        } catch (exception: RuntimeException) {
            logger.warn("장문 보고서 입력용 덧붙는 사실을 만들지 못해 빼고 쓴다: {}", exception.javaClass.simpleName)
            emptyList()
        }
    }

    private fun statsOf(dossier: DossierDraft): DossierStats? = try {
        objectMapper.readValue(dossier.statsJson, DossierStats::class.java)
    } catch (exception: RuntimeException) {
        null
    }
}
