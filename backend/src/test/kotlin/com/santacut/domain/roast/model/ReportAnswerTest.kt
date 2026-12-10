package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 장문 보고서 응답 검증: 여섯 절(착한 짓·나쁜 짓 장부), 문단 수·길이, 인용은 본인 줄 번호로만(같은 줄 한 번, 장면 넷까지). 되풀이·가림 표시·빈 말 절은 떨어지고,
 * 입력에 없는 큰 숫자·다른 사람 말 옮김·민감한 문장은 그 문장만 빼며 빼고 나서 하한을 못 채우면 떨어진다.
 */
class ReportAnswerTest {
    private val answer: ReportAnswer by lazy { TestRoasts.mapper.readValue(Files.readString(FIXTURE), ReportAnswer::class.java) }
    private val grounds = ReportGrounds(LINES::get, { null }, ReportGrounds.numbersIn(INPUT_NUMBERS))

    @Test
    fun `여섯 절을 갖춘 보고서는 통과하고 절 제목은 서버가 붙이며 인용 글은 줄 번호로 서버가 채운다`() {
        val report = assertNotNull(answer.review(grounds).report, answer.review(grounds).reason)

        assertEquals(ReportSectionKind.keys(), report.sections.map(RoastReportSection::key))
        assertEquals(ReportSectionKind.entries.map(ReportSectionKind::heading), report.sections.map(RoastReportSection::heading))
        val scenes = report.sections.single { section -> section.key == ReportSectionKind.SCENES.key }
        assertEquals(listOf(LINES.getValue(1), LINES.getValue(3)), scenes.quotes.map(RoastReportQuote::text))
        assertEquals(scenes.paragraphs.size, scenes.quotes.size)
        assertTrue(report.length() in 2000..7000, report.length().toString())
        assertEquals(answer.summaryPoints, report.summaryPoints)
        assertEquals(answer.sections.map { section -> section.headline }, report.sections.map(RoastReportSection::headline))
        assertEquals(answer.sections.map { section -> section.facts }, report.sections.map(RoastReportSection::facts))
    }

    @Test
    fun `절이 빠지거나 문단이 하나뿐이거나 숫자도 인용도 없는 절은 떨어진다`() {
        val missing = answer.copy(sections = answer.sections.filterNot { section -> section.key == ReportSectionKind.NAUGHTY.key })
        val single = answer.withSection(ReportSectionKind.NAUGHTY) { section -> section.copy(paragraphs = section.paragraphs.take(1)) }
        val empty = answer.withSection(ReportSectionKind.NAUGHTY) { section -> section.copy(facts = emptyList(), paragraphs = listOf("$FILLER 이분은 방에서 늘 성실한 모습을 보였습니다.", "$FILLER 이분은 다른 사람의 말을 끝까지 들어 주었습니다.")) }

        assertEquals("section_keys", missing.review(grounds).reason)
        assertEquals("naughty:paragraphs", single.review(grounds).reason)
        assertEquals("naughty:no_evidence", empty.review(grounds).reason)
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
    fun `입력에 없는 큰 숫자를 쓴 문장만 빼고 통과하며 작은 셈말과 연도는 따지지 않는다`() {
        val invented = answer.withSection(ReportSectionKind.RULING) { section ->
            section.copy(paragraphs = listOf(section.paragraphs.first() + " $INVENTED_SENTENCE") + section.paragraphs.drop(1))
        }
        val small = answer.withSection(ReportSectionKind.RULING) { section -> section.copy(paragraphs = section.paragraphs + "분석관은 2026년 한 해 동안 이분의 습관 세 가지를 따로 골라 두 번씩 다시 읽었고, 그 결과가 앞의 판단과 같다는 점을 다른 지표와 맞춰 보며 한 번 더 확인했습니다.") }

        val check = invented.review(grounds)
        val report = assertNotNull(check.report, check.reason)
        assertFalse(report.sections.flatMap(RoastReportSection::paragraphs).any { paragraph -> "4,821" in paragraph })
        assertEquals(1, check.dropped)
        assertNull(small.review(grounds).reason)
    }

    @Test
    fun `해요체와 느낌표로 쓴 문단도 통과하고 입력에 없는 숫자를 쓴 문장만 뺀다`() {
        val lively = answer.withSection(ReportSectionKind.RULING) { section ->
            section.copy(paragraphs = listOf("$HAEYO_FIRST $HAEYO_INVENTED $HAEYO_LAST", HAEYO_SECOND))
        }

        val check = lively.review(grounds)
        val report = assertNotNull(check.report, check.reason)
        val paragraphs = report.sections.single { section -> section.key == ReportSectionKind.RULING.key }.paragraphs
        assertEquals(listOf("$HAEYO_FIRST $HAEYO_LAST", HAEYO_SECOND), paragraphs)
        assertEquals(1, check.dropped)
    }

    @Test
    fun `숫자 문장을 빼고 나서 절 문단이 하한보다 적으면 떨어진다`() {
        val emptied = answer.withSection(ReportSectionKind.RULING) { section -> section.copy(paragraphs = listOf(section.paragraphs.first(), INVENTED_SENTENCE)) }

        assertEquals("ruling:paragraphs", emptied.review(grounds).reason)
    }

    @Test
    fun `숫자는 세 자리 쉼표만 한 수로 읽고 쉼표로 늘어놓은 수는 따로 읽는다`() {
        assertEquals(setOf("12", "15", "18", "13", "14", "3412", "73.90"), ReportGrounds.numbersIn("[12,15,18] 13,14일 3,412개 73.90점"))
        assertEquals("4821", grounds.inventedNumberIn("[30,25,20] 다음 4821번"))
        assertNull(grounds.inventedNumberIn("23,30일에 3,412개"), "입력에 있는 수를 쉼표로 늘어놓아도 지어낸 수가 아니다")
    }

    @Test
    fun `다른 사람 말을 그대로 옮긴 문장은 빼고 통과한다`() {
        val copying = ReportGrounds(LINES::get, { null }, grounds.numbers) { text -> PARTNER_LINE.takeIf { line -> line in text } }
        val copied = answer.withSection(ReportSectionKind.NAUGHTY) { section ->
            section.copy(paragraphs = listOf(section.paragraphs.first() + " 방의 다른 사람이 ${PARTNER_LINE}라고 남기자 대상자가 가장 먼저 답했다.") + section.paragraphs.drop(1))
        }

        val check = copied.review(copying)
        val report = assertNotNull(check.report, check.reason)
        assertFalse(report.sections.flatMap(RoastReportSection::paragraphs).any { paragraph -> PARTNER_LINE in paragraph })
        assertEquals(1, check.dropped)
    }

    @Test
    fun `요약 줄의 민감한 문장은 그 줄만 빼고, 빼서 두 줄보다 적어지면 떨어진다`() {
        val sensitive = answer.copy(summaryPoints = answer.summaryPoints.take(2) + "이분은 병원 진료 일정도 방에 자주 공유했습니다.")
        val shortened = answer.copy(summaryPoints = listOf("총점은 73.90점입니다.", "이분은 병원 진료 일정도 방에 자주 공유했습니다."))

        val report = assertNotNull(sensitive.review(grounds).report, sensitive.review(grounds).reason)
        assertEquals(answer.summaryPoints.take(2), report.summaryPoints)
        assertFalse("병원" in report.summary)
        assertEquals("summary_points", shortened.review(grounds).reason)
    }

    @Test
    fun `한 줄 판정이 길이 밖이거나 입력에 없는 숫자를 쓰면 판정만 빼고 통과한다`() {
        val long = answer.withSection(ReportSectionKind.NICE) { section -> section.copy(headline = "이분은 밤마다 방을 깨우고 아침에는 조용히 사라지는 야행성 소집 담당입니다") }
        val invented = answer.withSection(ReportSectionKind.NICE) { section -> section.copy(headline = "이분은 4,821번 방을 깨웁니다") }

        listOf(long, invented).forEach { changed ->
            val report = assertNotNull(changed.review(grounds).report, changed.review(grounds).reason)
            assertNull(report.sections.single { section -> section.key == ReportSectionKind.NICE.key }.headline)
        }
    }

    @Test
    fun `근거 칩은 입력에 없는 숫자를 쓰거나 길이 밖이거나 가림 표시가 있으면 그 칩만 뺀다`() {
        val chips = answer.withSection(ReportSectionKind.NICE) { section ->
            section.copy(facts = listOf("밤 11시 말풍선 349개", "방 열기 4,821번", "밤 11시 말풍선 349개로 보통 사람의 5.2배에 달하는 수준", "${QuoteText.NAME_MASK}에게 '고마워' 53번"))
        }

        val check = chips.review(grounds)
        val report = assertNotNull(check.report, check.reason)
        assertEquals(listOf("밤 11시 말풍선 349개"), report.sections.single { section -> section.key == ReportSectionKind.NICE.key }.facts)
    }

    @Test
    fun `3판까지 저장한 보고서는 요약 줄·한 줄 판정·근거 칩 없이 읽힌다`() {
        val report = assertNotNull(RoastReport.read(V3_STORED, TestRoasts.mapper))

        assertEquals("예전 요약 단락입니다.", report.summary)
        assertTrue(report.summaryPoints.isEmpty())
        assertNull(report.sections.single().headline)
        assertTrue(report.sections.single().facts.isEmpty())
    }

    @Test
    fun `인용에는 화자 본인과 보낸 한국 시각을 싣고 시각을 모르는 줄은 시각 없이 싣는다`() {
        val timed = ReportGrounds(LINES::get, { null }, grounds.numbers, sentAtOf = { id -> SENT_AT.takeIf { id == 1 } })

        val report = assertNotNull(answer.review(timed).report, answer.review(timed).reason)
        val quotes = report.sections.single { section -> section.key == ReportSectionKind.SCENES.key }.quotes

        assertEquals(listOf(RoastReportQuote.SELF_SPEAKER, RoastReportQuote.SELF_SPEAKER), quotes.map(RoastReportQuote::speaker))
        assertEquals(listOf("2026-03-14 21:05", null), quotes.map(RoastReportQuote::sentAt))
    }

    @Test
    fun `화자와 보낸 시각이 생기기 전에 저장한 인용은 둘 다 없이 읽힌다`() {
        val stored = "{\"title\":\"보고서\",\"summary\":\"요약\",\"sections\":[{\"key\":\"scenes\",\"heading\":\"장면\",\"paragraphs\":[],\"quotes\":[{\"text\":\"고마워 진짜\"}]}]}"

        val quote = assertNotNull(RoastReport.read(stored, TestRoasts.mapper)).sections.single().quotes.single()

        assertEquals(RoastReportQuote("고마워 진짜"), quote)
        assertNull(quote.speaker)
        assertNull(quote.sentAt)
    }

    @Test
    fun `5판까지 저장한 옛 절 key와 제목의 보고서도 저장한 그대로 읽힌다`() {
        val report = assertNotNull(RoastReport.read(V5_STORED, TestRoasts.mapper))

        assertEquals(listOf("overview", "verdict"), report.sections.map(RoastReportSection::key))
        assertEquals(listOf("1. 기본 현황", "6. 최종 판정"), report.sections.map(RoastReportSection::heading))
        assertNull(ReportSectionKind.ofKey("overview"))
    }

    @Test
    fun `제목이 비었거나 입력에 없는 숫자를 쓰면 서버 제목으로 바꾼다`() {
        val blank = assertNotNull(answer.copy(title = "  ").review(grounds).report)
        val invented = assertNotNull(answer.copy(title = "4,821번의 소집 보고서").review(grounds).report)

        assertEquals(ReportAnswer.FALLBACK_TITLE, blank.title)
        assertEquals(ReportAnswer.FALLBACK_TITLE, invented.title)
        assertEquals(answer.title, assertNotNull(answer.review(grounds).report).title)
    }

    @Test
    fun `주요 장면은 같은 줄을 한 번만 싣고 네 장면까지만 싣는다`() {
        val ids = listOf(1, 3, 1, 2, 4, 5)
        val many = answer.withSection(ReportSectionKind.SCENES) { section ->
            section.copy(
                paragraphs = ids.mapIndexed { index, id ->
                    "감사팀은 ${index + 1}번째로 고른 장면에서 대상자가 ${id}번 줄의 말로 방의 흐름을 정리했다고 본다. 이 ${index + 1}번째 장면은 대상자가 흐름을 이끄는 쪽에 가까웠다는 판단을 받쳐 준다."
                },
                quotes = ids.map { id -> ReportAnswerQuote(id, null) },
            )
        }

        val report = assertNotNull(many.review(grounds).report, many.review(grounds).reason)
        val scenes = report.sections.single { section -> section.key == ReportSectionKind.SCENES.key }
        assertEquals(listOf(1, 3, 2, 4).map(LINES::getValue), scenes.quotes.map(RoastReportQuote::text))
        assertEquals(scenes.quotes.size, scenes.paragraphs.size)
    }

    @Test
    fun `같은 문장을 되풀이하거나 가림 표시를 옮기면 떨어진다`() {
        val repeated = answer.withSection(ReportSectionKind.ADVICE) { section -> section.copy(paragraphs = section.paragraphs + answer.sections.first().paragraphs.first()) }
        val marked = answer.withSection(ReportSectionKind.ADVICE) { section -> section.copy(paragraphs = section.paragraphs + "[다른 사람] 쪽 반응을 보면 이분의 제안은 대체로 받아들여졌고, 모임은 이분이 정한 날짜에 그대로 열린 경우가 많았던 것으로 보여서 소집 담당이라는 판단과 맞아떨어집니다.") }

        assertEquals("repeat", repeated.review(grounds).reason)
        assertEquals("marker", marked.review(grounds).reason)
    }

    @Test
    fun `상대 이름 꼴 낱말이 든 문장은 보고서를 떨어뜨리지 않고 그 문장만 뺀다`() {
        val named = ReportGrounds(LINES::get, { text -> "김민수".takeIf { it in text } }, grounds.numbers)
        val withName = answer.withSection(ReportSectionKind.ADVICE) { section ->
            section.copy(paragraphs = listOf(section.paragraphs.first() + " 김민수 같은 다른 사람에게 일을 한 가지씩 맡겨 보면 짐이 한결 가벼워질 것으로 보인다.") + section.paragraphs.drop(1))
        }

        val check = withName.review(named)
        val report = assertNotNull(check.report, check.reason)
        assertEquals(1, check.dropped)
        assertTrue(report.sections.flatMap(RoastReportSection::paragraphs).none { paragraph -> "김민수" in paragraph })
    }

    @Test
    fun `건강·돈 사정이 드러나는 문장은 보고서를 떨어뜨리지 않고 그 문장만 뺀다`() {
        val sensitive = answer.withSection(ReportSectionKind.NAUGHTY) { section ->
            section.copy(paragraphs = listOf(section.paragraphs.first() + " 대상자는 병원 진료 일정도 방에 자주 공유했다.") + section.paragraphs.drop(1))
        }

        val report = assertNotNull(sensitive.review(grounds).report, sensitive.review(grounds).reason)
        assertFalse(report.sections.flatMap(RoastReportSection::paragraphs).any { paragraph -> "병원" in paragraph })
    }

    @Test
    fun `작가 입력의 필드 이름이나 JSON 값을 옮긴 문장은 그 문장만 뺀다`() {
        val leaked = answer.withSection(ReportSectionKind.SCORES) { section ->
            section.copy(paragraphs = listOf(section.paragraphs.first() + " 존중 항목은 low_confidence가 true로 지정됐어요.") + section.paragraphs.drop(1))
        }

        val report = assertNotNull(leaked.review(grounds).report, leaked.review(grounds).reason)
        val paragraphs = report.sections.flatMap(RoastReportSection::paragraphs)
        assertFalse(paragraphs.any { paragraph -> "low_confidence" in paragraph || "true" in paragraph })
    }

    @Test
    fun `전체 길이가 범위보다 짧으면 떨어진다`() {
        val short = answer.copy(sections = answer.sections.map { section -> section.copy(paragraphs = section.paragraphs.mapIndexed { index, _ -> "${section.key} 절 ${index + 1}번째 문단입니다. $SHORT_FILLER" }) })

        assertEquals("total_length", short.review(grounds).reason)
    }

    private fun ReportAnswer.withSection(kind: ReportSectionKind, change: (ReportAnswerSection) -> ReportAnswerSection): ReportAnswer =
        copy(sections = sections.map { section -> if (section.key == kind.key) change(section) else section })

    companion object {
        private val FIXTURE: Path = Path.of("src/test/resources/fixtures/recap-report/answer.json")
        private val LINES = mapOf(
            1 to "이번 주 금요일 다 모여 ㄱㄱ 장소는 내가 잡을게", 2 to "화이팅 내일 발표 잘할 거야", 3 to "고마워 진짜 덕분에 살았다", 4 to "늦으면 먼저 시작해 나도 곧 가",
            5 to "다들 조심히 들어가 오늘 즐거웠다",
        )
        private const val UNKNOWN_LINE = 99
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 3, 14, 21, 5)

        /** 픽스처 보고서가 쓰는 숫자가 모두 든 입력 글(합성). */
        private const val INPUT_NUMBERS = "3,412개 23일 349개 73.90 65 +8.90 '고마워' 53번 '화이팅' 18번 82 76 70 64 30 25 20"
        private const val FILLER = "감사팀이 보기에 대상자의 역할은 분명했고 방의 흐름을 이끄는 쪽에 가까웠으며 다른 사람들도 그 흐름을 자연스럽게 따랐다고 판단한다"
        /** 문단 하한(80자)은 넘지만 일곱 절을 다 더해도 전체 길이 하한에 못 미치게 짧은 문단 꼬리. */
        private const val SHORT_FILLER = "숫자 없이 짧게 적은 문단이라 하한을 겨우 넘기고, 다른 지표와 맞춰 보는 분석도 해석도 거의 담지 못했다고 봐야 합니다."

        /** 3판까지 저장한 꼴의 보고서 JSON(합성 예시). summaryPoints, headline, facts가 없다. */
        private const val V3_STORED =
            "{\"title\":\"예전 보고서\",\"summary\":\"예전 요약 단락입니다.\",\"sections\":[{\"key\":\"overview\",\"heading\":\"1. 조사 개요\",\"paragraphs\":[\"예전 문단입니다.\"],\"quotes\":[]}]}"
        /** 5판까지 저장한 꼴의 보고서 JSON(합성 예시). 지금 절 목록에 없는 옛 key와 제목을 쓴다. */
        private const val V5_STORED =
            "{\"title\":\"옛 보고서\",\"summary\":\"옛 요약입니다.\",\"summaryPoints\":[\"옛 요약입니다.\"],\"sections\":[" +
                "{\"key\":\"overview\",\"heading\":\"1. 기본 현황\",\"paragraphs\":[\"옛 문단입니다.\"],\"quotes\":[],\"headline\":\"옛 판정\",\"facts\":[\"말풍선 3,412개\"]}," +
                "{\"key\":\"verdict\",\"heading\":\"6. 최종 판정\",\"paragraphs\":[\"옛 판정 문단입니다.\"],\"quotes\":[]}]}"
        private const val INVENTED_SENTENCE = "대상자는 올해 4,821번 방을 열어 대화를 확인한 것으로 보이며, 감사팀은 이 숫자를 대상자의 성실함을 보여 주는 가장 강한 근거로 본다."
        private const val PARTNER_LINE = "내일 늦으면 진짜 두고 간다"

        /** 8판 말투(해요체, 느낌표, 요즘 유행어)로 쓴 판결 문단 문장들(합성). */
        private const val HAEYO_FIRST = "산타 장부를 펼치자마자 결론이 나왔어요! 총점 73.90점으로 선물 컷 65점을 +8.90점 넘겼으니 이번 판결은 착한 아이 쪽이거든요."
        private const val HAEYO_INVENTED = "루돌프가 세어 보니 방을 4,821번이나 열었더라고요!"
        private const val HAEYO_LAST = "'고마워'를 53번 외친 걸 보면 공감 적립은 반박불가잖아요."
        private const val HAEYO_SECOND = "그래도 엘프 감사팀이 그냥 넘어가진 않았어요. '화이팅'을 18번 날리면서 정작 장소 정하기는 남에게 넘긴 장면이 걸렸는데, 굴뚝 앞에서 한 번 더 생각해 볼 일이죠. 엄… 그래도 미워할 수는 없는 판결이에요!"
    }
}
