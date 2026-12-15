package com.santacut.application.analysis.facade

import com.santacut.MutableClock
import com.santacut.TestParticipants.REGION_CODE
import com.santacut.TestParticipants.uniqueNickname
import com.santacut.application.analysis.command.AnalysisEventCommand
import com.santacut.application.analysis.command.AnalysisEventCommands
import com.santacut.application.analysis.command.AnalysisJobCommand
import com.santacut.application.analysis.command.SubmitAnalysisCommand
import com.santacut.application.analysis.result.AnalysisStatusResult
import com.santacut.application.participant.command.DeleteParticipantCommand
import com.santacut.application.participant.command.RegisterParticipantCommand
import com.santacut.application.participant.facade.ParticipantFacade
import com.santacut.application.ranking.command.MyResultCommand
import com.santacut.application.ranking.facade.RankingRebuildFacade
import com.santacut.application.ranking.facade.ResultFacade
import com.santacut.domain.analysis.model.AnalysisEvents
import com.santacut.domain.analysis.model.AnalysisSubmission
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.analysis.model.ScoreAnswer
import com.santacut.domain.analysis.model.ScoringChunk
import com.santacut.domain.analysis.model.ScoringDigest
import com.santacut.domain.analysis.model.TranscriptTurns
import com.santacut.domain.analysis.service.AiBudgetService
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.prompt.model.PromptName
import com.santacut.infrastructure.analysis.client.ScoreClient
import com.santacut.infrastructure.analysis.repository.AiUsageDayRepository
import com.santacut.infrastructure.analysis.repository.AnalysisJobRepository
import com.santacut.infrastructure.analysis.repository.AssessmentRepository
import com.santacut.infrastructure.analysis.repository.ScoreCacheRepository
import com.santacut.infrastructure.prompt.repository.PromptRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.BDDMockito.given
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.bean.override.mockito.MockitoBean
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 같은 입력 재사용(santacut.analysis.reuse-same-digest)이 기본값(끔)일 때, 같은 채점 입력으로 다시 내면(다른 닉네임이어도)
 * 지난 결과를 통째로 옮겨 적지 않고 새 평가를 저장하되 점수는 처음 받은 값을 쓰는지(채점 AI는 다시 부르지 않는다), 순위가 같은 제출을 한 줄로 세는지 확인한다.
 * 재사용을 켠 동작은 [AnalysisWorkerFacadeTest]가 본다. 대기열 전체를 보는 작업자라 `build/worker-fresh-test.db`를 따로 쓰고 테스트마다 비운다.
 */
@SpringBootTest(
    properties = [
        "spring.datasource.url=jdbc:sqlite:./build/worker-fresh-test.db",
        "app.season-year=2099",
        "santacut.ai.poll-delay-ms=3600000",
        "santacut.upload.poll-delay-ms=3600000",
        // 시작 직후 예약 폴링이 목을 부르면 이 스레드의 스텁이 다른 메서드에 붙는다. 작업자는 테스트가 직접 부른다.
        "santacut.scheduling.enabled=false",
        // 호출 수를 한 작업에 한 번으로 세려고 반복 호출을 끈다.
        "santacut.score.sampling.samples=1",
    ],
)
@Import(WorkerTestClockConfiguration::class)
@MockitoBean(types = [ScoreClient::class])
class AnalysisWorkerFreshScoringTest @Autowired constructor(
    private val analysisWorkerFacade: AnalysisWorkerFacade,
    private val analysisFacade: AnalysisFacade,
    private val analysisStatusFacade: AnalysisStatusFacade,
    private val rankingRebuildFacade: RankingRebuildFacade,
    private val resultFacade: ResultFacade,
    private val participantFacade: ParticipantFacade,
    private val scoreClient: ScoreClient,
    private val clock: MutableClock,
    private val analysisJobRepository: AnalysisJobRepository,
    private val assessmentRepository: AssessmentRepository,
    private val promptRepository: PromptRepository,
    private val aiUsageDayRepository: AiUsageDayRepository,
    private val aiBudgetService: AiBudgetService,
    private val scoreCacheRepository: ScoreCacheRepository,
    private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        analysisJobRepository.deleteAll()
        aiUsageDayRepository.deleteAll()
        scoreCacheRepository.deleteAll()
        promptRepository.deleteAll()
        promptRepository.save(Prompt.initial(PromptName.SCORE, PROMPT, OPEN_TIME))
        clock.moveTo(OPEN_TIME)
        aiBudgetService.recordSuccess()
        given(scoreClient.isEnabled()).willReturn(true)
        given(scoreClient.cacheKey(anyDigest(), anyInt())).willReturn(CACHE_KEY)
        given(scoreClient.estimateUsage(anyChunk(), anyString())).willReturn(ESTIMATE)
    }

    @Test
    fun `재사용이 꺼져 있으면 같은 채점 입력으로 다시 내도 새 평가를 저장하되 점수는 처음 받은 값을 그대로 쓰고 순위는 한 번만 센다`() {
        given(scoreClient.requestAnswer(anyChunk(), anyString())).willReturn(answerOf(FIRST_SCORE), answerOf(SECOND_SCORE))
        val participantId = registerParticipant()
        val first = submitAnalysis(participantId)
        analysisWorkerFacade.processNextJob()
        val firstStatus = rankedStatus(first)
        val firstScore = scoreOf(participantId)
        clock.moveTo(OPEN_TIME.plus(Duration.ofMinutes(1)))
        val second = submitAnalysis(participantId)

        analysisWorkerFacade.processNextJob()

        val secondStatus = rankedStatus(second)
        assertEquals("SUCCEEDED", secondStatus.status)
        assertNotEquals(firstStatus.assessmentId, assertNotNull(secondStatus.assessmentId))
        verify(scoreClient, times(1)).requestAnswer(anyChunk(), anyString())
        assertEquals(storedDigest(first), storedDigest(second))
        val latest = resultFacade.getMyResult(MyResultCommand(participantId))
        assertEquals(firstScore, latest.scoreHundredths)
        assertEquals(1, latest.rank)
        assertEquals(1, assessmentRepository.findLatestForEachUser().count { assessment -> assessment.userId == participantId.toString() })
    }

    @Test
    fun `다른 닉네임으로 같은 파일을 내도 점수는 처음 받은 값과 같고 순위표에는 가장 최근 한 줄만 남는다`() {
        given(scoreClient.requestAnswer(anyChunk(), anyString())).willReturn(answerOf(FIRST_SCORE), answerOf(SECOND_SCORE))
        val earlierNickname = registerParticipant()
        rankedStatus(submitAnalysis(earlierNickname).also { analysisWorkerFacade.processNextJob() })
        clock.moveTo(OPEN_TIME.plus(Duration.ofMinutes(1)))
        val laterNickname = registerParticipant()
        val later = submitAnalysis(laterNickname)

        analysisWorkerFacade.processNextJob()

        assertEquals("SUCCEEDED", rankedStatus(later).status)
        verify(scoreClient, times(1)).requestAnswer(anyChunk(), anyString())
        assertEquals(scoreOf(earlierNickname), scoreOf(laterNickname))
        assertEquals(1, resultFacade.getMyResult(MyResultCommand(laterNickname)).rank)
        val merged = resultFacade.getMyResult(MyResultCommand(earlierNickname))
        assertEquals(1, merged.rank, "합쳐진 앞 닉네임은 순위표에는 없고 결과 화면에만 같은 순위를 받는다")
        assertFalse(merged.rankingPending)
    }

    @Test
    fun `참가자를 지운 뒤 새 참가자로 같은 파일을 내도 AI가 다른 점수를 줄 수 있는데도 점수 캐시로 같은 총점과 유형과 항목 점수를 준다`() {
        given(scoreClient.requestAnswer(anyChunk(), anyString())).willReturn(answerOf(FIRST_SCORES), answerOf(SECOND_SCORES))
        val deleted = registerParticipant()
        rankedStatus(submitAnalysis(deleted).also { analysisWorkerFacade.processNextJob() })
        val firstView = scoreViewOf(deleted)
        participantFacade.deleteMyData(DeleteParticipantCommand(deleted))
        assertTrue(assessmentRepository.findAll().none { assessment -> assessment.userId == deleted.toString() }, "참가자를 지우면 평가도 지워진다")
        clock.moveTo(OPEN_TIME.plus(Duration.ofMinutes(1)))
        val fresh = registerParticipant()

        assertEquals("SUCCEEDED", rankedStatus(submitAnalysis(fresh).also { analysisWorkerFacade.processNextJob() }).status)

        verify(scoreClient, times(1)).requestAnswer(anyChunk(), anyString())
        assertEquals(firstView, scoreViewOf(fresh))
        assertEquals(1, scoreCacheRepository.count())
    }

    @Test
    fun `점수 캐시에는 해시와 숫자와 항목 키만 있고 대화 원문은 없으며 참가자를 지워도 원문 흔적이 남지 않는다`() {
        given(scoreClient.requestAnswer(anyChunk(), anyString())).willReturn(answerOf(FIRST_SCORES))
        val participantId = registerParticipant()
        rankedStatus(submitAnalysis(participantId).also { analysisWorkerFacade.processNextJob() })
        participantFacade.deleteMyData(DeleteParticipantCommand(participantId))

        val rows = jdbcTemplate.queryForList("SELECT * FROM score_caches")
        val row = rows.single()
        assertEquals(CACHE_COLUMNS, row.keys.map { column -> column.lowercase() }.toSet())
        assertTrue(Regex("[0-9a-f]{64}").matches(row.getValue("digest_hash").toString()), "열쇠는 SHA-256 해시다")
        val stored = rows.toString()
        assertFalse(SAMPLE_TEXT in stored || "고마웠어" in stored, stored)
        assertTrue(Regex("""\[[0-9.,]+]""").matches(row.getValue("components").toString()))
        val leftovers = jdbcTemplate.queryForList(TEXT_TRACE_SQL, Int::class.java).single()
        assertEquals(0, leftovers, "지운 참가자의 작업·평가에 원문이 남지 않는다")
    }

    /** 같은 입력이면 같아야 하는 결과 화면 값(총점, 판정, 유형, 항목 점수, 근거 부족 항목, 총점 공식). 순위·시각·ID는 뺀다. */
    private fun scoreViewOf(participantId: UUID): List<Any?> {
        val result = resultFacade.getMyResult(MyResultCommand(participantId))
        return listOf(result.scoreHundredths, result.verdict, result.archetypeCode, result.dimensionBars, result.lowConfidenceDimensions, result.scoreFormula)
    }

    private fun scoreOf(participantId: UUID): Int = resultFacade.getMyResult(MyResultCommand(participantId)).scoreHundredths

    private fun storedDigest(job: AnalysisJobCommand): String =
        assertNotNull(analysisJobRepository.findById(job.jobId.toString()).orElseThrow().digestHash)

    private fun registerParticipant(): UUID =
        participantFacade.register(RegisterParticipantCommand(uniqueNickname(), REGION_CODE)).id

    private fun submitAnalysis(participantId: UUID): AnalysisJobCommand {
        val occurredAt = OPEN_TIME.minus(Duration.ofDays(1))
        val events = AnalysisEventCommands(
            List(EVENT_COUNT) { index ->
                AnalysisEventCommand(occurredAt.minus(Duration.ofHours(EVENT_SPACING_HOURS * index)), "$SAMPLE_TEXT $index")
            },
        )
        val command = SubmitAnalysisCommand(participantId, "key-" + UUID.randomUUID(), DataSource.KAKAO.name, events)
        return AnalysisJobCommand(participantId, UUID.fromString(analysisFacade.submit(command).id))
    }

    /** 항목마다 [scores] 점수이고 근거는 첫 표본 줄인 답. */
    private fun answerOf(scores: List<String>): ScoreAnswer =
        ScoreAnswer.of(scores.map(::BigDecimal), List(DIMENSION_COUNT) { listOf(1) }, "test", USAGE)

    /** 모든 항목이 [score]점이고 근거는 첫 표본 줄인 답. */
    private fun answerOf(score: Int): ScoreAnswer =
        ScoreAnswer.of(List(DIMENSION_COUNT) { BigDecimal(score) }, List(DIMENSION_COUNT) { listOf(1) }, "test", USAGE)

    /** Kotlin의 null 불가 매개변수에도 쓸 수 있도록 매처를 등록한 뒤 null 대신 빈 제출의 채점 입력을 돌려준다. */
    private fun anyDigest(): ScoringDigest =
        any(ScoringDigest::class.java) ?: AnalysisSubmission(DataSource.KAKAO, AnalysisEvents(emptyList())).toScoringDigest()

    /** 매처를 등록한 뒤 null 대신 빈 제출 전체를 한 구간으로 돌려준다. */
    private fun anyChunk(): ScoringChunk = any(ScoringChunk::class.java) ?: ScoringChunk(TranscriptTurns(emptyList()), 1, 0, 0)

    /** 쌓인 순위 다시 계산 요청을 처리한 뒤 작업 상태를 읽는다. 성공한 작업은 순위에 반영돼야 SUCCEEDED다. */
    private fun rankedStatus(command: AnalysisJobCommand): AnalysisStatusResult {
        rankingRebuildFacade.rebuildIfRequested()
        return analysisStatusFacade.getStatus(command)
    }

    companion object {
        private const val EVENT_COUNT = 20

        /** 대화문에서 한 줄로 이어지지 않게 이벤트 사이를 3시간보다 넓게 띄운다. */
        private const val EVENT_SPACING_HOURS = 4L
        private const val SAMPLE_TEXT = "오늘 정말 고마웠어 덕분에 힘이 났어"
        private const val CACHE_KEY = "같은 채점 입력"
        private const val PROMPT = "채점 프롬프트 1판"
        private const val DIMENSION_COUNT = 4
        private const val FIRST_SCORE = 100
        private const val SECOND_SCORE = 40
        private val FIRST_SCORES = listOf("71.3", "66.45", "58.05", "62.9")
        private val SECOND_SCORES = listOf("52.1", "48.7", "60.25", "44.4")
        private val CACHE_COLUMNS = setOf(
            "digest_hash", "score_hundredths", "components", "raw_components", "low_confidence", "playfulness", "score_before_hundredths", "created_at",
        )
        private const val TEXT_TRACE_SQL =
            "SELECT (SELECT COUNT(*) FROM analysis_jobs WHERE payload LIKE '%고마웠어%') + (SELECT COUNT(*) FROM assessments WHERE quote LIKE '%고마웠어%')"
        private val USAGE = ModelUsage(4_000, 90, "end_turn")
        private val ESTIMATE = ModelUsage(40_000, 250, "ESTIMATE")
        private val OPEN_TIME: Instant = Instant.parse("2099-11-01T00:00:00Z")
    }
}
