package com.santacut.presentation.roast.controller

import com.santacut.IntegrationTest
import com.santacut.TestDossiers
import com.santacut.TestParticipants.REGION_CODE
import com.santacut.TestParticipants.uniqueNickname
import com.santacut.application.analysis.runner.HeldJobRunner
import com.santacut.application.participant.command.RegisterParticipantCommand
import com.santacut.application.participant.facade.ParticipantFacade
import com.santacut.domain.analysis.model.AnalysisEvents
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.AnalysisPayload
import com.santacut.domain.analysis.model.AnalysisSubmission
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.EarnedBadges
import com.santacut.domain.analysis.model.IdempotencyKey
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.Score
import com.santacut.domain.analysis.model.ScoredAssessment
import com.santacut.domain.analysis.service.AssessmentService
import com.santacut.domain.dossier.service.DossierService
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.service.RoastService
import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.request
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.support.TransactionTemplate
import java.math.BigDecimal
import java.time.Clock
import java.util.UUID
import kotlin.test.assertEquals

/**
 * 리캡 스트림(SSE)의 HTTP 계약을 확인한다. 연결하면 현재 리캡을 받고, 실행기가 리캡 덱이나 보고서를 반영하면 커밋 뒤 새 리캡을 받으며,
 * 더 기다릴 것이 없는 리캡을 받으면 스트림이 끝난다. 결과가 없거나 세션이 없으면 열지 않는다.
 */
@IntegrationTest
class RecapStreamApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val participantFacade: ParticipantFacade,
    private val assessmentService: AssessmentService,
    private val roastService: RoastService,
    private val dossierService: DossierService,
    private val heldJobRunner: HeldJobRunner,
    private val transactionTemplate: TransactionTemplate,
    private val clock: Clock,
) {
    /** 스트림 목록이 controller 하나에 있어 테스트 사이에 남지 않도록, 연 스트림을 테스트가 끝날 때 닫는다. */
    private val openedStreams = mutableListOf<MvcResult>()

    @AfterEach
    fun closeStreams() {
        openedStreams.forEach { runCatching { it.request.asyncContext?.complete() } }
    }

    @Test
    fun `연결하면 현재 리캡을 받고, 카드와 보고서가 반영될 때마다 새 리캡을 받으며, 다 쓴 리캡을 받으면 스트림이 끝난다`() {
        val pending = pendingResult()
        val stream = open(pending.session)
        assertEquals(listOf(WRITING), states(stream))

        heldJobRunner.finishRecap(pending.job, pending.assessmentId, pending.draft)
        assertEquals(listOf(WRITING, REPORT_ONLY), states(stream))

        heldJobRunner.finishReport(pending.job, pending.assessmentId)

        assertEquals(listOf(WRITING, REPORT_ONLY, SETTLED), states(stream))
        stream.getAsyncResult(ASYNC_WAIT_MS)
    }

    @Test
    fun `이미 다 쓴 리캡에 연결하면 그 리캡을 받고 스트림이 바로 끝난다`() {
        val pending = pendingResult()
        heldJobRunner.finishRecap(pending.job, pending.assessmentId, pending.draft)
        heldJobRunner.finishReport(pending.job, pending.assessmentId)

        val stream = mockMvc.perform(get(EVENTS_PATH).cookie(pending.session).accept(MediaType.TEXT_EVENT_STREAM)).andReturn()

        assertEquals(listOf(SETTLED), states(stream))
        stream.getAsyncResult(ASYNC_WAIT_MS)
    }

    @Test
    fun `같은 참가자가 다시 열면 이전 스트림이 끝나고 새 스트림이 리캡을 받는다`() {
        val pending = pendingResult()
        val first = open(pending.session)

        val second = open(pending.session)
        heldJobRunner.finishRecap(pending.job, pending.assessmentId, pending.draft)

        first.getAsyncResult(ASYNC_WAIT_MS)
        assertEquals(listOf(WRITING), states(first))
        assertEquals(listOf(WRITING, REPORT_ONLY), states(second))
    }

    @Test
    fun `결과가 없으면 404와 RESULT_NOT_FOUND이고, 세션이 없으면 401이다`() {
        val participant = participantFacade.register(RegisterParticipantCommand(uniqueNickname(), REGION_CODE))

        mockMvc.perform(get(EVENTS_PATH).cookie(Cookie(SESSION_COOKIE, participant.sessionToken)).accept(MediaType.TEXT_EVENT_STREAM))
            .andExpect(status().isNotFound)
            .andExpect(request().asyncNotStarted())
            .andExpect(jsonPath("$.code").value("RESULT_NOT_FOUND"))
        mockMvc.perform(get(EVENTS_PATH).accept(MediaType.TEXT_EVENT_STREAM))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.code").value("NOT_AUTHENTICATED"))
    }

    private fun open(session: Cookie): MvcResult =
        mockMvc.perform(get(EVENTS_PATH).cookie(session).accept(MediaType.TEXT_EVENT_STREAM))
            .andExpect(request().asyncStarted())
            .andReturn()
            .also { openedStreams.add(it) }

    /** 받은 recap 이벤트마다 (recap_pending, report_pending). */
    private fun states(stream: MvcResult): List<Pair<Boolean, Boolean>> =
        Regex("event:$EVENT_NAME\ndata:\\{[^\n]*\"recap_pending\":(true|false),\"report_pending\":(true|false)")
            .findAll(stream.response.contentAsString)
            .map { match -> match.groupValues[1].toBoolean() to match.groupValues[2].toBoolean() }
            .toList()

    /** 채점을 마치고 카드 문장과 장문 보고서를 둘 다 기다리는 결과. */
    private fun pendingResult(): PendingRecap {
        val participant = participantFacade.register(RegisterParticipantCommand(uniqueNickname(), REGION_CODE))
        val now = clock.instant()
        val job = AnalysisJob.enqueue(participant.id, IdempotencyKey.from("key-" + UUID.randomUUID()), EMPTY_SUBMISSION, AnalysisPayload("{}"), now)
        val score = Score.shrunk(SCORES.map { BigDecimal(it) }, LowConfidenceDimensions.NONE, null)
        val dossier = TestDossiers.draft(TestDossiers.selves(DOSSIER_TEXTS))
        val draft = roastService.fallbackDraft(score.hundredths, score.components, dossier, 0)
        val assessmentId = checkNotNull(
            transactionTemplate.execute {
                val assessment = assessmentService.record(job, ScoredAssessment(score, 1, null, EarnedBadges(emptyList())), now)
                dossierService.record(assessment, dossier, now)
                roastService.recordPending(assessment, draft, now, true)
                assessment.id
            },
        )
        return PendingRecap(job, assessmentId, draft, Cookie(SESSION_COOKIE, participant.sessionToken))
    }

    /** 카드 문장과 보고서를 기다리는 결과와 그 참가자의 세션. */
    private data class PendingRecap(val job: AnalysisJob, val assessmentId: String, val draft: RoastDraft, val session: Cookie)

    companion object {
        private const val EVENTS_PATH = "/v1/me/recap/events"
        private const val EVENT_NAME = "recap"
        private const val SESSION_COOKIE = "sc_session"
        private const val ASYNC_WAIT_MS = 2_000L
        private val SCORES = listOf(99, 99, 99, 99)
        private val EMPTY_SUBMISSION = AnalysisSubmission(DataSource.KAKAO, AnalysisEvents(emptyList()))
        private val DOSSIER_TEXTS = List(40) { "진짜 ㅋㅋㅋ 고마워" }

        /** (recap_pending, report_pending): 카드 문장과 보고서를 둘 다 쓰는 중, 보고서만 쓰는 중, 다 씀. */
        private val WRITING = true to true
        private val REPORT_ONLY = false to true
        private val SETTLED = false to false
    }
}
