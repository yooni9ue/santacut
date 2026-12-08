package com.santacut.application.roast.runner

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ModelUsage
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.global.exception.ErrorCode
import com.santacut.domain.global.exception.SantaCutException
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.prompt.model.PromptName
import com.santacut.domain.prompt.service.PromptService
import com.santacut.domain.roast.model.ReportDraft
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.model.RoastPlan
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.model.RoastSlots
import com.santacut.domain.roast.model.StatCardHint
import com.santacut.domain.roast.model.StatCardHints
import com.santacut.domain.roast.service.RecapReportService
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.client.ScriptedChatModel
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.springframework.ai.chat.client.ChatClient
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.concurrent.CompletableFuture
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 장문 보고서 실행기의 다시 부르기: 첫 호출이 떨어지거나 실패하면 같은 입력으로 전체를 한 번 더 부르고, 그때도 비용을 따로 예약한다.
 * 통과한 보고서의 윤문: 윤문본이 검증을 통과하면 바꿔 쓰고, 떨어지거나 실패하면 원본을 쓴다. 다시 부르기 테스트는 윤문을 끄고 본다.
 * 채팅 모델 경계를 정해 둔 답(합성 보고서 픽스처)으로 바꿔 끼워 본다.
 */
class RecapReportRunnerTest {
    private val brief = briefOf(
        7390, listOf(phrase("gomawo", "고마워", "53번"), phrase("hwaiting", "화이팅", "18번")), LINES, RoastSlots(1, 1, 0),
        quotes = listOf("고마워", "화이팅"), transcript = true, partners = 4, statCards = STAT_CARDS,
        dimensions = ScoreComponents(listOf(82, 76, 70, 64).map(::BigDecimal)),
    )
    private val plan = RoastPlan("job", RoastDraft("{}", null, ""), brief)
    private var bookings = 0
    private val spending: (ModelUsage, ((ModelUsage) -> Unit) -> ReportDraft?) -> ReportDraft? = { _, calls ->
        bookings++
        calls { }
    }

    private fun runnerOf(model: ScriptedChatModel, properties: RoastModelProperties = NO_POLISH): RecapReportRunner {
        val service = RecapReportService(
            mock(RoastRepository::class.java), RoastClient(ChatClient.builder(model), properties), TestRoasts.catalog, TestRoasts.dossier, TestRecapStats.copy,
            TestRoasts.mapper, properties,
        )
        val prompts = mock(PromptService::class.java)
        given(prompts.latest(PromptName.RECAP_REPORT)).willReturn(Prompt.initial(PromptName.RECAP_REPORT, "보고서 프롬프트", Instant.EPOCH))
        given(prompts.latest(PromptName.RECAP_REPORT_POLISH)).willReturn(Prompt.initial(PromptName.RECAP_REPORT_POLISH, "윤문 프롬프트", Instant.EPOCH))
        return RecapReportRunner(service, prompts)
    }

    private fun run(runner: RecapReportRunner, spend: (ModelUsage, ((ModelUsage) -> Unit) -> ReportDraft?) -> ReportDraft? = spending): RoastReport? = try {
        runner.await(runner.start(plan, null, CompletableFuture.completedFuture(Unit), spend), "job")
    } finally {
        runner.destroy()
    }

    @Test
    fun `첫 보고서가 검증에 떨어지거나 호출이 실패하면 같은 입력으로 한 번 더 부르고 비용도 다시 예약한다`() {
        listOf(REJECTED, ScriptedChatModel.FAIL, "읽을 수 없는 답").forEach { first ->
            bookings = 0
            val model = ScriptedChatModel(listOf(first, Files.readString(FIXTURE)))

            assertNotNull(run(runnerOf(model)), first)

            assertEquals(2, model.userTexts.size, first)
            assertEquals(model.userTexts[0], model.userTexts[1], "다시 부를 때도 같은 입력이다")
            assertEquals(2, bookings, first)
        }
    }

    @Test
    fun `두 번 다 떨어지면 세 번째는 부르지 않고 보고서 없이 둔다`() {
        val model = ScriptedChatModel(listOf(REJECTED))

        assertNull(run(runnerOf(model)))

        assertEquals(2, model.userTexts.size)
        assertEquals(2, bookings)
    }

    @Test
    fun `최대 시도가 1이면 다시 부르지 않는다`() {
        val model = ScriptedChatModel(listOf(REJECTED, Files.readString(FIXTURE)))

        assertNull(run(runnerOf(model, RoastModelProperties(reportMaxAttempts = 1, reportPolishEnabled = false))))

        assertEquals(1, model.userTexts.size)
    }

    @Test
    fun `예산에 막히면 다시 부르지 않는다`() {
        val model = ScriptedChatModel(listOf(Files.readString(FIXTURE)))

        val report = run(runnerOf(model)) { _, _ ->
            bookings++
            throw SantaCutException(ErrorCode.AI_BUDGET_EXCEEDED)
        }

        assertNull(report)
        assertEquals(1, bookings)
        assertEquals(0, model.userTexts.size)
    }

    @Test
    fun `윤문본이 짜임을 지키고 검증을 통과하면 윤문본으로 바꿔 쓰고 윤문도 비용을 따로 예약한다`() {
        val answer = Files.readString(FIXTURE)
        val model = ScriptedChatModel(listOf(answer, answer.replace(TITLE, POLISHED_TITLE)))

        val report = assertNotNull(run(runnerOf(model, RoastModelProperties())))

        assertEquals(POLISHED_TITLE, report.title)
        assertEquals(2, model.userTexts.size)
        listOf("\"summary_points\"", "\"line_id\"", TITLE).forEach { key -> assertTrue(key in model.userTexts[1], key) }
        assertEquals(2, bookings)
    }

    @Test
    fun `윤문본이 검증에 떨어지거나 짜임이 다르거나 호출이 실패하면 원본 보고서를 쓴다`() {
        val answer = Files.readString(FIXTURE)
        val shifted = answer.replace(TITLE, POLISHED_TITLE).replace("\"line_id\": 1,", "\"line_id\": 5,")
        listOf(REJECTED, ScriptedChatModel.FAIL, "읽을 수 없는 답", shifted).forEach { polished ->
            val model = ScriptedChatModel(listOf(answer, polished))

            val report = assertNotNull(run(runnerOf(model, RoastModelProperties())), polished)

            assertEquals(TITLE, report.title, polished)
            assertEquals(2, model.userTexts.size, polished)
        }
    }

    @Test
    fun `윤문이 꺼져 있으면 윤문 호출 없이 원본을 쓴다`() {
        val model = ScriptedChatModel(listOf(Files.readString(FIXTURE)))

        assertEquals(TITLE, assertNotNull(run(runnerOf(model, RoastModelProperties(reportPolishEnabled = false)))).title)

        assertEquals(1, model.userTexts.size)
    }

    companion object {
        private val NO_POLISH = RoastModelProperties(reportPolishEnabled = false)
        private const val TITLE = "'고마워' 장인의 밤 11시 소집 판결문"
        private const val POLISHED_TITLE = "밤 11시 소집령 상습 발령자 판결문"
        private val FIXTURE: Path = Path.of("src/test/resources/fixtures/recap-report/answer.json")
        private const val REJECTED = "{\"title\":\"짧음\",\"summary\":\"\",\"sections\":[]}"
        private val STAT_CARDS = StatCardHints(
            listOf(
                StatCardHint("NUMBERS", "message_count", "3,412개", "방 평균의 2.4배", "최장 23일 연속 단톡 출근"),
                StatCardHint("TIME", "peak_hour", "밤 11시", "보통 사람의 5.2배", "밤 11시에만 349개 보냄"),
            ),
        )
        private val LINES = listOf(
            "이번 주 금요일 다 모여 ㄱㄱ 장소는 내가 잡을게", "화이팅 내일 발표 잘할 거야", "고마워 진짜 덕분에 살았다", "늦으면 먼저 시작해 나도 곧 가",
            "다음 주 일정 표 만들어서 올려 둘게", "오늘도 다들 수고 많았어 푹 쉬어",
        )
    }
}
