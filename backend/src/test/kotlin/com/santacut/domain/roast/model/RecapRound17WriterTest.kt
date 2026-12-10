package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 17차(작가 프롬프트 22판, 편집 6판): 창 가운데 말풍선 끼우기, 남의 일을 본인 일로 쓴 줄 막기, 서술만 한 펀치와 긴 깔기 벌점, 음슴체 밖 끝말,
 * 덱마다 되풀이된 틀, 숫자만 늘어놓은 캐릭터 한 줄, 다른 사람이 크게 반응한 재료 줄. 예문은 이 테스트를 위해 새로 지은 합성 문장이다.
 */
class RecapRound17WriterTest {
    private val rules = TestRoasts.catalog.rules
    private val mapper = TestRoasts.mapper

    /** 합성 '텐트 나눔' 대화: 본인이 나눔을 띄우고, 다른 사람이 사양하고, 본인이 오라고 부르고, 다른 사람이 고기를 사 오겠다고 한다. '빨리'를 매일 쳐 칩이 된다. */
    private val tent = listOf(
        message(0, "텐트 하나 남는데 빨리 가져갈 사람"), message(1, "아니 마음만 받을게", PARTNER), message(2, "그럼 주말에 우리 집 와"),
        message(3, "고기는 내가 사 갈게", PARTNER),
    ) + (1..LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }

    private val brief = TestRoasts.brief(tent)
    private val key = checkNotNull(brief.facts.keys().firstOrNull { candidate -> brief.phraseOf(candidate) == "빨리" })

    @Test
    fun `작가 입력 장면은 가운데 말풍선을 지금 줄로 끼우고 검증 창은 그대로다`() {
        val scene = brief.input().contexts.getValue("1")
        assertEquals("지금 [본인] 06-12 07:00|텐트 하나 남는데 빨리 가져갈 사람", scene.first(), scene.toString())
        assertTrue(scene[1].startsWith("뒤1 [다른 사람] 06-12 07:01 +1분|"), scene.toString())
        assertTrue(brief.contextTextsOf(1).none { text -> "텐트" in text }, "가운데 말풍선은 검증 창에 넣지 않는다")
    }

    @Test
    fun `다른 사람 말에만 나온 일을 받은 말 표지 없이 쓰면 떨어지고 편집이 고칠 기계적 사유다`() {
        assertEquals("고기", brief.partnerActIn("텐트 나눔부터 띄움. 정작 고기까지 직접 사 오기로 함.", rules, 1, key))
        assertNull(brief.partnerActIn("텐트 나눔부터 띄움. 고기는 사 오겠다는 답이 돌아옴.", rules, 1, key))
        assertNull(brief.partnerActIn("텐트 나눔부터 띄움. 정작 빨리 가져갈 사람은 없었음.", rules, 1, key), "본인 말풍선 낱말은 본인 일이다")
        val reasons = EvidenceDraft("reason", 1, key, "텐트나눔상", "텐트 나눔부터 띄움. 정작 고기까지 직접 사 오기로 함.").problems(brief, rules)
        val hard = RoastSeverity.hardOf(reasons).filter { reason -> EvidenceDraft.PARTNER_ACT in reason }
        assertTrue(hard.isNotEmpty(), reasons.toString())
        assertTrue(CandidateText(0, "가", hard).repairs().isNotEmpty(), "편집에 고쳐 쓰기로 넘긴다")
    }

    @Test
    fun `뒤집지 않고 일만 이어 말한 펀치는 벌점이고 서술 꼴이 아닌 결과 박자는 보지 않는다`() {
        val flat = EvidenceDraft("reason", 1, key, "텐트나눔상", "텐트 하나 남는다며 나눔을 띄움. 사양하는 답장이 곧장 옴.").problems(brief, rules)
        val flatReason = flat.first { reason -> "둘째 박자가 서술만" in reason }
        assertFalse(RoastSeverity.isHard(flatReason))
        assertEquals(HEAVY, RoastSeverity.penaltyOf(listOf(flatReason)))
        val twisted = EvidenceDraft("reason", 1, key, "텐트나눔상", "텐트 하나 남는다며 나눔을 띄움. 정작 사양하는 답장만 곧장 옴.").problems(brief, rules)
        assertTrue(twisted.none { reason -> "둘째 박자가 서술만" in reason }, twisted.toString())
        val result = EvidenceDraft("reason", 1, key, "텐트나눔상", "텐트 하나 남는다며 나눔을 띄움. 주말 단톡이 덩달아 들썩임.").problems(brief, rules)
        assertTrue(result.none { reason -> "둘째 박자가 서술만" in reason }, result.toString())
        assertTrue(rules.narrates("뒤이어 예약까지 일찌감치 마침."))
    }

    @Test
    fun `음슴체 밖 끝말은 떨어지고 인용과 허용 유행어 끝은 보지 않는다`() {
        assertEquals("이야", rules.nonEumseumEndingIn("텐트 나눔 끝에 남은 건 사양 손님이야."))
        assertNull(rules.nonEumseumEndingIn("올해 너는 텐트 나눔 손님이야~"), "구간 펀치 틀 표지(야~)로 맺은 서버 틀 꼴은 보지 않는다")
        assertEquals("했어", rules.nonEumseumEndingIn("텐트 나눔을 띄웠다. 사양만 받았다고 했어."))
        assertNull(rules.nonEumseumEndingIn("텐트 나눔을 띄웠다. 일은 언제 하냐."), "~다 끝과 되묻는 말은 지난 판부터 받던 꼴이다")
        listOf("텐트 나눔 띄운 한 해.", "나눔부터 띄움. 사양만 옴.", "끝까지 '가져갈 사람'.", "텐트는 남았음. 아 줴줴이야~", "{rank}까지 빨리 외침.").forEach { text ->
            assertNull(rules.nonEumseumEndingIn(text), text)
        }
        val reasons = TextProblems.of("텐트 나눔 끝에 남은 건 사양 손님이야.", RoastTextKind.VERDICT_LINE, brief, rules).toList()
        val hard = RoastSeverity.hardOf(reasons).filter { reason -> TextProblems.NON_EUMSEUM in reason }
        assertTrue(hard.isNotEmpty(), reasons.toString())
        assertTrue(CandidateText(0, "가", hard).repairs().isNotEmpty())
        assertTrue(TextProblems.of("빨리부르미", RoastTextKind.TITLE, brief, rules).toList().none { reason -> TextProblems.NON_EUMSEUM in reason })
    }

    @Test
    fun `덱마다 되풀이된 틀은 무거운 벌점이고 작가 입력에 피할 틀로 실린다`() {
        val reasons = TextProblems.of("{rank} 트로피에 '빨리' 새김.", RoastTextKind.FINAL_LINE, brief, rules).toList()
        val stale = reasons.first { reason -> TextProblems.STALE_FRAME in reason }
        assertEquals(HEAVY, RoastSeverity.penaltyOf(listOf(stale)))
        assertTrue("트로피에" in brief.input().avoidFrames && "산타가 라우럴" in brief.input().avoidFrames)
        assertTrue("\"avoid_frames\"" in mapper.writeValueAsString(brief.input()))
        assertTrue(brief.input().punchTemplates.none { hint -> "라우럴." in hint }, "은퇴한 틀을 품은 펀치 틀 힌트는 싣지 않는다")
        assertNull(rules.retiredFrameIn("썰매 출발, 산타가 라우럴."), "서버 대체 문장도 쓰는 꼴이라 검사로 막지 않고 작가에게 피하라고만 알린다")
        assertNull(rules.staleFrameIn("선물 싣고 썰매 짐칸 예약 완료."), "서버 대체 문장의 틀은 벌점에서 뺀다")
        assertNull(rules.retiredFrameIn("나눔 공지에 읽음만 쌓임. 라우럴 모드로 또 올림."), "정해진 꼴의 라우럴은 그대로 쓴다")
        assertTrue(rules.translationeseSoftIn("환호를 외치며 박수를 건넸음.") != null)
    }

    @Test
    fun `캐릭터 한 줄의 숫자는 무거운 벌점이다`() {
        val reasons = TextProblems.of("최고 3연타에 평균 11자 채우는 사람.", RoastTextKind.PERSONA_LINE, brief, rules).toList()
        val numbers = reasons.first { reason -> TextProblems.PERSONA_NUMBERS in reason }
        assertEquals(HEAVY, RoastSeverity.penaltyOf(listOf(numbers)))
        assertTrue(TextProblems.of("빨리 부르면서 정작 늦는 사람.", RoastTextKind.PERSONA_LINE, brief, rules).toList().none { reason -> TextProblems.PERSONA_NUMBERS in reason })
    }

    @Test
    fun `다른 사람이 크게 웃은 줄을 꼭 쓸 재료로 싣고 막별 말풍선을 줄일 때 남긴다`() {
        val unique = tent.map { line -> if (line.localTime == message(3 * MINUTES_PER_DAY, "").localTime) message(3 * MINUTES_PER_DAY, "빨리 와 빨리 우산은 내가 챙겨 감") else line }
        val reacted = (unique + message(3 * MINUTES_PER_DAY + 1, "ㅋㅋㅋㅋㅋ 이건 레전드", OTHER)).sortedBy(ScoringMessage::localTime)
        val group = TestRoasts.brief(reacted)
        val hooks = LineContexts.hooksOf(reacted, rules.hookMarks)
        assertTrue(hooks.reactionOf(REACTED_LINE) >= MIN_SCORE, hooks.reactionOf(REACTED_LINE).toString())
        assertTrue(REACTED_LINE in hooks.flagged())
        assertTrue(REACTED_LINE in group.mustUse(), group.mustUse().toString())
        assertTrue("\"must_use\"" in mapper.writeValueAsString(group.input()))
        assertTrue(brief.mustUse().none { line -> line == REACTED_LINE }, "반응이 없으면 싣지 않는다")
    }

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 6, 12, 7, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val PARTNER = "다른사람"
        private const val OTHER = "또다른사람"
        private const val LINES = 30
        private const val MINUTES_PER_DAY = 24L * 60
        private const val HEAVY = 5

        /** 사흘째 '빨리' 말풍선(텐트 줄, 주말 줄 다음 셋째 날)의 줄 번호. 같은 꼴 말풍선은 말풍선 후보에서 하나로 합쳐져 이 줄만 글을 바꾼다. */
        private const val REACTED_LINE = 5
        private const val MIN_SCORE = 3
    }
}
