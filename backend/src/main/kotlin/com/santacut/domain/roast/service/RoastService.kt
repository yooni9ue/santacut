package com.santacut.domain.roast.service

import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.AnalysisSubmission
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.analysis.model.ProviderBackoff
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoringFailure
import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.global.exception.ErrorCode
import com.santacut.domain.global.exception.SantaCutException
import com.santacut.domain.global.model.SeoulTime
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.roast.model.ConclusionDraft
import com.santacut.domain.roast.model.Roast
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapProgress
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatCopy
import com.santacut.domain.roast.model.RoastBrief
import com.santacut.domain.roast.model.RoastCatalog
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.model.RoastEdit
import com.santacut.domain.roast.model.RoastEditRequest
import com.santacut.domain.roast.model.RoastFacts
import com.santacut.domain.roast.model.RoastFallback
import com.santacut.domain.roast.model.RoastPreferences
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.model.RoastReview
import com.santacut.domain.roast.model.RoastSheet
import com.santacut.domain.roast.model.StatCardHints
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import tools.jackson.core.JacksonException
import tools.jackson.databind.ObjectMapper
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.Year

/**
 * 「팩폭 산타」 작가 문장 쓰기와 저장. 입력 조립·검증·대체 규칙은 도메인 모델([RoastBrief], [RoastReview], [RoastSheet])이 정한다.
 *
 * 작가를 부르면 응답을 묶음(판정 한 줄, 근거 카드, 결론)마다 검증하고(필드마다 받은 후보 가운데 떨어지지 않고 벌점이 가장 적은 문장을 고른다),
 * 17판부터 첫 응답 뒤 편집 호출이 필드마다 각도가 다른 후보 가운데 가장 웃긴 것을 고르고 한 번 다듬는다(다듬은 문장도 같은 검증을 거친다, [RoastEdit]).
 * 빈 묶음이 남으면 그 묶음의 문맥과 사유만 실은 좁은 고쳐 쓰기 요청으로 남은 횟수만큼 더 불러 빈자리만 채운다. 편집을 포함해 호출은 많아야 세 번이다.
 * 그래도 빈 묶음은 판정 구간별 서버 대체 문장과 칩 통계 카드로 채운다. 호출 자체가 실패하면(제공자 오류, 한도 초과, 시간 초과) 다시 쓰지 않고 바로 대체 문장으로 넘어가며,
 * 연달아 [MAX_CONSECUTIVE_FAILURES]번 실패하면 [PAUSE] 동안 작가를 부르지 않는다. 로그에는 호출 수, 토큰 수, 필드 이름과 수, 떨어진 사유(본인 말을 가리고 길이를 자른 것)를 남기고 문장·원문은 남기지 않는다.
 */
@Service
class RoastService(
    private val roastRepository: RoastRepository,
    private val roastClient: RoastClient,
    private val catalog: RoastCatalog,
    private val dossierCatalog: DossierCatalog,
    private val objectMapper: ObjectMapper,
    private val properties: RoastModelProperties,
    private val clock: Clock,
    private val statCopy: RecapStatCopy,
) {
    private val logger = LoggerFactory.getLogger(RoastService::class.java)

    /** 동시에 부른 호출의 사용량을 하나씩 기록하게 하는 잠금. */
    private val usageLock = Any()

    /** 작가 제공자 쪽 연속 실패로 작가 호출을 잠시 멈추는 상태. 채점 쪽 멈춤과 따로 센다. */
    private val backoff = ProviderBackoff(PAUSE, MAX_CONSECUTIVE_FAILURES)

    /** 작가 모델이 설정돼 있고 연속 실패로 멈춘 동안이 아닌지. 아니면 작가를 부르지 않고 대체 문장만 쓴다. */
    fun isEnabled(): Boolean = roastClient.isEnabled() && !backoff.isPausedAt(clock.instant())

    /**
     * 작업 페이로드의 메시지와 미리 만든 조서 [dossier], 총점 [hundredths], 항목 점수 [dimensions]로 작가 입력을 조립한다.
     * 작업 성공이 페이로드를 지우므로 그 전에 부른다. [seed]([seedOf])로 작가에게 보낼 사실을 고른다.
     * 리캡 덱 앞에 찍힐 숫자·기록 카드 사실([statCardsOf])도 싣는다(작가 프롬프트 19판).
     */
    fun brief(job: AnalysisJob, hundredths: Int, dimensions: ScoreComponents, dossier: DossierDraft?, seed: Int): RoastBrief {
        val submission = objectMapper.readValue(job.requirePayload(), AnalysisSubmission::class.java)
        val messages = submission.events.toScoringSequence(SeoulTime.ZONE).toList()
        val participants = catalog.rules.participantNames(submission.speakerNames)
        val speakers = submission.speakerNames.distinct().size.takeIf { count -> count > 0 }
        val stats = statsOf(dossier)
        val groupChat = speakers?.let { count -> count > PAIR_SPEAKERS }
        return RoastBrief.compose(
            messages, stats, GiftVerdict(hundredths), dimensions, catalog, dossierCatalog, participants, seed, speakers, statCardsOf(stats, seed, groupChat),
        )
    }

    /**
     * 조서 집계 [stats]로 만든 숫자 카드·기록 카드 사실([StatCardHints]). 조회 때 덱이 만드는 카드와 같은 규칙([RecapStatBuilder.of])이고,
     * 대화 종류 [groupChat](둘이면 false, 모르면 null)에 맞춰 갠톡 문구와 공개 비교만 싣는다. 집계가 없거나 만들다 실패하면 빈 목록이고 작가는 기록 카드 없이 쓴다.
     * 로그에는 예외 종류만 남긴다.
     */
    internal fun statCardsOf(stats: DossierStats?, seed: Int, groupChat: Boolean?): StatCardHints {
        stats ?: return StatCardHints.EMPTY
        return try {
            StatCardHints.of(numbersOf(stats), RecapStatBuilder.of(stats, dossierCatalog, statCopy).cards(groupChat, seed, Int.MAX_VALUE), groupChat)
        } catch (exception: RuntimeException) {
            logger.warn("작가 입력용 기록 카드 사실을 만들지 못해 빼고 쓴다: {}", exception.javaClass.simpleName)
            StatCardHints.EMPTY
        }
    }

    /** 첫 호출 뒤 편집 호출을 부르도록 켜져 있는지([RoastModelProperties.editorEnabled]). 꺼져 있으면 편집 프롬프트를 읽지 않는다. */
    fun isEditorEnabled(): Boolean = properties.editorEnabled

    /** 호출 전 비용 확인에 쓰는 어림 사용량. 다시 쓰기까지 최대 호출 수만큼이다. */
    fun estimateUsage(brief: RoastBrief, prompt: Prompt): ModelUsage {
        val once = roastClient.estimateUsage(prompt.content, brief.inputText(objectMapper))
        val calls = properties.maxCalls().toLong()
        return ModelUsage(once.inputTokens * calls, once.outputTokens * calls, once.finishReason)
    }

    /**
     * [prompt] 판으로 작가를 부르고, 편집 프롬프트 [editor]가 있고 편집이 켜져 있으면 첫 응답 후보를 편집 호출로 고르게 한 뒤, 떨어진 필드는 다시 쓰게 해 통과한 문장을 모은다.
     * 호출마다 사용량을 [recordUsage]에 넘기고, 호출 로그에 작업 ID [jobId]를 남긴다.
     * 카드 단계 전체(첫 호출부터 마지막 고쳐 쓰기까지)에 걸린 시간과 근거 슬롯 수를 한 줄 남긴다. 2026-12-15에 근거 카드를 쪽마다 네 장까지 늘려 출력이 길어진 만큼을 지켜보려는 것이다.
     */
    fun ask(brief: RoastBrief, prompt: Prompt, editor: Prompt? = null, jobId: String = "", recordUsage: (ModelUsage) -> Unit): RoastSheet {
        val started = System.nanoTime()
        val sheet = refine(Call(brief, prompt, editor?.takeIf { properties.editorEnabled }, recordUsage, jobId), RoastSheet.EMPTY, brief.inputText(objectMapper), 1, CallKind.WRITER)
        logger.info("분석 작업 {} 팩폭 카드 단계 {}ms, 프롬프트 {}판, 근거 슬롯 {}개, 빈 묶음 {}", jobId, elapsedMsSince(started), prompt.version, brief.slots.total(), sheet.missingFields())
        return sheet
    }

    /** 모은 문장 [sheet]의 빈칸을 대체 문장으로 채워 저장할 결과를 만든다. 작가를 부르지 않았으면 [prompt]가 null이다. */
    fun draft(brief: RoastBrief, sheet: RoastSheet, prompt: Prompt?): RoastDraft {
        val content = sheet.toContent(brief, catalog.fallback, catalog.rules)
        logger.info(
            "팩폭 결과: 프롬프트 {}판, 사실 {}개, 줄 {}개, 근거 슬롯 {}개, 빈 묶음 {}, 대체 문장 {}개",
            prompt?.version, brief.facts.size(), brief.lineCount(), brief.slots.total(), sheet.missingFields(), content.fallbackCount(),
        )
        return RoastDraft(objectMapper.writeValueAsString(content), prompt?.version, if (prompt == null) "" else roastClient.model())
    }

    /**
     * 작가 없이 대체 문장만으로 만든 결과. 조서 집계가 있으면 그 사실의 칩으로 통계 카드를 채운다(슬롯 수는 항목 점수 [dimensions]로 정한다).
     * 작가가 실패하거나 꺼졌을 때, 기능 전 평가를 재사용할 때 쓴다.
     */
    fun fallbackDraft(hundredths: Int, dimensions: ScoreComponents, dossier: DossierDraft?, seed: Int): RoastDraft =
        draft(
            RoastBrief.compose(emptyList(), statsOf(dossier), GiftVerdict(hundredths), dimensions, catalog, dossierCatalog, seed = seed),
            RoastSheet.EMPTY, null,
        )

    /**
     * [assessment]의 팩폭 결과를 저장한다. 같은 입력 재제출에서 작가를 새로 불렀으면 지난 평가 [carryReportFrom]의 장문 보고서를 옮겨 적는다
     * (같은 채점 입력이라 보고서 재료가 같다). 지난 보고서가 없으면 보고서 없이 저장하고, 이번 작업에서 보고서를 새로 쓰면([reportPlanned]) 보고서 대기 표시를 남긴다.
     */
    fun record(assessment: Assessment, draft: RoastDraft, recordedAt: Instant, carryReportFrom: String? = null, reportPlanned: Boolean = false) {
        val reportJson = carryReportFrom?.let(roastRepository::findByAssessmentId)?.takeIf { previous -> previous.hasReportAt(recordedAt) }?.visibleReportJson()
        roastRepository.save(Roast.record(assessment, draft, recordedAt, reportJson, reportPlanned && reportJson == null))
    }

    /**
     * [assessment]의 작가 문장을 기다리며 서버 대체 문장 결과 [fallback]을 먼저 저장한다([Roast.pending]). 조회는 대기 동안 숫자·기록 카드만 보여 준다.
     * 장문 보고서도 부르면([reportPlanned]) 보고서 대기 표시도 함께 남긴다(카드는 숨기지 않고 다시 조회만 이어 가게 한다).
     */
    fun recordPending(assessment: Assessment, fallback: RoastDraft, recordedAt: Instant, reportPlanned: Boolean = false) {
        roastRepository.save(Roast.pending(assessment, fallback, recordedAt, reportPlanned))
    }

    /**
     * [assessmentId] 평가가 기다리던 작가 결과 [draft]를 반영한다([Roast.complete]). 반영했으면 참이고, 결과가 없거나(평가가 지워짐) 이미 반영했으면 거짓이다.
     */
    fun complete(assessmentId: String, draft: RoastDraft): Boolean =
        roastRepository.findByAssessmentId(assessmentId)?.complete(draft, clock.instant()) == true

    /**
     * [assessmentId] 평가의 리캡 진행 상태(카드·보고서를 기다리는 중인지와 저장한 장문 보고서)를 한 번 읽어 돌려준다([RecapProgress]). 결과가 없으면 [RecapProgress.NONE]이다.
     * 조회 한 번으로 대기와 보고서를 함께 읽어 리캡 조회 수가 늘지 않는다.
     */
    fun progressOf(assessmentId: String): RecapProgress {
        val roast = roastRepository.findByAssessmentId(assessmentId) ?: return RecapProgress.NONE
        val now = clock.instant()
        return RecapProgress(
            roast.isPendingAt(now), roast.isReportPendingAt(now), RoastReport.read(roast.visibleReportJson(), objectMapper), roast.pendingReportSectionsAt(now), roast.settledAt,
            roast.reportSettledAt,
        )
    }

    /**
     * [assessmentId] 평가의 팩폭 결과를 같은 입력 재사용 때 그대로 옮겨도 되는지. 결과가 없거나, 작가를 부르지 않았거나(프롬프트 판 없음),
     * 모두 대체 문장이면 거짓이다. 이때는 작가를 한 번 새로 부른다. 대체 문장을 재사용마다 영원히 복사하지 않으려는 것이다.
     */
    fun isReusable(assessmentId: String): Boolean {
        val roast = roastRepository.findByAssessmentId(assessmentId) ?: return false
        if (roast.promptVersion == null) return false
        return try {
            objectMapper.readValue(roast.contentJson, RoastContent::class.java).hasAiText()
        } catch (exception: RuntimeException) {
            false
        }
    }

    /**
     * 같은 채점 입력으로 다시 낸 작업이 지난 평가([previousAssessmentId])를 옮겨 적었을 때 지난 팩폭 결과를 새 평가에 복사한다.
     * 지난 결과가 없으면(이 기능 전 평가) 작가 없이 대체 문장으로 저장한다. 지난 결과에 장문 보고서가 없어 이번 작업에서 새로 쓰면([reportPlanned]) 보고서 대기 표시를 남긴다.
     * [carryReport]가 거짓이면(보고서 호출이 꺼져 있으면) 지난 장문 보고서는 옮기지 않는다.
     */
    fun reuse(previousAssessmentId: String, assessment: Assessment, dossier: DossierDraft?, recordedAt: Instant, reportPlanned: Boolean = false, carryReport: Boolean = true) {
        val previous = roastRepository.findByAssessmentId(previousAssessmentId)
        if (previous != null) {
            roastRepository.save(previous.copyFor(assessment, recordedAt, reportPlanned && !previous.hasReportAt(recordedAt), carryReport))
            return
        }
        roastRepository.save(
            Roast.record(
                assessment,
                fallbackDraft(assessment.scoreHundredths, assessment.dimensionScores(), dossier, seedOf(assessment.userId, assessment.createdAt)),
                recordedAt, reportPlanned = reportPlanned,
            ),
        )
    }

    /**
     * [assessmentId] 평가의 팩폭 결과에 다 쓴 장문 보고서가 있는지([Roast.hasReportAt]). 결과가 없거나, 보고서가 없거나(떨어졌거나 꺼져 있었으면),
     * 아직 묶음을 쓰는 중이면 거짓이다.
     */
    fun hasReport(assessmentId: String): Boolean = roastRepository.findByAssessmentId(assessmentId)?.hasReportAt(clock.instant()) == true

    /** 서버 대체 문장(roast/fallback.json). 리캡 덱의 되풀이 상한이 작가 문장을 구간 고정 문장으로 바꿀 때 쓴다(16차). */
    fun fallback(): RoastFallback = catalog.fallback

    /** 펀치 틀의 대체 문장(roast/punch.json). 리캡 덱이 조회 때 덱 값을 품은 문장으로 바꿀 고정 문장에 더한다(17차). */
    fun punchFallbacks(): List<String> = catalog.punch.fallbackTexts()

    /** [assessmentId] 평가에 팩폭 결과(리캡 카드 문장)가 있는지. */
    fun exists(assessmentId: String): Boolean = roastRepository.existsByAssessmentId(assessmentId)

    /**
     * [assessment] 평가의 리캡 덱 내용. 이 기능 전 평가라 팩폭 결과가 없으면 [ErrorCode.RECAP_NOT_FOUND]다.
     * 작가 프롬프트 1~4판으로 쓴 옛 결과는 짝의 칩으로 통계 카드를 만들고 구간별 대체 결론을 붙인다([RoastContent.forDeck]).
     * 저장한 JSON을 읽을 수 없으면 구간별 대체 내용으로 보여 준다. 옛 데이터 때문에 리캡 조회가 실패하지 않게 하려는 것이다.
     * 근거 카드 칩에 아래 비교 문구가 없으면(이 필드 전에 저장한 결과) 그 평가의 조서 집계 [stats]로 다시 계산해 채운다. 집계가 없으면 비워 둔다.
     * 같은 집계의 칩 방향으로 착한 짓·나쁜 짓 쪽 규칙을 다시 걸고([RoastContent.withinPolarity]), 서버 카드 후보가 없는 옛 결과는 그 집계로 후보를 만든다
     * (말풍선 없이 칩만, [RoastContent.withSpares]). 집계가 없으면 후보도 없다.
     */
    fun get(assessment: Assessment, stats: DossierStats? = null): RoastContent {
        val roast = roastRepository.findByAssessmentId(assessment.id) ?: throw SantaCutException(ErrorCode.RECAP_NOT_FOUND)
        val gift = GiftVerdict(assessment.scoreHundredths)
        val stored = try {
            objectMapper.readValue(roast.contentJson, RoastContent::class.java)
        } catch (exception: JacksonException) {
            logger.warn("저장한 팩폭 결과를 읽지 못해 대체 내용으로 보여 준다: {}", exception.javaClass.simpleName)
            RoastContent.fallbackOf(gift, catalog.fallback)
        }
        val facts = chipFactsOf(stats)
        val seed = seedOf(assessment.userId, assessment.createdAt)
        return stored.withChipNotes(facts).withinPolarity(facts)
            .withSpares { taken -> facts.strongestFirst().chipFacts().sideSpares(gift.passed, catalog.fallback, taken, seed, avoidRoom = stored.groupChat == false) }
            .forDeck(gift, assessment.dimensionScores(), catalog.fallback)
    }

    /** 조서 집계 [stats](지금 사전으로 다시 읽은 것)의 칩 후보 전부. 집계가 없으면 빈 목록이다. */
    private fun chipFactsOf(stats: DossierStats?): RoastFacts =
        stats?.let { counted -> RoastFacts.candidatesOf(counted.refreshedBy(dossierCatalog.phrases), dossierCatalog, catalog) } ?: RoastFacts.EMPTY

    /**
     * 리캡 숫자 카드의 숫자. 조서 집계 [stats]의 말풍선 수와 그 기준 분포 읽기(metrics.json의 message_count), 최장 연속 일수로 만든다.
     * 집계가 없으면(조서 없음, 옛 집계 판) null이라 숫자 카드를 싣지 않는다. AI를 부르지 않는다.
     */
    fun numbersOf(stats: DossierStats?): RecapNumbers? =
        stats?.let { counted -> RecapNumbers.of(counted, dossierCatalog.metrics.readings(counted).find(DossierMetric.MESSAGE_COUNT.key)) }

    /**
     * 사실과 대체 문장을 고르는 시드. 참가자 [userId]와 [at]의 서울 기준 해로 만든다(String.hashCode는 JVM마다 같다).
     * 같은 사람이 같은 해에 다시 내면 같은 사실·문장이 나오고, 다른 사람은 다르다. 같은 사람의 다른 방은 [RoastFacts.of]가 집계를 섞어 다르게 한다.
     */
    fun seedOf(userId: String, at: Instant): Int = "$userId$SEED_SEPARATOR${Year.from(at.atZone(SeoulTime.ZONE)).value}".hashCode()

    /**
     * [userText]로 작가를 한 번 부르고 통과한 문장을 [sheet]에 모은다. 첫 호출이고 편집 프롬프트가 있으면 편집 호출로 후보를 고른 뒤 받는다([edited]).
     * 판정 한 줄·근거 카드·칭호·마지막 한 줄 가운데 빈 것이 남고([RoastSheet.needsRepair]) 호출이 남았으면 다음 호출을 이어 간다.
     * 다음 호출은 빈 필드만 맡기는 좁은 고쳐 쓰기 요청([RoastSheet.repairFor], 생각 수준 [RoastModelProperties.fixThinkingLevel])이고,
     * 직전 응답을 JSON으로 읽지 못했을 때만 작가와 같은 생각 수준으로 전체를 다시 쓰게 한다([RoastSheet.rewriteFor]). 편집 호출도 호출 수 상한([RoastModelProperties.maxCalls])에 센다.
     */
    private tailrec fun refine(request: Call, sheet: RoastSheet, userText: String, call: Int, kind: CallKind): RoastSheet {
        val brief = request.brief
        val started = System.nanoTime()
        val answer = if (kind == CallKind.REPAIR) roastClient.repair(request.prompt.content, userText) else roastClient.request(request.prompt.content, userText)
        val elapsedMs = elapsedMsSince(started)
        recordSafely(answer.usage, request.recordUsage)
        if (answer.failed) {
            backoff.record(ScoringFailure.ANALYSIS_ERROR, clock.instant())
            logger.warn("분석 작업 {} 팩폭 작가 {}번째 호출({})이 {}ms 만에 실패해 다시 쓰지 않고 대체 문장으로 넘어간다", request.jobId, call, kind.label, elapsedMs)
            return sheet
        }
        backoff.recordSuccess()
        val first = RoastReview.of(answer.text, brief, catalog.rules, objectMapper, sheet.keptEvidence(), sheet.keptConclusion(), sheet.keptVerdict())
        val editRequest = first.output?.takeIf { request.editor != null && call == 1 && call < properties.maxCalls() }
            ?.let { output -> brief.editRequest(first.candidates, output.conclusion) }
        val review = editRequest?.let { edit -> edited(request, edit, answer.text, first, call + 1) } ?: first
        val used = if (editRequest == null) call else call + 1
        val next = sheet.absorb(review, brief, catalog.rules)
        val requested = sheet.missingFields().takeIf { call > 1 }
        logCall(request.jobId, CallTiming(call, kind, levelOf(kind), elapsedMs), answer.usage, review, next, requested)
        logReasons(call, brief, review, requested)
        if (!next.needsRepair() || used >= properties.maxCalls()) return next
        val nextKind = if (review.output == null) CallKind.REWRITE else CallKind.REPAIR
        return refine(request, next, nextRequest(brief, next, review), used + 1, nextKind)
    }

    /** 호출 종류 [kind]에 실린 생각 수준(로그용). */
    private fun levelOf(kind: CallKind): String = when (kind) {
        CallKind.WRITER, CallKind.REWRITE -> properties.thinkingLevel
        CallKind.EDITOR -> properties.editThinkingLevel()
        CallKind.REPAIR -> properties.fixThinkingLevel()
    }

    /**
     * 편집 호출([RoastClient.edit])로 첫 응답 [first]의 후보 가운데 필드마다 고른 문장과 다듬은 문장을 앞세워 다시 고른 검증 결과(17판).
     * 다듬은 문장도 모든 검증을 거치고, 떨어지면 편집이 고른 후보, 그것도 떨어지면 원래 벌점 순서다. 편집 호출이 실패하거나 응답을 읽지 못하면 [first] 그대로다.
     * 편집을 따른 결과가 [first]보다 떨어진 필드가 많으면(필드끼리 걸린 검사 때문에) [first]를 쓴다. 편집이 장면 오독으로 막은 필드(21판, [com.santacut.domain.roast.model.EditCheck])는
     * 일부러 비운 자리라 이 셈에 넣지 않는다. 비운 자리는 남은 호출이 있으면 고쳐 쓰기 호출이 채운다.
     * 로그에는 호출 번호 [call], 편집 프롬프트 판, 토큰 수, 고른 필드 수(0개 포함), 다듬은 문장 수, 실린 다듬은 문장 수, 되돌렸는지만 남긴다.
     */
    private fun edited(request: Call, edit: RoastEditRequest, rawText: String?, first: RoastReview, call: Int): RoastReview {
        val editor = request.editor ?: return first
        val started = System.nanoTime()
        val answer = roastClient.edit(editor.content, objectMapper.writeValueAsString(edit))
        val elapsedMs = elapsedMsSince(started)
        recordSafely(answer.usage, request.recordUsage)
        if (answer.failed) {
            logger.warn("분석 작업 {} 팩폭 편집 {}번째 호출이 {}ms 만에 실패해 첫 응답 후보를 그대로 쓴다", request.jobId, call, elapsedMs)
            return first
        }
        val preferences = vetoesLimited(RoastEdit.from(answer.text, objectMapper).toPreferences(edit), call)
        val vetoed = preferences.vetoedFields()
        val review = if (preferences.size() == 0 && vetoed.isEmpty()) first else RoastReview.of(rawText, request.brief, catalog.rules, objectMapper, preferences = preferences)
        val counted = { field: String -> countsForRevert(field) && field !in vetoed }
        val worse = review.checks.failedFields().count(counted) > first.checks.failedFields().count(counted)
        logger.info(
            "분석 작업 {} 팩폭 편집 {}번째 호출(editor, 생각 {}, {}ms, 편집 프롬프트 {}판): 입력 {}(캐시 {}) 출력 {} 생각 {} 토큰, " +
                "맡긴 필드 {}개, 고른 필드 {}개, 다듬은 문장 {}개, 실린 다듬은 문장 {}개, 장면 오독으로 막은 필드 {}개, 첫 응답으로 되돌림 {}",
            request.jobId, call, levelOf(CallKind.EDITOR), elapsedMs, editor.version, answer.usage.inputTokens, answer.usage.cachedInputTokens, answer.usage.outputTokens, answer.usage.thoughtTokens,
            edit.fields.size, preferences.size(), preferences.rewriteCount(), if (worse) 0 else review.output?.let(preferences::acceptedRewritesIn) ?: 0, vetoed.size, worse,
        )
        return if (worse) first else review
    }

    /**
     * 편집이 막은 필드(21판)가 [MAX_VETOED_FIELDS]개를 넘거나, 편집 호출 [call] 뒤에 막은 자리를 다시 쓸 호출이 남지 않았으면 막음을 푼 선호다.
     * 막음을 남발하면 덱이 대체 문장으로 차고, 다시 쓸 호출이 없으면 막은 자리가 그대로 대체 문장이 되기 때문이다.
     */
    private fun vetoesLimited(preferences: RoastPreferences, call: Int): RoastPreferences =
        if (preferences.vetoedFields().size > MAX_VETOED_FIELDS || call >= properties.maxCalls()) preferences.withoutVetoes() else preferences

    /** 편집을 따른 결과가 더 나빠졌는지 셀 때 보는 필드인지. 캐릭터 한 줄(19판)은 대체 문장 없이 비울 수 있는 덤이라 세지 않는다. */
    private fun countsForRevert(field: String): Boolean = field != ConclusionDraft.PERSONA_FIELD

    /** 다음 호출의 사용자 메시지. 직전 응답을 읽었으면 빈 필드만 맡기는 고쳐 쓰기 요청, 읽지 못했으면 다시 쓰기 사유를 실은 전체 입력이다. */
    private fun nextRequest(brief: RoastBrief, sheet: RoastSheet, review: RoastReview): String =
        if (review.output == null) brief.inputText(objectMapper, sheet.rewriteFor(review)) else objectMapper.writeValueAsString(sheet.repairFor(review, brief))

    /** 숫자와 필드 이름만 남긴다. 고쳐 쓰기 호출은 맡긴 필드 [requested] 안에서 떨어진 필드만 센다(맡지 않은 필드는 비워 내 늘 떨어지므로). */
    private fun logCall(jobId: String, timing: CallTiming, usage: ModelUsage, review: RoastReview, sheet: RoastSheet, requested: List<String>?) {
        logger.info(
            "분석 작업 {} 팩폭 작가 {}번째 호출({}, 생각 {}, {}ms): 입력 {}(캐시 {}) 출력 {} 생각 {} 토큰, 종료 {}, 떨어진 필드 {}, 남은 빈 필드 {}",
            jobId, timing.call, timing.kind.label, timing.thinkingLevel, timing.elapsedMs, usage.inputTokens, usage.cachedInputTokens, usage.outputTokens, usage.thoughtTokens, usage.finishReason,
            review.checks.failedFieldsIn(requested), sheet.missingFields(),
        )
    }

    /**
     * 떨어진 필드의 사유. 사유는 검증 문구와 작가 문장 조각이고, 본인 말을 옮긴 조각은 가리고 사유마다 길이를 자른다([com.santacut.domain.roast.model.RoastChecks.loggedReasons]).
     * 무엇이 대체 문장을 부르는지 운영 로그로 보려는 것이다. 떨어진 필드가 없으면 남기지 않는다. 고쳐 쓰기 호출은 맡긴 필드 [requested]의 사유만 남긴다.
     */
    private fun logReasons(call: Int, brief: RoastBrief, review: RoastReview, requested: List<String>?) {
        val reasons = review.checks.loggedReasons(brief, requested, catalog.rules)
        if (reasons.isEmpty()) return
        logger.info("팩폭 작가 {}번째 호출 떨어진 사유 {}개: {}", call, reasons.size, reasons)
    }

    /** 사용량 기록 실패(일시적인 DB 오류 등)가 받은 답을 버리게 하지 않는다. */
    private fun recordSafely(usage: ModelUsage, recordUsage: (ModelUsage) -> Unit) {
        try {
            synchronized(usageLock) { recordUsage(usage) }
        } catch (exception: RuntimeException) {
            logger.warn("팩폭 작가 사용량 기록 실패, 받은 답은 그대로 쓴다: {}", exception.javaClass.simpleName)
        }
    }

    /** 조서 초안의 집계값. 초안이 없거나 읽을 수 없으면 null이고, 사실·인용·화제 없이 쓴다. */
    private fun statsOf(dossier: DossierDraft?): DossierStats? = dossier?.let { draft ->
        try {
            objectMapper.readValue(draft.statsJson, DossierStats::class.java)
        } catch (exception: RuntimeException) {
            logger.warn("팩폭 입력용 조서 집계를 읽지 못해 사실 없이 쓴다: {}", exception.javaClass.simpleName)
            null
        }
    }

    /** [started]([System.nanoTime])부터 지난 밀리초. 호출 로그의 걸린 시간이다. */
    private fun elapsedMsSince(started: Long): Long = Duration.ofNanos(System.nanoTime() - started).toMillis()

    /**
     * 작업 하나의 작가 호출 문맥: 입력 [brief], 작가 프롬프트 [prompt], 편집 프롬프트 [editor](편집을 부르지 않으면 null), 사용량 기록 [recordUsage],
     * 로그에 남길 작업 ID [jobId].
     */
    private class Call(val brief: RoastBrief, val prompt: Prompt, val editor: Prompt?, val recordUsage: (ModelUsage) -> Unit, val jobId: String)

    /** 호출 로그의 호출 번호 [call], 종류 [kind], 생각 수준 [thinkingLevel], 걸린 시간 [elapsedMs]. */
    private class CallTiming(val call: Int, val kind: CallKind, val thinkingLevel: String, val elapsedMs: Long)

    /** 작가 호출 종류. 첫 호출(writer), 편집(editor), 빈 필드 고쳐 쓰기(repair), 읽지 못한 응답 뒤 전체 다시 쓰기(rewrite)다. */
    private enum class CallKind(val label: String) {
        WRITER("writer"),
        EDITOR("editor"),
        REPAIR("repair"),
        REWRITE("rewrite"),
    }

    companion object {
        /** 작가 호출이 이만큼 연달아 실패하면 잠시 멈춘다. */
        const val MAX_CONSECUTIVE_FAILURES = 3

        /** 편집이 장면 오독으로 막아도 받는 필드 수 상한(21판). 넘으면 막음을 모두 풀고 첫 응답 후보를 쓴다. */
        const val MAX_VETOED_FIELDS = 2

        private const val SEED_SEPARATOR = ":"

        /** 이 수를 넘는 사람이 말한 대화가 여럿이 나눈 대화다(본인 포함 둘이면 1:1). */
        private const val PAIR_SPEAKERS = 2

        /** 연속 실패 뒤 작가를 부르지 않는 시간. */
        val PAUSE: Duration = Duration.ofMinutes(5)
    }
}
