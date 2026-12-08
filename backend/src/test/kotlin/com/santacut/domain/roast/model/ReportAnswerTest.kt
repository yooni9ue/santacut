package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 장문 보고서 응답 검증: 일곱 절, 문단 수·길이, 인용은 본인 줄 번호로만, 입력에 없는 큰 숫자·되풀이·가림 표시·빈 말 절은 떨어진다. */
class ReportAnswerTest {
    private val answer: ReportAnswer by lazy { TestRoasts.mapper.readValue(Files.readString(FIXTURE), ReportAnswer::class.java) }
    private val grounds = ReportGrounds(LINES::get, { null }, ReportGrounds.numbersIn(INPUT_NUMBERS))

    @Test
    fun `일곱 절을 갖춘 보고서는 통과하고 절 제목은 서버가 붙이며 인용 글은 줄 번호로 서버가 채운다`() {
        val report = assertNotNull(answer.review(grounds).report, answer.review(grounds).reason)

        assertEquals(ReportSectionKind.keys(), report.sections.map(RoastReportSection::key))
        assertEquals(ReportSectionKind.entries.map(ReportSectionKind::heading), report.sections.map(RoastReportSection::heading))
        val scenes = report.sections.single { section -> section.key == ReportSectionKind.SCENES.key }
        assertEquals(listOf(LINES.getValue(1), LINES.getValue(3)), scenes.quotes.map(RoastReportQuote::text))
        assertEquals(scenes.paragraphs.size, scenes.quotes.size)
        assertTrue(report.length() in 2000..6500, report.length().toString())
    }

    @Test
    fun `절이 빠지거나 문단이 하나뿐이거나 숫자도 인용도 없는 절은 떨어진다`() {
        val missing = answer.copy(sections = answer.sections.filterNot { section -> section.key == ReportSectionKind.ROLE.key })
        val single = answer.withSection(ReportSectionKind.ROLE) { section -> section.copy(paragraphs = section.paragraphs.take(1)) }
        val empty = answer.withSection(ReportSectionKind.ROLE) { section -> section.copy(paragraphs = listOf("$FILLER 대상자는 방에서 늘 성실한 모습을 보였다.", "$FILLER 대상자는 다른 사람의 말을 끝까지 들어 주었다.")) }

        assertEquals("section_keys", missing.review(grounds).reason)
        assertEquals("role:paragraphs", single.review(grounds).reason)
        assertEquals("role:no_evidence", empty.review(grounds).reason)
    }

    @Test
    fun `주요 장면은 보여 줄 수 없는 줄의 인용을 그 문단과 함께 빼고 두 장면보다 적으면 떨어진다`() {
        val oneBad = answer.withSection(ReportSectionKind.SCENES) { section ->
            section.copy(paragraphs = section.paragraphs + section.paragraphs.first().replace("첫 장면", "세 번째 장면"), quotes = section.quotes + ReportAnswerQuote(UNKNOWN_LINE, "모름"))
        }
        val tooFew = answer.withSection(ReportSectionKind.SCENES) { section -> section.copy(quotes = listOf(section.quotes.first(), ReportAnswerQuote(UNKNOWN_LINE, null))) }

        val kept = assertNotNull(oneBad.review(grounds).report, oneBad.review(grounds).reason)
        assertEquals(2, kept.sections.single { section -> section.key == ReportSectionKind.SCENES.key }.quotes.size)
        assertEquals("scenes:quotes", tooFew.review(grounds).reason)
    }

    @Test
    fun `입력에 없는 큰 숫자를 쓰면 떨어지고 작은 셈말과 연도는 따지지 않는다`() {
        val invented = answer.withSection(ReportSectionKind.OVERVIEW) { section -> section.copy(paragraphs = section.paragraphs + "대상자는 올해 4,821번 방을 열어 대화를 확인한 것으로 보이며, 감사팀은 이 숫자를 대상자의 성실함을 보여 주는 가장 강한 근거로 본다.") }
        val small = answer.withSection(ReportSectionKind.OVERVIEW) { section -> section.copy(paragraphs = section.paragraphs + "감사팀은 2026년 한 해 동안 대상자의 습관 세 가지를 따로 골라 두 번씩 다시 읽었고, 그 결과가 앞의 판단과 같다는 점을 확인했다.") }

        assertEquals("number:4821", invented.review(grounds).reason)
        assertNull(small.review(grounds).reason)
    }

    @Test
    fun `같은 문장을 되풀이하거나 가림 표시를 옮기거나 상대 이름 꼴 낱말을 쓰면 떨어진다`() {
        val repeated = answer.withSection(ReportSectionKind.ADVICE) { section -> section.copy(paragraphs = section.paragraphs + answer.sections.first().paragraphs.first()) }
        val marked = answer.withSection(ReportSectionKind.ADVICE) { section -> section.copy(paragraphs = section.paragraphs + "[다른 사람] 쪽 반응을 보면 대상자의 제안은 대체로 받아들여졌고, 모임은 대상자가 정한 날짜에 그대로 열린 경우가 많았던 것으로 보인다.") }
        val named = ReportGrounds(LINES::get, { text -> "김민수".takeIf { it in text } }, grounds.numbers)
        val withName = answer.withSection(ReportSectionKind.ADVICE) { section -> section.copy(paragraphs = section.paragraphs + "김민수 같은 다른 사람에게 일을 한 가지씩 맡겨 보면 대상자의 짐이 한결 가벼워지고, 모임 준비도 더 빨리 끝날 것으로 보인다.") }

        assertEquals("repeat", repeated.review(grounds).reason)
        assertEquals("marker", marked.review(grounds).reason)
        assertEquals("partner_name", withName.review(named).reason)
    }

    @Test
    fun `건강·돈 사정이 드러나는 문장은 보고서를 떨어뜨리지 않고 그 문장만 뺀다`() {
        val sensitive = answer.withSection(ReportSectionKind.ROLE) { section ->
            section.copy(paragraphs = listOf(section.paragraphs.first() + " 대상자는 병원 진료 일정도 방에 자주 공유했다.") + section.paragraphs.drop(1))
        }

        val report = assertNotNull(sensitive.review(grounds).report, sensitive.review(grounds).reason)
        assertFalse(report.sections.flatMap(RoastReportSection::paragraphs).any { paragraph -> "병원" in paragraph })
    }

    @Test
    fun `전체 길이가 범위보다 짧으면 떨어진다`() {
        val short = answer.copy(sections = answer.sections.map { section -> section.copy(paragraphs = section.paragraphs.map { paragraph -> paragraph.take(SHORT_PARAGRAPH) }) })

        assertEquals("total_length", short.review(grounds).reason)
    }

    private fun ReportAnswer.withSection(kind: ReportSectionKind, change: (ReportAnswerSection) -> ReportAnswerSection): ReportAnswer =
        copy(sections = sections.map { section -> if (section.key == kind.key) change(section) else section })

    companion object {
        private val FIXTURE: Path = Path.of("src/test/resources/fixtures/recap-report/answer.json")
        private val LINES = mapOf(
            1 to "이번 주 금요일 다 모여 ㄱㄱ 장소는 내가 잡을게", 2 to "화이팅 내일 발표 잘할 거야", 3 to "고마워 진짜 덕분에 살았다", 4 to "늦으면 먼저 시작해 나도 곧 가",
        )
        private const val UNKNOWN_LINE = 99

        /** 픽스처 보고서가 쓰는 숫자가 모두 든 입력 글(합성). */
        private const val INPUT_NUMBERS = "3,412개 23일 349개 73.90 65 +8.90 '고마워' 53번 '화이팅' 18번 82 76 70 64 30 25 20"
        private const val FILLER = "감사팀이 보기에 대상자의 역할은 분명했고 방의 흐름을 이끄는 쪽에 가까웠으며 다른 사람들도 그 흐름을 자연스럽게 따랐다고 판단한다"
        private const val SHORT_PARAGRAPH = 70
    }
}
