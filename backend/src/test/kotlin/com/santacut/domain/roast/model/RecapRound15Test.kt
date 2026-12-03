package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 15차(작가 프롬프트 20판, 편집 4판): 반전 글(flips) 싣기, 뒤 창 넓히기, 판정 한 줄 28자, 결론의 장면·기록 카드 근거, 음슴체 낱말,
 * 순서 단정·채움말·1인칭 시점 막기, 새로 은퇴한 밈 틀. 예문은 이 테스트를 위해 새로 지은 합성 문장이다(합성 대화와 골드 덱 문장을 옮기지 않는다).
 */
class RecapRound15Test {
    private val rules = TestRoasts.catalog.rules

    /** 합성 '수영 모임' 덱의 기록 카드: 말풍선 525개, 최장 4일 연속. */
    private val statCards = StatCardHints(listOf(StatCardHint("NUMBERS", "message_count", "525개", null, "최장 4일 연속 단톡 출근", setOf("message_count"))))
    private val lines = listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 그냥 가자", "수영 먼저 가고 밥은 나중에 가자")
    private val swim = briefOf(
        GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "12번")), lines, RoastSlots(2, 1, 0),
        quotes = listOf("가자", "헉"), transcript = true, statCards = statCards,
    )
    private val swimWithoutStats = briefOf(
        GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "12번")), lines, RoastSlots(2, 1, 0), quotes = listOf("가자", "헉"), transcript = true,
    )

    /** 합성 '하체 소집' 대화: 첫 말풍선 뒤에 다른 사람이 되묻고, 본인이 실토한다. '빨리'를 매일 쳐 칩이 된다. */
    private val legDay = listOf(
        message(0, "오늘 빨리 모여 하체 하는 날"), message(1, "아니 어제도 하체였잖아", PARTNER), message(2, "ㅋㅋ 맞음 어제는 반만 함"),
        message(3, "그래도 오늘이 진짜임"), message(4, "스쿼트 몇 개 할 건데", PARTNER),
    ) + (1..LEG_LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }

    /** 같은 대화에 다른 사람 한 명이 더 있는 단체방. 본인 줄 번호는 [legDay]와 같다. */
    private val legDayGroup = legDay + message((LEG_LINES + 1) * MINUTES_PER_DAY, "다들 내일 봐", OTHER)

    @Test
    fun `판정 한 줄은 28자까지 받는다`() {
        assertNull(RoastTextKind.VERDICT_LINE.lengthProblemOf("가".repeat(VERDICT_MAX)))
        assertNotNull(RoastTextKind.VERDICT_LINE.lengthProblemOf("가".repeat(VERDICT_MAX + 1)))
    }

    @Test
    fun `반전을 낸 메시지를 작가 입력 flips와 편집 입력 flip에 가린 창 글로 싣는다`() {
        val brief = TestRoasts.brief(legDay)
        val flip = checkNotNull(brief.flipOf(1))
        assertTrue(flip.startsWith("뒤1 [다른 사람]") && flip.endsWith("|아니 어제도 하체였잖아"), flip)
        assertNull(brief.flipOf(3), "훅 표시가 없는 줄은 반전 글이 없다")
        val json = TestRoasts.mapper.writeValueAsString(brief.input())
        assertTrue("\"flips\":{\"1\":\"뒤1 [다른 사람]" in json, json.substringAfter("\"flips\"", "flips 없음").take(80))
        val key = checkNotNull(brief.facts.keys().firstOrNull { candidate -> brief.phraseOf(candidate) == "빨리" })
        val field = FieldCandidates("evidence[0]", listOf(CandidateText(0, "하체 하자고 소집함. 어제도 하체였다는 말에 반만 했다고 실토함.", emptyList())), key, 1)
        val edit = TestRoasts.mapper.writeValueAsString(checkNotNull(brief.editRequest(listOf(field), ConclusionDraft("", null, null, ""))))
        assertTrue("\"flip\":\"뒤1 [다른 사람]" in edit, edit)
    }

    @Test
    fun `뒤 창은 네 메시지까지 보여 반전 뒤 본인 실토의 낱말을 근거로 받는다`() {
        val brief = TestRoasts.brief(legDay)
        val after = brief.contextTextsAfter(1)
        assertEquals(LineContexts.FORWARD_RADIUS, after.size, after.toString())
        assertTrue(after.last().startsWith("스쿼트"), after.toString())
        assertNull(brief.inventedNounIn("하체 소집함. 스쿼트 질문까지 받음.", rules, 1), "넷째 뒤 메시지의 낱말도 고른 장면이다")
        assertEquals(LineContexts.RADIUS, brief.contextTextsOf(3).size - brief.contextTextsAfter(3).size, "앞 창은 두 메시지 그대로다")
    }

    @Test
    fun `반전 글이 있는 말풍선의 펀치가 반전을 쓰지 않으면 벌점이고 쓰면 벌점이 없다`() {
        val brief = TestRoasts.brief(legDay)
        val key = checkNotNull(brief.facts.keys().firstOrNull { candidate -> brief.phraseOf(candidate) == "빨리" })
        val missed = EvidenceDraft(REASON, 1, key, "하체소집상", "하체 하자고 아침부터 소집함. 산타도 의자에 앉아 읽다 다리가 저림.").problems(brief, rules)
        val reason = missed.first { found -> EvidenceDraft.MISSED_FLIP in found }
        assertFalse(RoastSeverity.isHard(reason), reason)
        val used = EvidenceDraft(REASON, 1, key, "하체소집상", "하체 하자고 아침부터 소집함. 어제도 하체였다는 말에 반만 했다고 실토함.").problems(brief, rules)
        assertTrue(used.none { found -> EvidenceDraft.MISSED_FLIP in found }, used.toString())
    }

    @Test
    fun `단체방의 판정 한 줄과 산타의 한마디는 덱이 고른 장면 창의 다른 사람 반응 낱말을 지어낸 낱말로 치지 않는다`() {
        val brief = TestRoasts.brief(legDayGroup)
        val text = "스쿼트 질문에도 '빨리' 소집으로 맞선 한 해."
        val alone = RoastChecks.verdictProblemsOf(text, brief, rules)
        assertTrue(alone.any { reason -> EvidenceDraft.INVENTED in reason }, "장면 없이는 다른 사람 말 낱말이 근거가 아니다 $alone")
        val scene = RoastChecks.verdictProblemsOf(text, brief, rules, listOf(1))
        assertTrue(scene.none { reason -> EvidenceDraft.INVENTED in reason }, scene.toString())
        val memo = ConclusionDraft("빨리왕", 1, null, "{rank}도 결국 '빨리'.", "스쿼트 질문 앞에서도 '빨리' 소집함.")
            .memoCheck(brief, rules, ConclusionContext(evidence = EvidenceDrafts(listOf(EvidenceDraft(REASON, 1, "x", "", "")))))
        assertTrue(memo.reasons.none { reason -> EvidenceDraft.INVENTED in reason }, memo.toString())
    }

    @Test
    fun `둘이 나눈 대화는 장면을 넓히지 않고 칭호와 마지막 한 줄은 단체방에서도 다른 사람만 쓴 명사로 떨어진다`() {
        val pair = TestRoasts.brief(legDay)
        assertTrue(pair.isOneOnOne())
        val verdict = RoastChecks.verdictProblemsOf("스쿼트 질문에도 '빨리' 소집으로 맞선 한 해.", pair, rules, listOf(1))
        assertTrue(verdict.any { reason -> EvidenceDraft.INVENTED in reason }, "1:1은 상대 한 사람 말이 공유 문장에 옮겨지지 않게 한다 $verdict")
        listOf(pair, TestRoasts.brief(legDayGroup)).forEach { brief ->
            val context = ConclusionContext(evidence = EvidenceDrafts(listOf(EvidenceDraft(REASON, 1, "x", "", ""))))
            val checks = ConclusionDraft("스쿼트왕", 1, null, "스쿼트 앞에서 {rank}.").checks(brief, rules, context)
            val title = checks.first { check -> check.field == ConclusionDraft.TITLE_FIELD }.reasons
            val final = checks.first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons
            assertTrue(title.any { reason -> "스쿼트" in reason }, title.toString())
            assertTrue(final.any { reason -> EvidenceDraft.INVENTED in reason && "스쿼트" in reason && RoastSeverity.isHard(reason) }, final.toString())
        }
    }

    @Test
    fun `털어놓음 낱말은 고른 장면에 반전 훅이 있을 때만 지어낸 낱말이 아니다`() {
        val brief = TestRoasts.brief(legDayGroup)
        val text = "어제 하체 실토까지 한 '빨리'의 한 해."
        assertNull(brief.inventedSceneNounIn(text, rules, listOf(1)), "되물음 훅이 붙은 장면이다")
        assertEquals("실토", brief.inventedSceneNounIn(text, rules, emptyList()))
        assertEquals("실토", brief.inventedNounIn("어제 하체 실토까지 함.", rules, QUIET_LINE), "훅 없는 줄의 창이면 지어낸 장면이다")
    }

    @Test
    fun `기록 카드 글의 낱말은 지어낸 낱말이 아니고 결론의 기록 카드 숫자는 지어낸 수가 아니라 되풀이 벌점이다`() {
        assertNull(swim.inventedNounIn("'가자' 연속 출근으로 꽉 찬 한 해.", rules))
        assertNotNull(swimWithoutStats.inventedNounIn("'가자' 연속 출근으로 꽉 찬 한 해.", rules), "기록 카드가 없으면 근거가 없다")
        val reasons = ConclusionDraft("가자왕", 1, GAJA, "말풍선 525개 끝에 {rank}도 '가자'.").checks(swim, rules)
            .first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons
        assertTrue(reasons.none { reason -> "숫자 표현" in reason }, reasons.toString())
        assertTrue(reasons.any { reason -> ConclusionDraft.RESTATED_STAT in reason && !RoastSeverity.isHard(reason) }, reasons.toString())
        val invented = ConclusionDraft("가자왕", 1, GAJA, "말풍선 613개 끝에 {rank}도 '가자'.").checks(swim, rules)
            .first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons
        assertTrue(invented.any { reason -> "숫자 표현" in reason && RoastSeverity.isHard(reason) }, "어디에도 없는 수는 그대로 떨어진다 $invented")
    }

    @Test
    fun `음슴체로 맺은 동사는 명사로 세지 않고 흔한 ㅁ 명사와 지어낸 명사는 그대로 본다`() {
        listOf("들킴", "건넴", "버팀", "갈아탐").forEach { word -> assertTrue(TextProblems.isNominalizedPredicate(word), word) }
        listOf("마음", "공범", "게임", "요트").forEach { word -> assertFalse(TextProblems.isNominalizedPredicate(word), word) }
        assertNull(swim.inventedNounIn("수영 가자 해 놓고 결국 들킴.", rules))
        assertEquals("요트", swim.inventedNounIn("요트 가자 해 놓고 결국 들킴.", rules))
    }

    @Test
    fun `지난 관형형과 하기엔은 명사로 세지 않고 치킨·알람·모기 같은 명사는 여전히 잡는다`() {
        listOf("수영 일정이 안 나온 날도 가자 함.", "수영복 놓고 온 게 들킨 날임.", "수영 가자 하기엔 날이 추움.").forEach { text ->
            assertNull(swim.inventedNounIn(text, rules), text)
        }
        assertEquals("치킨", swim.inventedNounIn("치킨 시킴.", rules))
        assertEquals("알람", swim.inventedNounIn("알람 끔.", rules))
        assertEquals("모기", swim.inventedNounIn("모기를 잡음.", rules), "하기·보기·되기가 아닌 -기 명사는 그대로 잡는다")
        assertEquals(listOf("낮"), rules.timeWordsIn("낮에 수영 가자 함."))
        listOf("등급이 생각보다 낮은 편임.", "점수가 낮음.", "기대가 낮고 결과는 좋음.").forEach { text -> assertTrue(rules.timeWordsIn(text).isEmpty(), text) }
    }

    @Test
    fun `반전 글은 다음 메시지가 실제로 어긋나거나 바로 실행할 때만 고르고 앞 말만 어긋나면 싣지 않는다`() {
        val hooks = LineContexts.hooksOf(
            listOf(message(0, "오늘 저녁은 샐러드만 먹음"), message(1, "아 근데 치킨 남은 거 있음"), message(2, "그래서 치킨도 먹음")),
            rules.hookMarks,
        )
        assertEquals(1, hooks.triggerOf(1), hooks.flagsOf(1).toString())
        val previousOnly = LineContexts.hooksOf(listOf(message(0, "아 근데 치킨 남은 거 있음"), message(1, "샐러드는 내일 먹음")), rules.hookMarks)
        assertTrue(HookFlag.SELF_FLIP in previousOnly.flagsOf(2), previousOnly.flagsOf(2).toString())
        assertNull(previousOnly.triggerOf(2))
    }

    @Test
    fun `창이 받쳐 주지 않는 순서 단정은 근거 한 줄에서 떨어지고 말풍선이 순서를 말했으면 받는다`() {
        val claimed = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 공지를 올림. 답이 오기도 전에 수영복부터 챙김.").problems(swim, rules)
        assertTrue(claimed.any { reason -> "창에 없는 순서 단정" in reason && RoastSeverity.isHard(reason) }, claimed.toString())
        val said = EvidenceDraft(REASON, 3, GAJA, "수영먼저상", "밥 약속 앞에 수영을 끼워 넣음. 밥 먹기도 전에 수영부터 하자고 못 박음.").problems(swim, rules)
        assertTrue(said.none { reason -> "순서 단정" in reason }, said.toString())
        val morning = briefOf(GIFT, listOf(phrase("gaja", "가자", "27번")), listOf("오전에 수영 가자 다들"), RoastSlots(1, 0, 0), quotes = listOf("가자"), transcript = true)
        val forenoon = EvidenceDraft(REASON, 1, GAJA, "오전수영상", "오전 수영을 소집함. 답이 오기도 전에 수영복부터 챙김.").problems(morning, rules)
        assertTrue(forenoon.any { reason -> "창에 없는 순서 단정" in reason }, "오전에는 순서 말이 아니다 $forenoon")
        assertFalse(rules.saysOrder(listOf("오전에 가자", "예전에 갔음", "이전에 봄")))
        assertTrue(rules.saysOrder(listOf("밥 전에 가자")))
    }

    @Test
    fun `채움말 펀치는 근거 한 줄과 산타의 한마디에서 떨어진다`() {
        val card = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 공지를 올림. 다정한 인사가 이어지는 하루가 됨.").problems(swim, rules)
        assertTrue(card.any { reason -> EvidenceDraft.FILLER in reason && RoastSeverity.isHard(reason) }, card.toString())
        val memo = ConclusionDraft("가자왕", 2, GAJA, "{rank}도 결국 '가자'.", "'가자' 한마디 뒤에 정이 넘쳐남.").memoCheck(swim, rules)
        assertTrue(memo.reasons.any { reason -> EvidenceDraft.FILLER in reason && RoastSeverity.isHard(reason) }, memo.toString())
    }

    @Test
    fun `문장을 본인 시점 나로 맺으면 어느 필드든 떨어지고 따옴표 인용과 나만 같은 말은 보지 않는다`() {
        listOf("수영복 챙기다 결국 들킨 건 나.", "헬스 가자는 말은 결국 나").forEach { text ->
            val reasons = TextProblems.of(text, RoastTextKind.SANTA_MEMO, swim, rules).toList()
            assertTrue(reasons.any { reason -> "1인칭 시점" in reason && RoastSeverity.isHard(reason) }, "$text $reasons")
        }
        assertNull(rules.narratorIn("'나' 한 글자로 답함."))
        assertNull(rules.narratorIn("나만 빼고 다들 수영 감."))
        assertNull(rules.narratorIn("하나 남은 수영복을 챙김."))
    }

    @Test
    fun `너무 내향적인 나 틀과 와졌어 모드 변형은 은퇴해 떨어지고 내향 틀은 덱 메뉴에도 실리지 않는다`() {
        listOf("수영 가자 하기엔 너무 내향적인 나. 대신 'ㄱㄱ'만 보냄.", "수영복 고르다 와졌어 모드로 새벽을 맞음.").forEach { text ->
            val reasons = TextProblems.of(text, RoastTextKind.EVIDENCE_LINE, swim, rules).toList()
            assertTrue(reasons.any { reason -> "은퇴한 밈 틀" in reason && RoastSeverity.isHard(reason) }, "$text $reasons")
        }
        (0 until SEEDS).flatMap(rules::currentFramesFor).map(FrameHint::frame).forEach { frame ->
            assertFalse("너무 내향적인 나" in frame, frame)
        }
        assertNull(rules.retiredFrameIn("수영복 고르다 보니 새벽 수영장에 와졌어."), "정해진 꼴의 와졌어는 그대로 쓴다")
    }

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 6, 12, 7, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val PARTNER = "다른사람"
        private const val OTHER = "또다른사람"

        /** 훅 표시가 없는 하루치 말풍선 줄 번호. */
        private const val QUIET_LINE = 10
        private const val GIFT = 8120
        private const val REASON = "reason"
        private const val GAJA = "phrase_gaja"
        private const val VERDICT_MAX = 28
        private const val SEEDS = 12
        private const val LEG_LINES = 30
        private const val MINUTES_PER_DAY = 24L * 60
    }
}
