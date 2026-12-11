package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * 이슈 #232: 2026년 대화 가운데 11월 23일 일정 장면(메시지 39개, 상대 '19일 점심 이후 가능', 본인 '18일 당일치기')이 보고서에 아예 나오지 않았다.
 * 보고서 재료가 칩 후보 줄의 창만 싣고, 막마다 글자 수로 줄인 본인 줄에서 그 장면이 빠지고, 장면 날짜 규칙대로 쓴 문장도 다른 사람 말 옮김으로 떨어졌다.
 * 대화는 이 테스트를 위해 지은 문장이다(실제 파일 아님).
 */
class ScheduleSceneReportTest {
    private val brief: RoastBrief by lazy { TestRoasts.brief(MESSAGES) }
    private val input: RecapReportInput by lazy { brief.reportInput(emptyList()) }

    @Test
    fun `일정 장면 줄은 막마다 글자 수로 줄이면 빠지지만 작가 입력에는 남는다`() {
        val trimmed = RoastLines.of(MESSAGES, TestRoasts.catalog.rules).trimmed(RoastBrief.CHARS_PER_ACT)

        assertFalse(TRIP_LINE in trimmed.numbers(), "고치기 전 원인: 11월 23일 뒤 말이 많아 그 장면이 글자 수 상한 밖이다")
        assertNotNull(brief.reportQuoteOf(TRIP_LINE), "일정 말 줄은 늘 작가에게 보내 인용할 수 있다")
        assertEquals(listOf(TRIP_LINE), LineContexts.scheduleNumbersOf(MESSAGES).take(1))
    }

    @Test
    fun `보고서 입력은 날짜를 주고받은 장면을 일정 장면으로 앞세우고 그 창과 날짜를 싣는다`() {
        assertEquals(TRIP_LINE, input.scheduleScenes.first())
        assertNotNull(input.scheduleSceneRule)
        assertNotNull(input.sceneDateRule)
        val fact = assertNotNull(input.sceneFacts[TRIP_LINE.toString()])
        assertTrue(fact.exchangesDates())
        assertTrue(fact.mentionedDates.map(SceneDate::label).containsAll(listOf("19일 점심 이후 (상대)", "18일 당일치기 (본인)")))
        assertEquals("11-23", fact.at.take(DATE_LENGTH))
        assertTrue(input.contexts.containsKey(TRIP_LINE.toString()))
        assertTrue(input.withoutChat().scheduleScenes.isEmpty(), "서버 사실만의 입력에는 대화 줄 번호를 싣지 않는다")
    }

    @Test
    fun `일정 규칙은 숫자를 넣지 않는다`() {
        assertFalse(SceneDate.SCHEDULE_RULE.any(Char::isDigit))
    }

    @Test
    fun `날짜를 말한 사람과 함께 쓴 일정 문장은 다른 사람 말 옮김으로 빼지 않고 장면이 보고서에 남는다`() {
        assertNotNull(brief.partnerCopyIn(SCHEDULE_SENTENCE), "고치기 전 원인: 상대가 말한 날짜 표현이 여덟 글자를 넘어 옮김으로 떨어졌다")

        val answer = scenesAnswer(SCHEDULE_PARAGRAPH)
        val check = answer.review(grounds(), ReportSectionGroup.SCENES)
        val scenes = assertNotNull(check.report, check.reason).sections.single()

        assertTrue(scenes.paragraphs.first().contains("19일 점심 이후"))
        assertTrue(scenes.paragraphs.first().contains("18일 당일치기"))
        assertTrue(scenes.paragraphs.first().contains("11월 23일"))
        assertEquals(ScheduleSceneOutcome.KEPT, answer.scheduleOutcomeOf(input.scheduleScenes, check.report, brief::reportQuoteOf))
    }

    @Test
    fun `일정 장면을 고르지 않았거나 검증이 뺐으면 사유 코드가 다르다`() {
        val other = scenesAnswer(SCHEDULE_PARAGRAPH).let { answer ->
            answer.copy(sections = answer.sections.map { section -> section.copy(quotes = listOf(ReportAnswerQuote(OTHER_LINE)), lineIds = emptyList()) })
        }
        val dropped = scenesAnswer("본인은 일정과 장소를 대신 정해 달라고 요청했어요. 날짜를 하나도 적지 않은 이 문장은 장면 날짜 규칙에 어긋나 빠지고 문단도 함께 빠져요.")

        assertEquals(ScheduleSceneOutcome.NOT_PICKED, other.scheduleOutcomeOf(input.scheduleScenes, null, brief::reportQuoteOf))
        val check = dropped.review(grounds(), ReportSectionGroup.SCENES)
        assertEquals(ScheduleSceneOutcome.DROPPED, dropped.scheduleOutcomeOf(input.scheduleScenes, check.report, brief::reportQuoteOf))
    }

    private fun scenesAnswer(schedule: String): ReportAnswer = ReportAnswer(
        sections = listOf(
            ReportAnswerSection(
                key = ReportSectionKind.SCENES.key,
                paragraphs = listOf(schedule, OTHER_PARAGRAPH),
                quotes = listOf(ReportAnswerQuote(TRIP_LINE), ReportAnswerQuote(OTHER_LINE)),
                lineIds = listOf(TRIP_LINE),
            ),
        ),
    )

    /** 보고서 검증 근거. [com.santacut.domain.roast.service.RecapReportService]가 만드는 것과 같다. */
    private fun grounds(): ReportGrounds {
        val userText = TestRoasts.mapper.writeValueAsString(input)
        return ReportGrounds(
            brief::reportQuoteOf, { sentence -> brief.reportNameIn(sentence, TestRoasts.catalog.rules) }, ReportGrounds.numbersIn(userText),
            TestRoasts.mapper.writeValueAsString(input.withoutChat()), brief::reportSceneOf, brief::reportPartnerFirstStemsOf, brief.reportMessageDays(), brief::reportSentAtOf,
            brief::partnerCopyIn,
        )
    }

    companion object {
        private const val PARTNER = "상대1"
        private const val DATE_LENGTH = 5
        private const val SCENE_SIZE = 39
        private const val SCHEDULE_SENTENCE = "11월 23일 상대는 19일 점심 이후 가능하다고 했고, 본인은 18일 당일치기를 제안했어요."
        private const val SCHEDULE_PARAGRAPH = SCHEDULE_SENTENCE +
            " 둘이 함께 갈 계획을 끝까지 맞춘 장면이라, 이 사람이 미루지 않고 먼저 움직인다는 협력 쪽 증거로 장부에 적었어요." +
            " 상대 사정을 듣고 바로 다른 안을 내민 순서가 그대로 남아 있어요. 같은 대화에서 숙소 후보 링크를 함께 넘겨 보며 후기를 더 찾아보겠다고 답한 것도 이 장면의 일부예요."
        private const val OTHER_PARAGRAPH = "봄에는 회사 일이 바쁘다는 말을 자주 남겼어요. 바쁜 와중에도 답장을 거르지 않고 다음 주에 보자는 말을 덧붙여 대화를 이어 갔고, " +
            "그래서 이 장면도 관계를 챙기려는 쪽의 증거로 함께 적었어요. 짧은 답장 한 줄이 쌓여 한 해 내내 연락이 끊기지 않았어요. " +
            "바쁘다는 말 뒤에 늘 다음 만남을 붙였다는 점이 이 사람이 대화를 닫지 않는 방식이에요."

        private fun at(month: Int, day: Int, hour: Int, minute: Int, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
            ScoringMessage(LocalDateTime.of(2026, month, day, hour, minute), text, speaker)

        /** 1월 16일부터 11월 22일까지 달마다 짧게 나눈 대화. */
        private val EARLIER: List<ScoringMessage> = (1..11).flatMap { month ->
            val day = if (month == 1) 16 else 10
            listOf(
                at(month, day, 20, 0, "${month}월에는 뭐 하고 지냄", PARTNER),
                at(month, day, 20, 1, "회사 일이 많아서 정신 없음 ${month}월 끝나면 다음 주에 보자"),
                at(month, day, 20, 2, "ㅇㅋ 연락해", PARTNER),
            )
        }

        /** 11월 23일 일정 장면 39개. 상대가 19일 점심 이후 가능하다고 하고 본인이 18일 당일치기를 내민다. 나머지는 일정과 상관없는 말이다. */
        private val TRIP_SCENE: List<ScoringMessage> = listOf(
            at(11, 23, 13, 0, "다음 달 여행 언제 갈 수 있음", PARTNER),
            at(11, 23, 13, 1, "나는 아직 휴가 날짜를 못 정했어"),
            at(11, 23, 13, 2, "19일 점심 이후 가능", PARTNER),
            at(11, 23, 13, 3, "18일 당일치기 ㄱ?"),
            at(11, 23, 13, 4, "그날은 오전에 일이 있음", PARTNER),
        ) + (5 until SCENE_SIZE).map { minute ->
            if (minute % 2 == 0) at(11, 23, 13, minute, "숙소 후보 ${minute}번째 링크 봐봐", PARTNER) else at(11, 23, 13, minute, "거기 괜찮다 후기 좀 더 찾아볼게 ${minute}번째")
        }

        /** 서로 다른 본인 말을 만들 낱말. 숫자는 가려져 같은 말로 묶이므로 낱말로 말을 가른다. */
        private val TOPICS = listOf(
            "회의", "점심", "운전", "청소", "빨래", "장보기", "독서", "영화", "드라마", "산책", "요리", "정리", "발표", "보고서", "메일", "출장", "택배", "이사",
            "공부", "게임", "음악", "사진", "여행 사진", "카페", "도서관", "서점", "편의점",
        )

        /** 11월 24일부터 12월 20일까지 날마다 길게 남긴 본인 말. 3막 글자 수 상한을 넘겨 11월 23일 장면을 상한 밖으로 민다. */
        private val LATER: List<ScoringMessage> = TOPICS.flatMapIndexed { order, topic ->
            val date = LocalDateTime.of(2026, 11, 24, 21, 0).plusDays(order.toLong())
            listOf(
                ScoringMessage(date, "오늘은 $topic 때문에 하루가 다 갔다 아침부터 저녁까지 $topic 생각만 했는데 끝나고 나니 허무하다", ScoringMessage.SELF),
                ScoringMessage(date.plusMinutes(1), "고생했네", PARTNER),
                ScoringMessage(date.plusMinutes(2), "내일은 $topic 말고 다른 걸 하고 싶은데 아마 내일도 $topic 이야기를 하고 있을 것 같다", ScoringMessage.SELF),
            )
        }

        val MESSAGES: List<ScoringMessage> = EARLIER + TRIP_SCENE + LATER

        /** '18일 당일치기 ㄱ?' 줄 번호(자리표시가 아닌 본인 메시지 순번). */
        val TRIP_LINE: Int = MESSAGES.filter(ScoringMessage::isSelf).indexOfFirst { message -> message.text.startsWith("18일 당일치기") } + 1

        /** 봄 대화의 본인 줄 번호(4월). */
        private val OTHER_LINE: Int = MESSAGES.filter(ScoringMessage::isSelf).indexOfFirst { message -> message.text.startsWith("회사 일이 많아서 정신 없음 4월") } + 1
    }
}
