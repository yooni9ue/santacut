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
import com.santacut.domain.roast.model.ReportAnswer
import com.santacut.domain.roast.model.ReportGrouping
import com.santacut.domain.roast.model.ReportDraft
import com.santacut.domain.roast.model.ReportPart
import com.santacut.domain.roast.model.ReportSectionGroup
import com.santacut.domain.roast.model.ReportSectionKind
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.model.RoastPlan
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.model.RoastSlots
import com.santacut.domain.roast.model.StatCardHint
import com.santacut.domain.roast.model.StatCardHints
import com.santacut.domain.roast.service.RecapReportService
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.client.RoutedChatModel
import com.santacut.infrastructure.roast.client.ScriptedChatModel
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.model.ChatModel
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Collections
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 장문 보고서 실행기의 다시 부르기: 첫 호출이 떨어지거나 실패하면 같은 입력으로 전체를 한 번 더 부르고, 그때도 비용을 따로 예약한다.
 * 통과한 보고서의 윤문: 윤문본이 검증을 통과하면 바꿔 쓰고, 떨어지거나 실패하거나 윤문 상한을 넘기면 원본을 쓴다. 기본 설정은 검증이 문장을 뺀 몫만 윤문한다.
 * 다시 부르기 테스트는 윤문을 끄고 본다.
 * 채팅 모델 경계를 정해 둔 답(합성 보고서 픽스처)으로 바꿔 끼워 본다. 위 흐름은 나눠 쓰기를 끈 한 번 쓰기로 본다.
 * 나눠 쓰기: 세 묶음을 같은 입력(쓸 절만 다르다)으로 부르고 끝난 묶음을 넘기며, 한 묶음이 실패해도 다른 묶음은 넘긴다. 묶음마다 비용을 묶음 몫으로 예약한다.
 */
class RecapReportRunnerTest {
    private val brief = briefOf(
        7390, listOf(phrase("gomawo", "고마워", "53번"), phrase("hwaiting", "화이팅", "18번")), LINES, RoastSlots(1, 1, 0),
        quotes = listOf("고마워", "화이팅"), transcript = true, partners = 4, statCards = STAT_CARDS,
        dimensions = ScoreComponents(listOf(82, 76, 70, 64).map(::BigDecimal)),
    )
    private val plan = RoastPlan("job", RoastDraft("{}", null, ""), brief)
    private val booked = AtomicInteger()
    private val bookings: Int get() = booked.get()
    private val spending: (ModelUsage, ((ModelUsage) -> Unit) -> ReportDraft?) -> ReportDraft? = { _, calls ->
        booked.incrementAndGet()
        calls { }
    }

    private fun runnerOf(model: ChatModel, properties: RoastModelProperties = NO_POLISH): RecapReportRunner {
        val service = RecapReportService(
            mock(RoastRepository::class.java), RoastClient(ChatClient.builder(model), properties), TestRoasts.catalog, TestRoasts.dossier, TestRecapStats.copy,
            TestRoasts.mapper, properties, Clock.systemUTC(),
        )
        val prompts = mock(PromptService::class.java)
        given(prompts.latest(PromptName.RECAP_REPORT)).willReturn(Prompt.initial(PromptName.RECAP_REPORT, "보고서 프롬프트", Instant.EPOCH))
        given(prompts.latest(PromptName.RECAP_REPORT_POLISH)).willReturn(Prompt.initial(PromptName.RECAP_REPORT_POLISH, "윤문 프롬프트", Instant.EPOCH))
        return RecapReportRunner(service, prompts)
    }

    private fun run(runner: RecapReportRunner, spend: (ModelUsage, ((ModelUsage) -> Unit) -> ReportDraft?) -> ReportDraft? = spending): RoastReport? =
        runParts(runner, spend).singleOrNull()?.report

    /** 보고서를 끝까지 돌리고 넘겨받은 몫을 받은 순서대로 돌려준다. */
    private fun runParts(runner: RecapReportRunner, spend: (ModelUsage, ((ModelUsage) -> Unit) -> ReportDraft?) -> ReportDraft? = spending): List<ReportPart> {
        val parts = Collections.synchronizedList(mutableListOf<ReportPart>())
        try {
            runner.await(runner.start(plan, null, CompletableFuture.completedFuture(Unit), spend) { part -> parts += part }, "job")
        } finally {
            runner.destroy()
        }
        return parts.toList()
    }

    @Test
    fun `첫 보고서가 검증에 떨어지거나 호출이 실패하면 같은 입력으로 한 번 더 부르고 비용도 다시 예약한다`() {
        listOf(REJECTED, ScriptedChatModel.FAIL, "읽을 수 없는 답").forEach { first ->
            booked.set(0)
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

        assertNull(run(runnerOf(model, RoastModelProperties(reportMaxAttempts = 1, reportPolishEnabled = false, reportParallelEnabled = false))))

        assertEquals(1, model.userTexts.size)
    }

    @Test
    fun `예산에 막히면 다시 부르지 않는다`() {
        val model = ScriptedChatModel(listOf(Files.readString(FIXTURE)))

        val report = run(runnerOf(model)) { _, _ ->
            booked.incrementAndGet()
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

        val report = assertNotNull(run(runnerOf(model, WHOLE)))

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

            val report = assertNotNull(run(runnerOf(model, WHOLE)), polished)

            assertEquals(TITLE, report.title, polished)
            assertEquals(2, model.userTexts.size, polished)
        }
    }

    @Test
    fun `기본 설정은 검증이 문장을 빼지 않은 몫을 윤문 없이 원본으로 쓴다`() {
        val model = ScriptedChatModel(listOf(Files.readString(FIXTURE)))

        assertEquals(TITLE, assertNotNull(run(runnerOf(model, RoastModelProperties(reportParallelEnabled = false)))).title)

        assertEquals(1, model.userTexts.size)
        assertEquals(1, bookings)
    }

    @Test
    fun `기본 설정은 검증이 문장을 뺀 몫만 윤문한다`() {
        val answer = Files.readString(FIXTURE).replace(RULING_LAST_SENTENCE, "$RULING_LAST_SENTENCE $UNGROUNDED_SENTENCE")
        val model = ScriptedChatModel(listOf(answer, answer.replace(TITLE, POLISHED_TITLE)))

        val report = assertNotNull(run(runnerOf(model, RoastModelProperties(reportParallelEnabled = false))))

        assertEquals(POLISHED_TITLE, report.title)
        assertEquals(2, model.userTexts.size)
        assertFalse(UNGROUNDED_SENTENCE in report.toString(), "윤문본에서도 입력에 없는 숫자 문장은 빠진다")
    }

    @Test
    fun `윤문이 윤문 상한 안에 끝나지 않으면 기다리지 않고 원본을 쓴다`() {
        val answer = Files.readString(FIXTURE)
        val model = RoutedChatModel { text ->
            if (WRITE_SECTIONS.containsMatchIn(text)) answer else answer.replace(TITLE, POLISHED_TITLE).also { Thread.sleep(SLOW_POLISH_MILLIS) }
        }
        val properties = WHOLE.copy(reportPolishTimeout = Duration.ofMillis(200))

        val started = System.nanoTime()
        val report = assertNotNull(run(runnerOf(model, properties)))

        assertEquals(TITLE, report.title)
        assertTrue(Duration.ofNanos(System.nanoTime() - started) < Duration.ofMillis(SLOW_POLISH_MILLIS), "윤문 상한만큼만 기다린다")
    }

    @Test
    fun `윤문이 꺼져 있으면 윤문 호출 없이 원본을 쓴다`() {
        val model = ScriptedChatModel(listOf(Files.readString(FIXTURE)))

        assertEquals(TITLE, assertNotNull(run(runnerOf(model, NO_POLISH))).title)

        assertEquals(1, model.userTexts.size)
    }

    @Test
    fun `한 번 쓰기는 여섯 절을 모두 쓰게 하고 묶음 없는 몫 하나로 넘긴다`() {
        val model = ScriptedChatModel(listOf(Files.readString(FIXTURE)))

        val parts = runParts(runnerOf(model))

        assertNull(parts.single().group)
        assertEquals(ReportSectionKind.keys(), writeSectionsOf(model.userTexts.single()))
        assertEquals(ReportSectionGroup.SLANG_PALETTE, slangPoolOf(model.userTexts.single()), "한 번에 쓰면 유행어 팔레트 전부를 준다")
    }

    @Test
    fun `나눠 쓰기는 절마다 한 묶음씩 여섯 묶음을 같은 입력에 쓸 절만 바꿔 부르고 묶음마다 비용을 예약해 끝난 묶음을 넘긴다`() {
        val model = RoutedChatModel(::groupAnswer)

        val parts = runParts(runnerOf(model, PARALLEL))

        assertEquals(ReportGrouping.SECTION.groups.toSet(), parts.mapNotNull(ReportPart::group).toSet())
        parts.forEach { part ->
            val group = assertNotNull(part.group)
            val report = assertNotNull(part.report, group.name)
            assertEquals(group.keys(), report.sections.map { section -> section.key })
            assertEquals(group.writesHead, report.title.isNotEmpty(), group.name)
        }
        assertEquals(6, model.userTexts.size)
        assertEquals(1, model.userTexts.map { text -> text.replace(WRITE_SECTIONS, "").replace(SLANG_POOL, "") }.toSet().size, "쓸 절과 유행어 몫 말고는 같은 입력이다")
        model.userTexts.forEach { text ->
            val group = ReportSectionGroup.entries.single { candidate -> candidate.keys() == writeSectionsOf(text) }
            assertEquals(group.slangPool, slangPoolOf(text), "묶음마다 그 묶음 유행어 몫만 준다: ${group.name}")
        }
        assertEquals(6, bookings)
    }

    @Test
    fun `세 묶음 나누기를 고르면 예전처럼 세 묶음으로 부른다`() {
        val model = RoutedChatModel(::groupAnswer)

        val parts = runParts(runnerOf(model, RoastModelProperties(reportPolishEnabled = false, reportGrouping = ReportGrouping.TRIO.name)))

        assertEquals(ReportGrouping.TRIO.groups.toSet(), parts.mapNotNull(ReportPart::group).toSet())
        assertTrue(parts.all { part -> part.report != null })
        assertEquals(3, model.userTexts.size)
        assertEquals(3, bookings)
    }

    @Test
    fun `나눠 쓰기에서 한 묶음이 떨어지면 그 묶음만 다시 부르고 끝내 떨어지면 그 묶음만 빈 몫으로 넘긴다`() {
        val model = RoutedChatModel { text -> if (ReportSectionGroup.NAUGHTY.keys() == writeSectionsOf(text)) REJECTED else groupAnswer(text) }

        val parts = runParts(runnerOf(model, PARALLEL))

        assertNull(parts.single { part -> part.group == ReportSectionGroup.NAUGHTY }.report)
        assertTrue(parts.filter { part -> part.group != ReportSectionGroup.NAUGHTY }.all { part -> part.report != null })
        assertFalse(parts.single { part -> part.group == ReportSectionGroup.NAUGHTY }.dropsReport(), "판결 절이 아닌 묶음은 그 절만 빠진다")
        assertEquals(7, model.userTexts.size, "떨어진 묶음만 한 번 더 부른다")
        assertEquals(7, bookings)
    }

    @Test
    fun `나눠 쓰기에서 판결 절 묶음이 끝내 떨어지면 보고서 전체를 버리는 몫을 넘긴다`() {
        val model = RoutedChatModel { text -> if (ReportSectionGroup.RULING.keys() == writeSectionsOf(text)) REJECTED else groupAnswer(text) }

        val lead = runParts(runnerOf(model, PARALLEL)).single { part -> part.group == ReportSectionGroup.RULING }

        assertTrue(lead.dropsReport())
    }

    @Test
    fun `나눠 쓰기에서 예산에 막히면 묶음마다 다시 부르지 않고 빈 몫으로 넘긴다`() {
        val model = RoutedChatModel(::groupAnswer)

        val parts = runParts(runnerOf(model, PARALLEL)) { _, _ ->
            booked.incrementAndGet()
            throw SantaCutException(ErrorCode.AI_BUDGET_EXCEEDED)
        }

        assertTrue(parts.all { part -> part.report == null })
        assertTrue(parts.any { part -> part.group == ReportSectionGroup.RULING })
        assertEquals(0, model.userTexts.size)
        assertTrue(bookings in 1..6, bookings.toString())
    }

    @Test
    fun `나눠 쓰기의 윤문은 묶음마다 그 묶음만 보내고 윤문본을 쓴다`() {
        val model = RoutedChatModel { text -> if (WRITE_SECTIONS.containsMatchIn(text)) groupAnswer(text) else text.replace(TITLE, POLISHED_TITLE) }

        val parts = runParts(runnerOf(model, RoastModelProperties(reportPolishOnlyWhenTrimmed = false)))

        assertEquals(POLISHED_TITLE, assertNotNull(parts.single { part -> part.group == ReportSectionGroup.RULING }.report).title)
        val polishTexts = model.userTexts.filterNot(WRITE_SECTIONS::containsMatchIn)
        assertEquals(6, polishTexts.size)
        assertEquals(1, polishTexts.count { text -> "\"summary_points\"" in text }, "제목과 요약은 판결 묶음 윤문에만 보낸다")
        assertEquals(12, bookings)
    }

    /** 보고서 입력 [text]의 write_sections 묶음에 맞춘 픽스처 응답(그 묶음 절만, 제목과 요약은 판결 묶음만). */
    private fun groupAnswer(text: String): String {
        val keys = writeSectionsOf(text)
        val group = ReportSectionGroup.entries.single { candidate -> candidate.keys() == keys }
        val whole = TestRoasts.mapper.readValue(Files.readString(FIXTURE), ReportAnswer::class.java)
        val part = ReportAnswer(
            if (group.writesHead) whole.title else "", if (group.writesHead) whole.summaryPoints else emptyList(), whole.sections.filter { section -> section.key in keys },
        )
        return TestRoasts.mapper.writeValueAsString(part)
    }

    private fun writeSectionsOf(text: String): List<String> =
        WRITE_SECTIONS.find(text)?.groupValues?.get(1)?.split(",")?.map { key -> key.trim('"') } ?: emptyList()

    private fun slangPoolOf(text: String): List<String> =
        TestRoasts.mapper.readTree(text).path("slang_pool").values().map { slang -> slang.asString() }

    companion object {
        private val NO_POLISH = RoastModelProperties(reportPolishEnabled = false, reportParallelEnabled = false)
        private val WHOLE = RoastModelProperties(reportParallelEnabled = false, reportPolishOnlyWhenTrimmed = false)
        private val PARALLEL = RoastModelProperties(reportPolishEnabled = false)
        private val WRITE_SECTIONS = Regex("\"write_sections\":\\[([^\\]]*)]")
        private val SLANG_POOL = Regex("\"slang_pool\":\\[([^\\]]*)]")
        private const val TITLE = "'고마워' 장인의 밤 11시 소집 판결문"
        private const val POLISHED_TITLE = "밤 11시 소집령 상습 발령자 판결문"
        private val FIXTURE: Path = Path.of("src/test/resources/fixtures/recap-report/answer.json")
        private const val RULING_LAST_SENTENCE = "산타는 이분 이름 옆에 선물 도장을 큼직하게 찍었습니다."
        private const val UNGROUNDED_SENTENCE = "그해 방에 쌓인 말풍선은 987,654개였습니다."
        private const val SLOW_POLISH_MILLIS = 3_000L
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
