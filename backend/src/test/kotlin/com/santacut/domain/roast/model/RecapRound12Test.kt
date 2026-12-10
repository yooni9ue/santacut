package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 12차(작가 프롬프트 17판): 부인 꼬리표, 근거 없는 부정 판단, '상대'·갑분 금지, 구간 문구 되읽기, 마지막 한 줄 순위·도착 말과 판정 한 줄 겹침,
 * 라벨 첫 낱말, 짧은 답 칩 말투 이야기, 칭호 '왕', 필드별 각도와 밈 틀 배정, 편집 선호, 순위 자리, 1:1 친구 소환 문구, 앞뒤 창 끊기, 근거 카드 수.
 * 예문은 11차 실측 덱(합성 대화 sweet·organizer·pusher·quietish·roaster·nightowl)의 문장을 옮긴 것이다.
 */
class RecapRound12Test {
    private val rules = TestRoasts.catalog.rules
    private val mapper = JsonMapper.builder().build()

    private val sweet = briefOf(
        GIFT, listOf(phrase("gomawo", "고마워", "53번"), phrase("hwaiting", "화이팅", "18번")),
        listOf("고마워 자기 진짜 최고야 퇴근길 마중 감동", "내일 출근하는 우리 둘 다 화이팅", "회비 다 모였다 25만원 땡큐"),
        RoastSlots(2, 1, 0), quotes = listOf("고마워", "화이팅"), transcript = true,
    )

    @Test
    fun `마음이 드러난 장면에서 본인 마음을 부인하면 떨어지고 산타의 태도를 부인하면 받는다`() {
        val denied = EvidenceDraft(REASON, 1, GOMAWO, "고마워마중상", "퇴근길 마중 소식 듣고 바로 고맙다며 리액션 보냄. 감동받은 건 아님.").problems(sweet, rules)
        assertTrue(denied.any { reason -> "본인이 느낀 마음을 부인했다" in reason && RoastSeverity.isHard(reason) }, denied.toString())

        val observer = EvidenceDraft(REASON, 1, GOMAWO, "고마워마중상", "퇴근길 마중 소식 듣고 바로 고맙다며 리액션 보냄. 산타가 감동한 건 아님.").problems(sweet, rules)
        assertFalse(observer.any { reason -> "본인이 느낀 마음" in reason }, observer.toString())
    }

    @Test
    fun `부인 꼬리표는 덱에 두 번째부터 벌점이다`() {
        val first = EvidenceDraft(REASON, 1, GOMAWO, "고마워마중상", "퇴근길 마중 소식 듣고 바로 고맙다고 보냄. 산타가 감동한 건 아님.")
        val second = EvidenceDraft(REASON, 2, HWAITING, "출근화이팅상", "내일 출근 얘기에 둘 다 힘내자고 보냄. 산타가 부러운 건 아님.")
        val reasons = EvidenceDrafts(listOf(first)).problemsOf(second, sweet, rules, "", null, emptyList())

        assertTrue(reasons.any { reason -> "부인 꼬리표를 또" in reason && !RoastSeverity.isHard(reason) }, reasons.toString())
    }

    @Test
    fun `앞뒤 창에 근거 없는 부정 판단과 상대와 갑분 꼴은 떨어진다`() {
        val ignored = EvidenceDraft(REASON, 2, HWAITING, "출근화이팅상", "내일 출근 얘기에 둘 다 힘내자고 보냄. 다른 사람 말은 무시함.").problems(sweet, rules)
        assertTrue(ignored.any { reason -> "근거 없는 부정 판단(무시" in reason && RoastSeverity.isHard(reason) }, ignored.toString())

        val partner = TextProblems.of("상대 진상 소식에 리액션함.", RoastTextKind.VERDICT_LINE, sweet, rules).toList()
        assertTrue(partner.any { reason -> "금지어(상대)" in reason }, partner.toString())
        val mood = TextProblems.of("갑자기 분위기 고깃집임.", RoastTextKind.VERDICT_LINE, sweet, rules).toList()
        assertTrue(mood.any { reason -> "금지어(갑자기 분위기)" in reason }, mood.toString())
    }

    @Test
    fun `판정 한 줄과 마지막 한 줄에 구간 이름이나 구간 문구를 그대로 쓰면 떨어진다`() {
        val verdict = RoastChecks.verdictProblemsOf("'고마워' 폭탄으로 썰매 탑승 완료.", sweet, rules)
        assertTrue(verdict.any { reason -> "구간 문구를 그대로 옮겼다(썰매 탑승 완료" in reason && RoastSeverity.isHard(reason) }, verdict.toString())
        assertTrue(finalReasons("'고마워' 남발로 썰매 짐칸 예약됨.").any { reason -> "구간 문구를 그대로 옮겼다" in reason })
    }

    @Test
    fun `마지막 한 줄은 순위 자리나 도착 말과 대표 버릇 낱말이 빠지면 무거운 벌점이고 판정 한 줄과 낱말 둘을 겹치면 떨어진다`() {
        assertTrue(finalReasons("'고마워' 남발하다 컷 위로 넉넉.").any { reason -> "순위 자리가 빠졌다" in reason && RoastSeverity.isHard(reason) }, "13차부터 순위 자리는 꼭 쓴다")
        assertTrue(finalReasons("'고마워' 남발로 {rank} 확정.").none { reason -> RoastSeverity.isHard(reason) }, finalReasons("'고마워' 남발로 {rank} 확정.").toString())
        assertTrue(finalReasons("출근 응원 값으로 {rank} 출발.").any { reason -> "대표 버릇 낱말이 빠졌다" in reason && !RoastSeverity.isHard(reason) })

        val context = ConclusionContext("출근 화이팅 보내고 바로 잠듦.")
        val shared = ConclusionDraft("고마워왕", 1, GOMAWO, "출근 화이팅 값으로 '고마워' 선물 배송.").checks(sweet, rules, context)
            .first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons
        assertTrue(shared.any { reason -> ConclusionDraft.SHARED_WITH_VERDICT in reason && RoastSeverity.isHard(reason) }, shared.toString())
    }

    @Test
    fun `순위 자리는 조회 때 상단 순위와 같은 순위 말로 채운다`() {
        assertEquals("'고마워' 남발로 4명 중 2등 확정.", ConclusionDraft.withRank("'고마워' 남발로 {rank} 확정.", "4명 중 2등"))
        assertEquals("고마워 값으로 선물 배송.", ConclusionDraft.withRank("고마워 값으로 선물 배송.", "4명 중 2등"))
    }

    @Test
    fun `라벨 첫 낱말이 대화에 없으면 그 줄기를 돌려주고 대화 낱말과 평가 낱말은 받는다`() {
        assertEquals("자취요리망", sweet.inventedLabelHeadIn("자취요리망상", rules.labelSuffix, rules))
        assertNull(sweet.inventedLabelHeadIn("회비수거상", rules.labelSuffix, rules))
        assertNull(sweet.inventedLabelHeadIn("감동연발상", rules.labelSuffix, rules), "평가 낱말은 받는다")
    }

    @Test
    fun `칭호 왕 끝은 띄어 쓰든 붙여 쓰든 받고 장인 끝은 벌점이다`() {
        listOf("독촉왕", "정산 왕").forEach { title ->
            val reasons = TextProblems.of(title, RoastTextKind.TITLE, sweet, rules).toList()
            assertFalse(reasons.any { reason -> "칭호 끝말 금지" in reason || "금지 끝말" in reason }, "$title $reasons")
        }
        assertTrue(TextProblems.of("응원 장인", RoastTextKind.TITLE, sweet, rules).toList().any { reason -> "칭호 끝말 금지" in reason })
    }

    @Test
    fun `밈 틀은 지금 도는 틀 셋을 자리마다 하나씩 정해 주고 틀은 덱에 한 번이다`() {
        val angles = RoastAngles.of(rules.currentFramesFor(SEED), 3)
        val frames = angles.toList().mapNotNull(AngleHint::frame)

        assertEquals(RoastAngles.FRAMES_PER_DECK, frames.size, angles.toList().toString())
        assertEquals(frames.distinct(), frames)
        assertTrue(frames.none { frame -> "건 아님" in frame }, "Tier C 틀은 정해 주지 않는다")
        assertTrue(angles.toList().all { hint -> hint.options.size == 3 })
        assertEquals(listOf("verdict_line", "evidence[0]", "evidence[1]", "evidence[2]", "conclusion.final_line", "santa_memo"), angles.toList().map(AngleHint::field))
        assertTrue("\"angles\"" in sweet.inputText(mapper))
    }

    @Test
    fun `편집이 고른 후보는 벌점보다 먼저 고르고 다듬은 문장은 떨어지면 고른 후보로 돌아간다`() {
        val raw = """{"verdict_line_options":["'화이팅' 던지고 바로 잘 준비함.","'고마워' 연타로 퇴근길 접수함."],""" +
            """"evidence":[],"conclusion":{"title_options":["고마워왕"],"hero_line_id":1,"hero_chip_key":"$GOMAWO","final_line_options":["'고마워' 남발로 {rank} 확정."],"santa_memo_options":["고마워 남발해도 이번엔 봐줌."]}}"""
        val plain = RoastReview.of(raw, sweet, rules, mapper)
        val chosen = plain.output?.verdictLine
        val other = listOf("'화이팅' 던지고 바로 잘 준비함.", "'고마워' 연타로 퇴근길 접수함.").first { text -> text != chosen }

        val picked = RoastReview.of(raw, sweet, rules, mapper, preferences = RoastPreferences(mapOf("verdict_line" to listOf(other))))
        assertEquals(other, picked.output?.verdictLine)
        val badRewrite = RoastReview.of(raw, sweet, rules, mapper, preferences = RoastPreferences(mapOf("verdict_line" to listOf("상대 말에 7번 고마워함.", other))))
        assertEquals(other, badRewrite.output?.verdictLine, "떨어진 다듬은 문장 대신 편집이 고른 후보")
    }

    @Test
    fun `편집 요청은 필드마다 넘길 만한 후보만 싣고 편집 응답은 번호와 다듬은 문장을 선호로 바꾼다`() {
        val raw = """{"verdict_line_options":["'화이팅' 던지고 바로 잘 준비함.","상대 말에 7번 고마워함."],""" +
            """"evidence":[],"conclusion":{"title_options":["고마워왕"],"hero_line_id":1,"hero_chip_key":"$GOMAWO","final_line_options":["'고마워' 남발로 {rank} 확정."],"santa_memo_options":["고마워 남발해도 이번엔 봐줌."]}}"""
        val review = RoastReview.of(raw, sweet, rules, mapper)
        val request = checkNotNull(sweet.editRequest(review.candidates, checkNotNull(review.output).conclusion))
        val verdict = checkNotNull(request.fieldNamed("verdict_line"))

        assertEquals("'화이팅' 던지고 바로 잘 준비함.", verdict.options.first().text)
        assertTrue(verdict.options.first().repair.isEmpty(), "통과한 후보는 고칠 사유가 없다")
        assertTrue(verdict.options.drop(1).all { option -> option.repair.isNotEmpty() }, "기계적 사유로만 떨어진 후보는 그 사유와 함께 싣는다(21판)")
        assertEquals("A", verdict.options.first().angle)
        assertFalse("transcript" in mapper.writeValueAsString(request))

        val edit = RoastEdit.from("""{"picks":[{"field":"verdict_line","index":0,"rewrite":"'화이팅' 보내고 바로 이불 속 직행함."},{"field":"없는필드","index":0,"rewrite":""}]}""", mapper)
        val preferences = edit.toPreferences(request)
        assertEquals(1, preferences.size())
        assertEquals(1, preferences.rewriteCount())
        assertEquals(0, preferences.rankOf("verdict_line", "'화이팅' 보내고 바로 이불 속 직행함."))
        assertEquals(RoastEdit.EMPTY.size(), RoastEdit.from("not json", mapper).size())
    }

    @Test
    fun `대화에 없는 낱말 하나만 걸린 후보는 그 낱말을 빼고 다듬을 후보로 넘긴다`() {
        val candidate = CandidateText(0, "자물쇠 멘트 날리고 화이팅 붙임. 감격한 건 아님.", listOf("line: ${EvidenceDraft.INVENTED}(자물쇠, 힌트)", "line: 끝이 밋밋하다(…)"))
        assertEquals("자물쇠", candidate.fixWord())
        assertTrue(candidate.isEditable())
        assertNull(CandidateText(0, "x", listOf("숫자 표현(세 번)", "line: ${EvidenceDraft.INVENTED}(자물쇠, 힌트)")).fixWord())
    }

    @Test
    fun `둘이 나눈 대화의 친구 소환 문구는 둘 사이 순위처럼 읽히지 않는다`() {
        val calls = GiftVerdict.friendCallsOf(true, false) + GiftVerdict.friendCallsOf(false, false)
        assertTrue(calls.none { call -> "둘 중" in call || "누가 더" in call }, calls.toString())
    }

    @Test
    fun `앞뒤 창은 날짜가 바뀌거나 삼십 분보다 벌어지면 끊는다`() {
        val messages = listOf(
            message(0, "어제 얘기", PARTNER), message(40, "빨리 와 몸풀어야 됨"), message(45, "ㅇㅋ 간다", PARTNER), message(90, "다음 얘기", PARTNER),
        )
        val contexts = LineContexts.of(messages, setOf(1), rules, null, "", mutableListOf(), mutableListOf())

        assertEquals(listOf("뒤1 [다른 사람] 05-09 10:45 +5분|ㅇㅋ 간다"), contexts.toInput(listOf(1)).getValue("1"))
    }

    @Test
    fun `선물 덱은 깎인 말 자리가 없어도 근거 카드를 셋으로 늘릴 때 깎인 말 한 장을 둔다`() {
        assertEquals(RoastSlots(2, 1, 0), RoastSlots(2, 0, 0).raisedTo(3))
        assertEquals(RoastSlots(2, 1, 0), RoastSlots(1, 1, 0).raisedTo(3))
    }

    @Test
    fun `나쁜 버릇 칩이 없는 선물 덱도 안 쓴 버릇 칩으로 말풍선을 붙인 깎인 말을 둔다`() {
        val fallback = TestRoasts.catalog.fallback
        val brief = briefOf(
            GIFT, listOf(phrase("gomawo", "고마워", "53번"), phrase("hwaiting", "화이팅", "18번"), phrase("rejeondeu", "레전드", "34번")),
            listOf("고마워 자기 진짜 최고야", "내일 출근하는 우리 둘 다 화이팅", "이번 여행 사진 진짜 레전드다"), RoastSlots(2, 1, 0), transcript = true,
        )
        val reasons = listOf(
            RoastEvidence(EvidenceKind.REASON, 1, GOMAWO, null, "고마워 자기 진짜 최고야", "고마워마중상", "퇴근길 마중에 고맙다고 보냄. 산타가 감동한 건 아님.", RoastSource.AI),
            RoastEvidence(EvidenceKind.REASON, 2, HWAITING, null, "내일 출근하는 우리 둘 다 화이팅", "출근화이팅상", "출근 얘기에 힘내자고 보냄. 본인은 바로 잘 준비함.", RoastSource.AI),
        )
        val bare = RoastEvidence(EvidenceKind.CUT, null, "dimension_respectful_communication", null, null, "존중조연상", "존중 점수가 꼴찌 줄에 섰음.", RoastSource.FALLBACK)
        val deck = brief.finishedDeck(RoastEvidences(reasons + bare), fallback)

        val cut = deck.toList().single { card -> card.kind == EvidenceKind.CUT }
        assertEquals("phrase_rejeondeu", cut.chipKey, deck.toList().toString())
        assertTrue(cut.quote != null, cut.toString())
    }

    @Test
    fun `편집 입력은 대화 전문 없이 가린 앞뒤 창만 싣고 다른 사람 이름은 싣지 않는다`() {
        val messages = listOf(
            message(0, "박승우 경기 곧 시작", PARTNER), message(1, "승우형 빨리 와 몸풀어야 됨"), message(2, "ㅇㅋ 간다", PARTNER),
        ) + (1..PPALRI_LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }
        val brief = TestRoasts.brief(messages)
        val field = FieldCandidates("evidence[0]", listOf(CandidateText(0, "경기 시작 전에 빨리 오라고 재촉함. 산타가 놀란 건 아님.", emptyList())), null, 1)
        val json = mapper.writeValueAsString(checkNotNull(brief.editRequest(listOf(field), ConclusionDraft("", null, null, ""))))

        assertTrue("[다른 사람]" in json, json)
        assertFalse("승우" in json, json)
        assertFalse("transcript" in json, json)
    }

    @Test
    fun `순위 자리를 두 번 쓰거나 앞에 순위 말을 붙이거나 뒤에 한글을 붙이면 떨어지고 가장 긴 순위로 채워 30자를 넘어도 떨어진다`() {
        val hard = { text: String -> finalReasons(text).filter(RoastSeverity::isHard) }

        assertTrue(hard("'고마워' 남발로 {rank} 확정.").isEmpty(), hard("'고마워' 남발로 {rank} 확정.").toString())
        assertTrue(hard("'고마워' {rank} {rank} 확정.").any { reason -> "두 번 넘게" in reason })
        assertTrue(hard("'고마워' 남발로 전국 {rank} 확정.").any { reason -> "앞에 순위 말" in reason })
        assertTrue(hard("'고마워' 남발로 4명 중 {rank} 확정.").any { reason -> "앞에 순위 말" in reason })
        assertTrue(hard("'고마워' 남발로 {rank}로 직행.").any { reason -> "뒤에 한글" in reason })
        assertTrue(hard("'고마워' 남발로 {rank}등 확정.").any { reason -> "뒤에 한글" in reason })
        assertTrue(hard("'고마워' 폭탄 퇴근길 마중 끝에 {rank} 확정.").any { reason -> "순위를 채우면" in reason })
        assertTrue(hard("'고마워' 남발로 참가자 {rank} 확정.").any { reason -> "앞에 순위 말" in reason })
        assertTrue(hard("'고마워' 남발로 {rank} 등 확정.").any { reason -> "뒤에 한글" in reason })
        assertTrue(hard("'고마워' 남발로 {rank} 위 확정.").any { reason -> "뒤에 한글" in reason })
        assertTrue(hard("'고마워' 남발로 {rank} 위로감 받음.").none { reason -> "뒤에 한글" in reason }, "띄어 쓴 다른 낱말의 '위'는 잡지 않는다")
    }

    /**
     * 글자 수 경계: 작가 글 상한(마지막 한 줄 22자)은 순위 자리를 검사용 대신 말 '전국 등수'(5자)로 바꿔 잰다. 가장 긴 순위 말 '참가자 99명 중 99등'(13자)으로 채우면
     * 22 - 5 + 13 = 30자라 채운 길이 상한(30자) 안이다. 작가 글 상한을 지킨 순위 자리 줄은 채운 길이로 떨어지지 않는다.
     */
    @Test
    fun `작가 글 상한을 지킨 순위 자리 줄은 가장 긴 순위로 채워도 30자 안이다`() {
        val writerMax = RoastTextKind.FINAL_LINE.maxLength
        assertTrue(writerMax - STAND_IN.length + LONGEST_RANK.length <= MAX_RANKED_LENGTH)
        val line = "'고마워' 남발 끝에 {rank} 확정함."

        assertEquals(writerMax, line.replace("{rank}", STAND_IN).length, "작가 글 상한에 꼭 맞는 줄")
        assertTrue(finalReasons(line).none { reason -> "순위를 채우면" in reason }, finalReasons(line).toString())
    }

    @Test
    fun `판정 한 줄과 겹친 대표 버릇 낱말과 흔한 부사는 겹침으로 세지 않는다`() {
        val context = ConclusionContext("'고마워' 진짜 연타로 퇴근길 접수함.")
        val reasons = ConclusionDraft("고마워왕", 1, GOMAWO, "'고마워' 진짜 남발로 선물 배송.").checks(sweet, rules, context)
            .first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons

        assertFalse(reasons.any { reason -> ConclusionDraft.SHARED_WITH_VERDICT in reason }, reasons.toString())
    }

    @Test
    fun `부인 꼬리표는 박자 어디의 마음 낱말이든 보고 아니었음과 것은 아님 꼴도 잡는다`() {
        listOf("퇴근길 마중 듣고 바로 고맙다고 보냄. 감동해서 보낸 건 아니었음.", "퇴근길 마중 듣고 바로 고맙다고 보냄. 감동한 것은 아님.").forEach { line ->
            val reasons = EvidenceDraft(REASON, 1, GOMAWO, "고마워마중상", line).problems(sweet, rules)
            assertTrue(reasons.any { reason -> "본인이 느낀 마음을 부인했다" in reason }, "$line $reasons")
        }
    }

    @Test
    fun `부정 판단은 낱말 꼴로 보고 먹는 말 씹다는 막지 않는다`() {
        assertEquals(null, rules.negativeJudgementIn("떡볶이 씹다가 답장함."))
        assertTrue(rules.negativeJudgementIn("부탁을 또 안 들음.") != null)
        assertTrue(rules.negativeJudgementIn("의견 무시함.") != null)
    }

    private fun finalReasons(text: String): List<String> =
        ConclusionDraft("고마워왕", 1, GOMAWO, text).checks(sweet, rules).first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 5, 9, 10, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val GIFT = 8353
        private const val REASON = "reason"
        private const val GOMAWO = "phrase_gomawo"
        private const val HWAITING = "phrase_hwaiting"
        private const val PARTNER = "상대"
        private const val SEED = 7
        private const val HEAVY = 5

        /** 검사할 때 순위 자리 대신 넣는 말, 가장 긴 순위 말, 채운 길이 상한([ConclusionDraft]의 비공개 상수와 같은 값). */
        private const val STAND_IN = "전국 등수"
        private const val LONGEST_RANK = "참가자 99명 중 99등"
        private const val MAX_RANKED_LENGTH = 30
        private const val PPALRI_LINES = 30
        private const val MINUTES_PER_DAY = 1_440L
    }
}
