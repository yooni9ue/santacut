package com.santacut.domain.roast.service

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.prompt.model.PromptName
import com.santacut.domain.roast.model.ReportSectionGroup
import com.santacut.domain.roast.model.ReportSectionKind
import com.santacut.domain.roast.model.RoastReportQuote
import com.santacut.domain.roast.model.RoastReportSection
import com.santacut.domain.roast.model.RoastSlots
import com.santacut.domain.roast.model.StatCardHint
import com.santacut.domain.roast.model.StatCardHints
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.client.ScriptedChatModel
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.springframework.ai.chat.client.ChatClient
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 장문 보고서 호출 흐름: 작가와 같은 가린 재료에 항목 점수를 더한 입력을 한 번 보내고, 응답을 검증해 통과한 보고서만 돌려준다.
 * 채팅 모델 경계를 정해 둔 답(합성 보고서 픽스처)으로 바꿔 끼워 본다.
 */
class RecapReportServiceTest {
    private val brief = briefOf(
        GIFT, listOf(phrase("gomawo", "고마워", "53번"), phrase("hwaiting", "화이팅", "18번")), LINES, RoastSlots(1, 1, 0),
        quotes = listOf("고마워", "화이팅"), transcript = true, partners = 4, statCards = STAT_CARDS,
        dimensions = ScoreComponents(DIMENSIONS.map(::BigDecimal)),
    )
    private val prompt = Prompt.initial(PromptName.RECAP_REPORT, "보고서 프롬프트", Instant.EPOCH)

    private fun serviceOf(model: ScriptedChatModel, properties: RoastModelProperties = RoastModelProperties()): RecapReportService = RecapReportService(
        mock(RoastRepository::class.java), RoastClient(ChatClient.builder(model), properties), TestRoasts.catalog, TestRoasts.dossier, TestRecapStats.copy,
        TestRoasts.mapper, properties, Clock.systemUTC(),
    )

    @Test
    fun `보고서 입력은 항목 점수와 판정, 기록 카드 사실, 본인 말풍선을 싣고 응답을 검증해 인용을 본인 줄로 채운다`() {
        val model = ScriptedChatModel(listOf(Files.readString(FIXTURE)))
        val service = serviceOf(model)
        val usages = mutableListOf<Long>()

        val report = assertNotNull(service.ask(service.input(brief, null), brief, prompt, "job") { usage -> usages += usage.inputTokens }).report

        val sent = model.userTexts.single()
        listOf("\"dimensions\"", "\"care_empathy\"", "\"verdict\"", "\"cut\":65", "\"stat_cards\"", "\"transcript\"", "\"chips\"", "\"participant_count\":5").forEach { key ->
            assertTrue(key in sent, key)
        }
        assertFalse("\"verdict_template\"" in sent, "작가 전용 틀은 보고서 입력에 싣지 않는다")
        assertEquals(ReportSectionKind.keys(), report.sections.map(RoastReportSection::key))
        assertEquals(listOf(LINES[0], LINES[2]), report.sections.single { section -> section.key == "scenes" }.quotes.map(RoastReportQuote::text))
        assertEquals(1, usages.size)
    }

    @Test
    fun `묶음 입력 JSON은 그 묶음 유행어 몫을 slang_pool로 싣고 한 번 쓰기는 팔레트 전부를 싣는다`() {
        val service = serviceOf(ScriptedChatModel(listOf("{}")))
        val input = service.input(brief, null)

        assertFalse("\"slang_pool\"" in TestRoasts.mapper.writeValueAsString(input), "몫을 정하기 전 입력에는 싣지 않는다")
        (ReportSectionGroup.entries + null).forEach { group ->
            val sent = TestRoasts.mapper.readTree(TestRoasts.mapper.writeValueAsString(service.inputFor(input, group)))
            val pool = sent.path("slang_pool").values().map { slang -> slang.asString() }
            assertEquals(group?.slangPool ?: ReportSectionGroup.SLANG_PALETTE, pool, group?.name ?: "전체")
        }
    }

    @Test
    fun `호출이 실패하거나 읽을 수 없는 답이거나 검증에 떨어지면 보고서 없이 null이다`() {
        listOf(ScriptedChatModel.FAIL, "읽을 수 없는 답", "{\"title\":\"짧음\",\"summary\":\"\",\"sections\":[]}").forEach { reply ->
            val service = serviceOf(ScriptedChatModel(listOf(reply)))

            assertNull(service.ask(service.input(brief, null), brief, prompt, "job") { }, reply)
        }
    }

    @Test
    fun `보고서 호출은 설정과 작가 모델이 모두 켜져 있을 때만 켜진다`() {
        val model = ScriptedChatModel(listOf("{}"))

        assertTrue(serviceOf(model).isEnabled())
        assertFalse(serviceOf(model, RoastModelProperties(reportEnabled = false)).isEnabled())
        assertFalse(serviceOf(model, RoastModelProperties(model = "")).isEnabled())
    }

    companion object {
        private const val GIFT = 7390
        private val DIMENSIONS = listOf(82, 76, 70, 64)
        private val FIXTURE: Path = Path.of("src/test/resources/fixtures/recap-report/answer.json")
        private val LINES = listOf("이번 주 금요일 다 모여 ㄱㄱ 장소는 내가 잡을게", "화이팅 내일 발표 잘할 거야", "고마워 진짜 덕분에 살았다", "늦으면 먼저 시작해 나도 곧 가")
        private val STAT_CARDS = StatCardHints(
            listOf(
                StatCardHint("NUMBERS", "message_count", "3,412개", "방 평균의 2.4배", "최장 23일 연속 단톡 출근"),
                StatCardHint("TIME", "peak_hour", "밤 11시", "보통 사람의 5.2배", "밤 11시에만 349개 보냄"),
            ),
        )
    }
}
