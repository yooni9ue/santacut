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
 * 전체를 한 번 더 부르고([maxAttempts]), 그래도 안 되면 보고서 없이 둔다. 고쳐 쓰기 호출은 하지 않는다. 로그에는 길이·절·인용 수와 떨어진 사유만 남기고 문장·원문은 남기지 않는다.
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

    /** 호출 전 비용 확인에 쓰는 어림 사용량(호출 한 번). */
    fun estimateUsage(input: RecapReportInput, prompt: Prompt): ModelUsage = roastClient.estimateReportUsage(prompt.content, objectMapper.writeValueAsString(input))

    /**
     * [prompt] 판으로 보고서를 한 번 쓰게 하고 검증을 통과한 보고서를 돌려준다. 실패하거나 떨어지면 null이다. 사용량은 [recordUsage]에 넘긴다.
     * 인용과 상대 이름 검사는 작가 입력 [brief]에 기댄다. [attempt]는 로그에 남길 시도 번호(1부터)다.
     */
    fun ask(input: RecapReportInput, brief: RoastBrief, prompt: Prompt, jobId: String, attempt: Int = 1, recordUsage: (ModelUsage) -> Unit): RoastReport? {
        val userText = objectMapper.writeValueAsString(input)
        val answer = roastClient.report(prompt.content, userText)
        recordUsage(answer.usage)
        val text = answer.text ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 시도 {} 호출 실패(끝 사유 {})", jobId, attempt, answer.usage.finishReason) }
        val parsed = parse(text) ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 시도 {} 응답을 읽지 못함(끝 사유 {})", jobId, attempt, answer.usage.finishReason) }
        val grounds = ReportGrounds(brief::reportQuoteOf, { sentence -> brief.partnerNameIn(sentence, catalog.rules) }, ReportGrounds.numbersIn(userText), brief::partnerCopyIn)
        val check = parsed.review(grounds)
        val report = check.report ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 시도 {} 떨어짐: {}", jobId, attempt, check.reason) }
        logger.info(
            "분석 작업 {} 장문 보고서(시도 {}): 프롬프트 {}판, {}자, 절 {}개, 인용 {}개, 뺀 문장 {}개, 출력 토큰 {}, 생각 토큰 {}",
            jobId, attempt, prompt.version, report.length(), report.sections.size, report.sections.sumOf { section -> section.quotes.size }, check.dropped,
            answer.usage.outputTokens, answer.usage.thoughtTokens,
        )
        return report
    }

    /**
     * [assessmentId] 평가가 기다리던 보고서 결과 [report]를 반영한다(null이면 보고서 없이 대기만 끝낸다, [com.santacut.domain.roast.model.Roast.completeReport]).
     * 반영했으면 참이고, 결과가 없거나 보고서를 기다리지 않았으면 거짓이다.
     */
    fun complete(assessmentId: String, report: RoastReport?): Boolean =
        roastRepository.findByAssessmentId(assessmentId)?.completeReport(report?.toJson(objectMapper)) == true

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
