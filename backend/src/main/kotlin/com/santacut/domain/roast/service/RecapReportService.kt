package com.santacut.domain.roast.service

import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.roast.model.RecapReportInput
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatCopy
import com.santacut.domain.roast.model.ReportAnswer
import com.santacut.domain.roast.model.ReportCounts
import com.santacut.domain.roast.model.ReportDraft
import com.santacut.domain.roast.model.ReportGrouping
import com.santacut.domain.roast.model.ReportGrounds
import com.santacut.domain.roast.model.ReportPart
import com.santacut.domain.roast.model.ReportSectionGroup
import com.santacut.domain.roast.model.ReportSectionKind
import com.santacut.domain.roast.model.RoastBrief
import com.santacut.domain.roast.model.RoastCatalog
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.model.ScheduleLog
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RecapReportSchema
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import java.time.Clock
import java.time.Duration

/**
 * 리캡 장문 보고서 쓰기와 반영. 채점 뒤 팩폭 작가와 나란히 한 번 부르고(recap-report 프롬프트), 응답은 도메인 모델([ReportAnswer])이 검증한다.
 * 입력은 팩폭 작가와 같은 가린 재료([RoastBrief.reportInput])에 항목 점수와 덱이 싣지 못한 덧붙는 사실을 더한 것이다. 떨어지거나 실패하면 실행기가 같은 입력으로
 * 전체를 한 번 더 부르고([maxAttempts]), 그래도 안 되면 보고서 없이 둔다. 고쳐 쓰기 호출은 하지 않는다. 통과한 보고서는 윤문 호출([polish], recap-report-polish 프롬프트)로
 * 문장만 한 번 더 다듬을 수 있고, 윤문본도 같은 검증을 통과해야 쓴다. 로그에는 길이·절·인용 수와 떨어진 사유만 남기고 문장·원문은 남기지 않는다.
 * 7판부터는 보고서를 묶음([ReportSectionGroup], 나누는 방식은 [groups])으로 나눠 동시에 부를 수 있다([isParallel]). 묶음마다 쓰기·검증·윤문을 따로 하고([ask], [polish]에 묶음을 넘긴다),
 * 끝난 묶음은 [applyPart]로 지금까지 저장한 묶음과 합쳐 저장한다. 묶음을 넘기지 않으면(null) 보고서 전체를 한 번에 다룬다.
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
    private val clock: Clock,
) {
    private val logger = LoggerFactory.getLogger(RecapReportService::class.java)

    /** 보고서 호출이 켜져 있고([RoastModelProperties.reportEnabled]) 작가 모델이 설정돼 있는지. */
    fun isEnabled(): Boolean = properties.reportEnabled && roastClient.isEnabled()

    /**
     * 작가 입력 [brief]와 조서 [dossier], 근거 부족 항목 [lowConfidence]로 보고서 입력을 만든다. 덧붙는 사실은 덱의 보조 사실과 덧붙는 사실을 `이름 값`으로 적은 것이고,
     * 분석 기간 전체로 센 숫자([ReportCounts])도 조서 집계에서 함께 싣는다(이슈 #217).
     */
    fun input(brief: RoastBrief, dossier: DossierDraft?, lowConfidence: LowConfidenceDimensions = LowConfidenceDimensions.NONE): RecapReportInput =
        brief.reportInput(extraFactsOf(dossier), lowConfidence, ReportCounts.of(dossier?.let(::statsOf)))

    /** 보고서 호출을 많아야 몇 번 하는지([RoastModelProperties.reportMaxAttempts]). 둘째 호출부터는 앞 호출이 떨어졌을 때만 한다. */
    fun maxAttempts(): Int = properties.reportMaxAttempts

    /**
     * 검증을 통과한 몫 [draft]를 윤문 호출로 한 번 더 다듬을지. 윤문이 켜져 있어야 하고([RoastModelProperties.reportPolishEnabled]), 뺀 문장이 있는 몫만 윤문하게 했으면([RoastModelProperties.reportPolishOnlyWhenTrimmed])
     * 검증이 문장을 뺀 몫이어야 한다.
     */
    fun needsPolish(draft: ReportDraft): Boolean = properties.reportPolishEnabled && (!properties.reportPolishOnlyWhenTrimmed || draft.isTrimmed())

    /** 윤문 호출을 기다리는 최대 시간([RoastModelProperties.reportPolishTimeout]). 리캡 대기 안에 남은 시간이 더 길어도 이만큼만 기다린다. */
    fun polishTimeout(): Duration = properties.reportPolishTimeout

    /** 보고서를 묶음으로 나눠 동시에 부르는지([RoastModelProperties.reportParallelEnabled]). 거짓이면 전체를 한 번에 부른다. */
    fun isParallel(): Boolean = properties.reportParallelEnabled

    /** 나눠 쓸 때 동시에 부를 묶음([RoastModelProperties.reportGrouping]). 기본은 절마다 하나다. */
    fun groups(): List<ReportSectionGroup> = ReportGrouping.valueOf(properties.reportGrouping).groups

    /** 묶음 [group](null이면 전체)을 쓰게 한 보고서 입력. 유행어는 그 묶음 몫만 준다. 전체면 여섯 절과 유행어 팔레트 전부를 준다. */
    fun inputFor(input: RecapReportInput, group: ReportSectionGroup?): RecapReportInput =
        input.writing(group?.keys() ?: ReportSectionKind.keys(), group?.slangPool ?: ReportSectionGroup.SLANG_PALETTE)

    /** 호출 전 비용 확인에 쓰는 어림 사용량(호출 한 번). 묶음 [group]이면 어림 출력을 그 묶음 몫으로 잡는다. */
    fun estimateUsage(input: RecapReportInput, prompt: Prompt, group: ReportSectionGroup? = null): ModelUsage =
        roastClient.estimateReportUsage(prompt.content, objectMapper.writeValueAsString(input), shareOf(group))

    /**
     * [prompt] 판으로 보고서를 한 번 쓰게 하고 검증을 통과한 보고서를 작가 응답과 함께 돌려준다. 실패하거나 떨어지면 null이다. 사용량은 [recordUsage]에 넘긴다.
     * 인용과 상대 이름 검사는 작가 입력 [brief]에 기댄다. [attempt]는 로그에 남길 시도 번호(1부터)다.
     */
    fun ask(
        input: RecapReportInput,
        brief: RoastBrief,
        prompt: Prompt,
        jobId: String,
        attempt: Int = 1,
        group: ReportSectionGroup? = null,
        recordUsage: (ModelUsage) -> Unit,
    ): ReportDraft? {
        val userText = objectMapper.writeValueAsString(input)
        val answer = roastClient.report(prompt.content, userText, schemaOf(group))
        recordUsage(answer.usage)
        val part = group?.name ?: WHOLE
        val text = answer.text ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 {} 시도 {} 호출 실패(끝 사유 {})", jobId, part, attempt, answer.usage.finishReason) }
        val parsed = parse(text) ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 {} 시도 {} 응답을 읽지 못함(끝 사유 {})", jobId, part, attempt, answer.usage.finishReason) }
        val check = reviewOf(parsed, groundsOf(brief, userText, input), group)
        logSchedule(jobId, part, attempt, ScheduleLog(brief, input, group, parsed.scheduleOutcomeOf(input.scheduleScenes, check.report, brief::reportQuoteOf)))
        val report = check.report ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 {} 시도 {} 떨어짐: {}", jobId, part, attempt, check.reason) }
        logger.info(
            "분석 작업 {} 장문 보고서 {}(시도 {}): 프롬프트 {}판, {}자, 절 {}개, 인용 {}개, 뺀 문장 {}개(사유 {}), 출력 토큰 {}, 생각 토큰 {}",
            jobId, part, attempt, prompt.version, report.length(), report.sections.size, report.sections.sumOf { section -> section.quotes.size }, check.dropped,
            check.dropReasons, answer.usage.outputTokens, answer.usage.thoughtTokens,
        )
        return ReportDraft(parsed, report, check.dropped)
    }

    /** 윤문 호출 한 번의 어림 사용량. 출력은 보고서 호출과 같은 어림 출력 토큰 수(묶음 [group]이면 그 몫)로 잡는다(윤문본도 원본만큼 길다). */
    fun estimatePolishUsage(draft: ReportDraft, prompt: Prompt, group: ReportSectionGroup? = null): ModelUsage =
        roastClient.estimateReportUsage(prompt.content, objectMapper.writeValueAsString(draft.answer), shareOf(group))

    /**
     * 검증을 통과한 보고서 [draft]를 [prompt](recap-report-polish) 판으로 한 번 윤문하게 한다. 윤문본이 원본 짜임을 지키고([ReportAnswer.keepsShapeOf])
     * 보고서와 같은 검증을 통과하면 돌려주고, 실패하거나 떨어지면 null이다(호출하는 쪽이 원본을 쓴다). 숫자 검사는 원래 보고서 입력 [input]에 기댄다.
     */
    fun polish(
        draft: ReportDraft,
        input: RecapReportInput,
        brief: RoastBrief,
        prompt: Prompt,
        jobId: String,
        group: ReportSectionGroup? = null,
        recordUsage: (ModelUsage) -> Unit,
    ): ReportDraft? {
        val answer = roastClient.polish(prompt.content, objectMapper.writeValueAsString(draft.answer), schemaOf(group))
        recordUsage(answer.usage)
        val part = group?.name ?: WHOLE
        val text = answer.text ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 {} 윤문 호출 실패(끝 사유 {})", jobId, part, answer.usage.finishReason) }
        val parsed = parse(text) ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 {} 윤문 응답을 읽지 못함(끝 사유 {})", jobId, part, answer.usage.finishReason) }
        if (!parsed.keepsShapeOf(draft.answer)) return null.also { logger.warn("분석 작업 {} 장문 보고서 {} 윤문 떨어짐: shape", jobId, part) }
        val check = reviewOf(parsed, groundsOf(brief, objectMapper.writeValueAsString(input), input), group)
        val report = check.report ?: return null.also { logger.warn("분석 작업 {} 장문 보고서 {} 윤문 떨어짐: {}", jobId, part, check.reason) }
        logger.info(
            "분석 작업 {} 장문 보고서 {} 윤문: 프롬프트 {}판, {}자 → {}자, 뺀 문장 {}개(사유 {}), 출력 토큰 {}, 생각 토큰 {}",
            jobId, part, prompt.version, draft.report.length(), report.length(), check.dropped, check.dropReasons, answer.usage.outputTokens, answer.usage.thoughtTokens,
        )
        return ReportDraft(parsed, report)
    }

    /**
     * [assessmentId] 평가가 기다리던 보고서 결과 [report]를 반영한다(null이면 보고서 없이 대기만 끝낸다, [com.santacut.domain.roast.model.Roast.completeReport]).
     * 반영했으면 참이고, 결과가 없거나 보고서를 기다리지 않았으면 거짓이다.
     */
    fun complete(assessmentId: String, report: RoastReport?): Boolean =
        roastRepository.findByAssessmentId(assessmentId)?.completeReport(report?.toJson(objectMapper), clock.instant()) == true

    /**
     * [assessmentId] 평가가 기다리던 보고서 몫 [part]를 반영한다. 한 번에 쓴 보고서면 [complete]와 같고, 판결 묶음이 실패했으면 보고서 없이 대기를 끝낸다.
     * 그 밖의 묶음은 지금까지 저장한 묶음과 합쳐([RoastReport.mergedWith], 실패한 묶음은 합치지 않는다) 저장하고 그 묶음의 절을 대기에서 뺀다
     * ([com.santacut.domain.roast.model.Roast.applyReportPart]). 반영했으면 참이고, 결과가 없거나 보고서를 기다리지 않거나 그 묶음이 이미 끝났으면 거짓이다.
     */
    fun applyPart(assessmentId: String, part: ReportPart): Boolean {
        val group = part.group ?: return complete(assessmentId, part.report)
        val roast = roastRepository.findByAssessmentId(assessmentId) ?: return false
        if (part.dropsReport()) return roast.completeReport(null, clock.instant())
        val saved = RoastReport.read(roast.reportJson, objectMapper)
        val merged = part.report?.let { report -> (saved ?: EMPTY_REPORT).mergedWith(report) } ?: saved
        merged?.repeatedNumbers()?.takeIf(List<String>::isNotEmpty)?.let { numbers -> logger.info("평가 {} 장문 보고서 절 넷 이상에 되풀이된 숫자: {}", assessmentId, numbers) }
        return roast.applyReportPart(group.keys(), merged?.toJson(objectMapper), clock.instant())
    }

    /**
     * [assessmentId] 평가의 보고서 대기를 남은 묶음 없이 끝낸다([com.santacut.domain.roast.model.Roast.finishReport]). 끝냈으면 참이고, 이미 끝났거나 결과가 없으면 거짓이다.
     */
    fun finish(assessmentId: String): Boolean = roastRepository.findByAssessmentId(assessmentId)?.finishReport(clock.instant()) == true

    /**
     * 일정 장면 줄(이슈 #232)이 있는 입력으로 주요 장면 절을 쓴 몫이면 일정 장면 후보 수, 인용할 수 없어 뺀 수(no_quote), 결과 사유 코드([ScheduleSceneOutcome])를 남긴다.
     * 일정 장면 후보가 하나도 없으면 사유 코드 none만 남긴다. 문장·원문은 남기지 않는다.
     */
    private fun logSchedule(jobId: String, part: String, attempt: Int, log: ScheduleLog) {
        if (log.group?.sections?.contains(ReportSectionKind.SCENES) == false) return
        val candidates = log.brief.reportScheduleCandidates().size
        val outcome = if (candidates == 0) NO_SCHEDULE else log.outcome.code
        logger.info(
            "분석 작업 {} 장문 보고서 {} 시도 {} 일정 장면: 후보 {}개, no_quote {}개, 결과 {}", jobId, part, attempt, candidates, candidates - log.input.scheduleScenes.size, outcome,
        )
    }

    private fun schemaOf(group: ReportSectionGroup?): String = group?.let(RecapReportSchema::of) ?: RecapReportSchema.JSON

    private fun shareOf(group: ReportSectionGroup?): Double = group?.outputShare ?: WHOLE_SHARE

    private fun reviewOf(answer: ReportAnswer, grounds: ReportGrounds, group: ReportSectionGroup?) =
        if (group == null) answer.review(grounds) else answer.review(grounds, group)

    /**
     * 인용 줄·사람 이름·다른 사람 말·장면 사실·대화 있는 날 검사는 작가 입력 [brief]에, 숫자 검사는 보고서 입력 글 [userText]에, 날짜·비교 말·횟수 검사는 대화 글을 뺀 서버 사실
     * ([RecapReportInput.withoutChat])에 기댄 검증 근거.
     */
    private fun groundsOf(brief: RoastBrief, userText: String, input: RecapReportInput): ReportGrounds = ReportGrounds(
        brief::reportQuoteOf, { sentence -> brief.reportNameIn(sentence, catalog.rules) }, ReportGrounds.numbersIn(userText),
        objectMapper.writeValueAsString(input.withoutChat()), brief::reportSceneOf, brief::reportPartnerFirstStemsOf, brief.reportMessageDays(), brief::reportSentAtOf,
        brief::partnerCopyIn,
    )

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

    companion object {
        /** 로그에 적는 한 번에 쓴 보고서 이름. */
        private const val WHOLE = "전체"
        private const val WHOLE_SHARE = 1.0

        /** 일정 장면 후보가 없을 때 로그에 적는 사유 코드. */
        private const val NO_SCHEDULE = "none"

        /** 아직 아무 묶음도 저장하지 않았을 때 합치기를 시작하는 빈 보고서. */
        private val EMPTY_REPORT = RoastReport("", "", emptyList())
    }
}
