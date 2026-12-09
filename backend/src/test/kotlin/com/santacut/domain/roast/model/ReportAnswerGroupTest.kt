package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * 묶음으로 나눠 쓴 보고서: 묶음 응답은 그 묶음의 절만 같은 규칙으로 검사하고(제목·요약은 판결 묶음만), 길이·되풀이 검사도 묶음 안에서 한다.
 * 묶음을 합치면 절은 보고서 순서로 놓이고, 묶음끼리 겹친 문장·인용은 뒤에 온 묶음에서만 뺀다.
 */
class ReportAnswerGroupTest {
    private val answer: ReportAnswer by lazy { TestRoasts.mapper.readValue(Files.readString(FIXTURE), ReportAnswer::class.java) }
    private val grounds = ReportGrounds(LINES::get, { null }, ReportGrounds.numbersIn(INPUT_NUMBERS))

    private fun partOf(group: ReportSectionGroup): ReportAnswer = ReportAnswer(
        if (group.writesHead) answer.title else "", if (group.writesHead) answer.summaryPoints else emptyList(), answer.sections.filter { section -> section.key in group.keys() },
    )

    private fun reportOf(group: ReportSectionGroup): RoastReport = partOf(group).review(grounds, group).let { check -> assertNotNull(check.report, "${group.name} ${check.reason}") }

    @Test
    fun `묶음 응답은 그 묶음의 절만 통과하고 제목과 요약은 판결 묶음만 싣는다`() {
        ReportSectionGroup.entries.forEach { group ->
            val report = reportOf(group)

            assertEquals(group.keys(), report.sections.map(RoastReportSection::key))
            assertEquals(group.writesHead, report.title.isNotEmpty(), group.name)
            assertEquals(group.writesHead, report.summaryPoints.isNotEmpty(), group.name)
            assertTrue(report.length() in group.length, "${group.name} ${report.length()}")
        }
    }

    @Test
    fun `묶음 응답에 다른 묶음 절이 섞이거나 절이 빠지거나 판결 묶음에 요약이 없으면 떨어진다`() {
        val extra = partOf(ReportSectionGroup.DEEDS).let { part -> part.copy(sections = part.sections + answer.sections.first()) }
        val missing = partOf(ReportSectionGroup.EVIDENCE).let { part -> part.copy(sections = part.sections.drop(1)) }
        val noPoints = partOf(ReportSectionGroup.LEAD).copy(summaryPoints = emptyList())

        assertEquals("section_keys", extra.review(grounds, ReportSectionGroup.DEEDS).reason)
        assertEquals("section_keys", missing.review(grounds, ReportSectionGroup.EVIDENCE).reason)
        assertEquals("summary_points", noPoints.review(grounds, ReportSectionGroup.LEAD).reason)
    }

    @Test
    fun `묶음 길이 범위와 묶음 안 되풀이를 묶음마다 본다`() {
        val short = partOf(ReportSectionGroup.DEEDS).let { part ->
            part.copy(sections = part.sections.map { section -> section.copy(paragraphs = section.paragraphs.take(2).mapIndexed { index, _ -> "${section.key} 절 ${index + 1}번째 문단입니다. $SHORT_FILLER" }) })
        }
        val repeated = partOf(ReportSectionGroup.EVIDENCE).let { part ->
            part.copy(sections = part.sections.map { section -> if (section.key == "advice") section.copy(paragraphs = section.paragraphs + part.sections.first().paragraphs.first()) else section })
        }

        assertEquals("total_length", short.review(grounds, ReportSectionGroup.DEEDS).reason)
        assertEquals("repeat", repeated.review(grounds, ReportSectionGroup.EVIDENCE).reason)
    }

    @Test
    fun `묶음을 어떤 순서로 합쳐도 절은 보고서 순서이고 제목과 요약은 판결 묶음 것이다`() {
        val empty = RoastReport("", "", emptyList())
        val merged = listOf(ReportSectionGroup.EVIDENCE, ReportSectionGroup.LEAD, ReportSectionGroup.DEEDS).fold(empty) { report, group -> report.mergedWith(reportOf(group)) }
        val whole = assertNotNull(answer.review(grounds).report)

        assertEquals(ReportSectionKind.keys(), merged.sections.map(RoastReportSection::key))
        assertEquals(whole.title, merged.title)
        assertEquals(whole.summaryPoints, merged.summaryPoints)
        assertEquals(whole.sections, merged.sections, "겹치지 않으면 한 번에 쓴 보고서와 같다")
    }

    @Test
    fun `절마다 나눈 여섯 묶음을 어떤 순서로 합쳐도 한 번에 쓴 보고서와 같다`() {
        val empty = RoastReport("", "", emptyList())
        val merged = ReportGrouping.SECTION.groups.reversed().fold(empty) { report, group -> report.mergedWith(reportOf(group)) }

        assertEquals(answer.review(grounds).report, merged)
    }

    @Test
    fun `나누기마다 절은 한 번씩 나오고 판결 절 묶음은 하나이며 비용 몫을 더하면 1이다`() {
        ReportGrouping.entries.forEach { grouping ->
            assertEquals(ReportSectionKind.keys().sorted(), grouping.groups.flatMap(ReportSectionGroup::keys).sorted(), grouping.name)
            assertEquals(listOf(true), grouping.groups.filter(ReportSectionGroup::writesHead).map { group -> ReportSectionKind.RULING in group.sections }, grouping.name)
            assertEquals(1.0, grouping.groups.sumOf(ReportSectionGroup::outputShare), 1e-9, grouping.name)
        }
    }

    @Test
    fun `묶음끼리 겹친 문장과 인용은 뒤에 온 묶음에서 문장만 빼고 떨어뜨리지 않는다`() {
        val lead = reportOf(ReportSectionGroup.LEAD)
        val copiedSentence = lead.sections.first().paragraphs.first()
        val deeds = reportOf(ReportSectionGroup.DEEDS).let { part ->
            part.copy(
                sections = part.sections.map { section ->
                    if (section.key == "nice") section.copy(paragraphs = listOf(section.paragraphs.first() + " " + copiedSentence) + section.paragraphs.drop(1)) else section
                },
            )
        }
        val evidence = reportOf(ReportSectionGroup.EVIDENCE)
        val scene = evidence.sections.first()
        val withQuote = lead.copy(sections = lead.sections.map { section -> if (section.key == "ruling") section.copy(quotes = listOf(scene.quotes.first())) else section })

        val merged = withQuote.mergedWith(deeds).mergedWith(evidence)

        val nice = merged.sections.single { section -> section.key == "nice" }
        assertEquals(deeds.sections.first().paragraphs.size, nice.paragraphs.size)
        assertFalse(nice.paragraphs.first().contains(copiedSentence), "겹친 문장만 뺀다")
        val scenes = merged.sections.single { section -> section.key == "scenes" }
        assertEquals(scene.quotes.drop(1), scenes.quotes, "겹친 인용은 장면 문단과 함께 뺀다")
        assertEquals(scenes.quotes.size, scenes.paragraphs.size)
        assertEquals(1, merged.sections.single { section -> section.key == "ruling" }.quotes.size, "먼저 보인 글은 바꾸지 않는다")
    }

    companion object {
        private val FIXTURE: Path = Path.of("src/test/resources/fixtures/recap-report/answer.json")
        private val LINES = mapOf(
            1 to "이번 주 금요일 다 모여 ㄱㄱ 장소는 내가 잡을게", 2 to "화이팅 내일 발표 잘할 거야", 3 to "고마워 진짜 덕분에 살았다", 4 to "늦으면 먼저 시작해 나도 곧 가",
            5 to "다들 조심히 들어가 오늘 즐거웠다",
        )

        /** 픽스처 보고서가 쓰는 숫자가 모두 든 입력 글(합성). */
        private const val INPUT_NUMBERS = "3,412개 23일 349개 73.90 65 +8.90 '고마워' 53번 '화이팅' 18번 82 76 70 64 30 25 20"

        /** 문단 하한(80자)은 넘지만 두 절을 더해도 묶음 길이 하한에 못 미치게 짧은 문단 꼬리. */
        private const val SHORT_FILLER = "숫자 없이 짧게 적은 문단이라 하한을 겨우 넘기고, 다른 지표와 맞춰 보는 분석도 해석도 거의 담지 못했다고 봐야 합니다."
    }
}
