package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 13차(작가 프롬프트 18판): 이름 가리기 회귀, 근거 판정, 훅 줄 표시, 카드 살리기, 밈 틀 메뉴, 결론 꼴, 판정·한마디·칭호 근거, 말수 적은 사람.
 * 예문은 이 테스트를 위해 새로 지은 합성 문장이다(합성 대화 여섯 개와 골드 덱 문장을 옮기지 않는다).
 */
class RecapRound13Test {
    private val rules = TestRoasts.catalog.rules

    /** 합성 '운동 모임' 덱: '가자' 27번, '헉' 9번. 말풍선은 이 테스트를 위해 지었다. */
    private val gym = briefOf(
        GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "9번")),
        listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 그냥 가자", "다들 헬스 가자 오늘은 하체"),
        RoastSlots(2, 1, 0), quotes = listOf("가자"), transcript = true,
    )

    @Test
    fun `차례 말 번째는 다른 사람이 두 번째야라고 해도 이름으로 배우지 않는다`() {
        assertNull(NameStems(rules.nameSurnames.toSet(), rules.nameExceptions.toSet()).split("번째야"))
        assertFalse("번째" in rules.scrub("이번엔 두 번째야").names)
        assertTrue(rules.bareGivenNamesIn("두 번째야") { false }.isEmpty())

        val messages = listOf(message(0, "이번 주만 세 번째 지각 아님?"), message(1, "아니 두 번째야", PARTNER))
        val masked = mutableListOf<String>()
        val learned = mutableListOf<String>()
        val contexts = LineContexts.of(messages, setOf(1), rules, null, "이번 주만 세 번째 지각 아님?", masked, learned)

        assertFalse("번째" in learned, learned.toString())
        assertEquals(listOf("뒤1 [다른 사람] 06-12 20:01 +1분|아니 두 번째야"), contexts.toInput(listOf(1)).getValue("1"))
    }

    @Test
    fun `앞뒤 창의 요일과 해야 꼴은 이름으로 가리지 않고 성명 꼴은 그대로 가린다`() {
        assertTrue(rules.bareFullNamesIn("오늘 신청해야 목요일 도착함") { false }.isEmpty())
        assertTrue(rules.bareFullNamesIn("이제 김번째 시도함") { false }.isEmpty(), "차례 말 끝은 세 글자도 이름이 아니다")
        assertEquals(listOf("박서진"), rules.bareFullNamesIn("박서진 오늘 신청해야 목요일 도착함") { false })
    }

    @Test
    fun `본인 말풍선의 짧은 조각은 작은따옴표로 들 수 있고 길거나 대화에 없는 인용은 떨어진다`() {
        assertTrue(quoteReasons("'놓고 옴' 한마디로 수영 접음.").isEmpty())
        assertTrue(quoteReasons("'수영복 놓고 옴 그냥' 하고 끝냄.").any { reason -> "목록 밖 인용" in reason })
        assertTrue(quoteReasons("'물 차갑다'로 수영 접음.").any { reason -> "목록 밖 인용" in reason })
    }

    @Test
    fun `칩 값의 수는 판정 한 줄과 마지막 한 줄에 써도 지어낸 수가 아니다`() {
        val verdict = RoastChecks.verdictProblemsOf("'가자' 27번에 산타도 따라감.", gym, rules)
        assertFalse(verdict.any { reason -> "숫자 표현" in reason }, verdict.toString())
        val invented = RoastChecks.verdictProblemsOf("'가자' 31번에 산타도 따라감.", gym, rules)
        assertTrue(invented.any { reason -> "숫자 표현" in reason && RoastSeverity.isHard(reason) }, invented.toString())
    }

    @Test
    fun `순위 자리 뒤에는 받침과 상관없는 조사만 붙일 수 있다`() {
        assertFalse(finalReasons("{rank}도 결국 '가자'.").any { reason -> "순위 자리 뒤에" in reason })
        assertTrue(finalReasons("{rank}은 '가자' 덕.").any { reason -> "순위 자리 뒤에" in reason }, "'곧 나올 등수은'이 된다")
        assertTrue(finalReasons("{rank}로 끝난 '가자'.").any { reason -> "순위 자리 뒤에" in reason && RoastSeverity.isHard(reason) })
        assertTrue(finalReasons("{rank}등 찍은 '가자'.").any { reason -> "순위 자리 뒤에" in reason })
    }

    @Test
    fun `관찰이 깨끗하면 펀치의 비유 낱말 하나는 받고 둘째 낱말부터 무거운 벌점이다`() {
        val one = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음.").problems(gym, rules)
        assertTrue(one.none { reason -> EvidenceDraft.INVENTED_SCENE in reason || EvidenceDraft.INVENTED in reason }, one.toString())
        val two = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 혼자 정해 올림. 고무장갑이랑 영양제가 같이 날아옴.").problems(gym, rules)
        assertTrue(two.any { reason -> EvidenceDraft.INVENTED_SCENE in reason && !RoastSeverity.isHard(reason) }, two.toString())
    }

    @Test
    fun `라벨이 고른 말풍선의 한 글자 말로 시작하면 지어낸 첫머리가 아니다`() {
        assertNull(gym.inventedLabelHeadIn("헉빈손상", rules.labelSuffix, rules, 2))
        assertEquals("헉빈손", gym.inventedLabelHeadIn("헉빈손상", rules.labelSuffix, rules, 1))
    }

    @Test
    fun `정산과 회비는 대화에 없으면 지어낸 낱말이고 덱 공용 사무 낱말은 받는다`() {
        assertEquals("정산", gym.inventedNounIn("정산 공지로 수영 소집함.", rules))
        assertNull(gym.inventedNounIn("수영 출석부에 고지서까지 붙임.", rules))
    }

    @Test
    fun `다른 사람이 뒤집은 말과 본인이 뒤집은 말과 바로 실행한 말에 훅 표시를 붙인다`() {
        val messages = listOf(
            message(0, "5분 안에 도착한다 진짜로"), message(1, "아니 아직 집이라며", PARTNER),
            message(30, "오늘 저녁은 샐러드만 먹음"), message(31, "아 근데 치킨 남은 거 있음"),
            message(70, "회의실 내가 잡을게"), message(71, "방금 예약 완료"),
            message(120, "다들 고생했어 오늘"),
        )
        val hooks = LineContexts.hooksOf(messages, rules.hookMarks)

        assertEquals(listOf(HookFlag.REPLY_FLIP), hooks.flagsOf(1))
        assertTrue(HookFlag.SELF_FLIP in hooks.flagsOf(2), hooks.flagsOf(2).toString())
        assertTrue(HookFlag.FOLLOW_THROUGH in hooks.flagsOf(4), hooks.flagsOf(4).toString())
        assertTrue(hooks.flagsOf(6).isEmpty())
        val asked = LineContexts.hooksOf(listOf(message(0, "주말에 바둑 두러 감"), message(1, "몇 시에 끝나는지 알려 줄 수 있어?", PARTNER)), rules.hookMarks)
        assertTrue(asked.flagsOf(1).isEmpty(), "긴 새 질문은 뒤집는 답이 아니다")
        assertEquals(mapOf("1" to listOf(HookFlag.CHIP_NUMBER)), LineHooks(mapOf(1 to setOf(HookFlag.REPLY_FLIP, HookFlag.CHIP_NUMBER))).toInput(listOf(1), emptySet()))
    }

    @Test
    fun `훅 표시 붙은 줄을 칩 줄 앞에 세우고 작가 입력과 편집 입력에 표시를 싣는다`() {
        val messages = listOf(message(0, "오늘 빨리 모여 하체 하는 날"), message(1, "아니 어제도 하체였잖아", PARTNER)) +
            (1..GYM_LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }
        val brief = TestRoasts.brief(messages)
        val key = checkNotNull(brief.facts.keys().firstOrNull { key -> brief.phraseOf(key) == "빨리" })

        assertEquals(1, brief.quoteLinesOf(key).first(), brief.quoteLinesOf(key).toString())
        assertEquals(listOf(HookFlag.REPLY_FLIP, HookFlag.CHIP_NUMBER), brief.hooksOf(1))
        val json = TestRoasts.mapper.writeValueAsString(brief.input())
        assertTrue("\"hooks\":{\"1\":[\"reply_flip\",\"chip_number\"]" in json, json.substringAfter("\"hooks\"").take(80))
        val field = FieldCandidates("evidence[0]", listOf(CandidateText(0, "하체 하자고 소집함. 돌아온 답은 어제도 하체였다는 말임.", emptyList())), key, 1)
        val edit = TestRoasts.mapper.writeValueAsString(checkNotNull(brief.editRequest(listOf(field), ConclusionDraft("", null, null, ""))))
        assertTrue("\"hooks\":[\"reply_flip\",\"chip_number\"]" in edit, edit)
    }

    @Test
    fun `막별 말풍선을 줄일 때 훅 표시 붙은 옛 줄을 덤 몫으로 더 담는다`() {
        val lines = RoastLines((1..TRIM_LINES).map { number -> RoastLine(number, LocalDateTime.of(2026, 6, 12, 20, number), "가나다라 $number", emptyList()) })
        val budget = lines.trimmed(Int.MAX_VALUE).toInputLength(2)

        assertEquals(setOf(TRIM_LINES - 1, TRIM_LINES), lines.trimmed(budget).numbers())
        assertEquals(setOf(1, TRIM_LINES - 1, TRIM_LINES), lines.trimmed(budget, setOf(1)).numbers())
    }

    private fun RoastLines.toInputLength(count: Int): Int = toActs().flatMap(RoastTranscriptAct::lines).takeLast(count).sumOf(String::length)

    @Test
    fun `칩과 맞지 않아 떨어질 카드는 같은 말풍선에 맞는 다른 칩으로 바꿔 끼워 살린다`() {
        val brief = briefOf(
            GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "9번")),
            listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 큰일남", "다들 헬스 가자 오늘은 하체"), RoastSlots(1, 1, 0), quotes = listOf("가자"), transcript = true,
        )
        val answer = answerOf(
            card(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음."),
            card(CUT, 2, GAJA, "헉수영상", "수영 가는 날 수영복을 놓고 나타남. 산타는 대여점부터 찾는 중임."),
        )
        val review = RoastReview.of(answer, brief, rules, TestRoasts.mapper)

        val cut = checkNotNull(review.output).evidence.toList()[1]
        assertEquals(HEOK, cut.chipKey, review.checks.toList().toString())
        assertTrue(review.checks.passed(EvidenceDrafts.fieldOf(1)), review.checks.toList().toString())
    }

    @Test
    fun `관찰 문장의 지어낸 낱말 하나만 걸린 카드는 그 어절을 빼고 다시 재서 살린다`() {
        val trimmed = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 요트처럼 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음.").withoutWord("요트")
        assertEquals("아침 수영 일정을 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음.", trimmed?.line)
        assertNull(EvidenceDraft(REASON, 1, GAJA, "수영소집상", "요트처럼 올림. 끝.").withoutWord("요트"))
        assertNull(EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 요트가 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음.").withoutWord("요트"), "주어 어절은 빼지 않는다")

        val answer = answerOf(
            card(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 요트처럼 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음."),
            card(CUT, 2, HEOK, "헉수영상", "수영 가는 날 수영복을 놓고 나타남. 산타는 대여점부터 찾는 중임."),
        )
        val review = RoastReview.of(answer, gym, rules, TestRoasts.mapper)

        assertEquals("아침 수영 일정을 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음.", checkNotNull(review.output).evidence.toList()[0].line)
    }

    @Test
    fun `프롬프트 예문을 여섯 자 이어서 옮기면 떨어지고 밈 틀 표기와 이 사람 대화 말은 겹쳐도 받는다`() {
        val copied = TextProblems.copiedExampleRun("수영장에 혼자 라우럴 외치는 중임.", gym, rules).toList()
        assertTrue(copied.any { reason -> TextProblems.COPIED_RUN in reason && RoastSeverity.isHard(reason) }, copied.toString())
        assertTrue(TextProblems.of("수영장에 혼자 라우럴 외치는 중임.", RoastTextKind.SANTA_MEMO, gym, rules).toList().none { reason -> TextProblems.COPIED_RUN in reason }, "서버 문장 검사는 예문 겹침을 보지 않는다")
        assertNull(rules.exampleOverlapIn("헬스 미루다 수영반에 와졌어.") { false })
        assertNull(rules.exampleOverlapIn("수영장에 혼자 라우럴 외치는 중임.") { true })
    }

    @Test
    fun `덱에 정해 주는 밈 틀을 두 번 쓰면 떨어지고 각도 B는 맞는 틀만 고르는 메뉴다`() {
        val first = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "수영 일정 공지에 답이 안 옴. 어차피 오늘 울려고 했음.")
        val second = EvidenceDraft(CUT, 2, HEOK, "헉수영상", "수영복 놓고 온 날 혼자 수영장 앞에 섬. 어차피 오늘 울려고 했음.")
        val reasons = EvidenceDrafts(listOf(first)).problemsOf(second, gym, rules, "", null, emptyList())
        assertTrue(reasons.any { reason -> "밈 틀(" in reason && "두 번 썼다" in reason && RoastSeverity.isHard(reason) }, reasons.toString())

        val angles = RoastAngles.of(rules.currentFramesFor(SEED), 3)
        assertTrue(angles.toList().all { hint -> "frame_menu" in hint.options[1] && "틀 없이" in hint.options[1] }, angles.toList().toString())
        assertEquals(angles.toList().mapNotNull(AngleHint::frame).distinct(), angles.frameMenu())
        assertTrue("\"frame_menu\"" in TestRoasts.mapper.writeValueAsString(TestRoasts.brief(swimMessages()).input()))
    }

    @Test
    fun `깎인 말이 없는 덱은 놓을 버릇이 셋 이상이면 굳이 하나 꼽자면 한 장을 더한다`() {
        val brief = briefOf(
            GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "9번"), phrase("ppalri", "빨리", "33번")),
            listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 큰일남", "다들 헬스 가자 오늘은 하체", "빨리 와 진짜 늦음 큰일"),
            RoastSlots(2, 0, 0), quotes = listOf("가자"), transcript = true,
        )
        val reasons = listOf(
            RoastEvidence(EvidenceKind.REASON, 1, GAJA, null, "내일 아침 수영 가자 일곱 시 반", "수영소집상", "아침 수영 일정을 혼자 정해 올림. 단톡에 온 건 출석부가 전부였음.", RoastSource.AI),
            RoastEvidence(EvidenceKind.REASON, 2, HEOK, null, "헉 수영복 놓고 옴 큰일남", "헉수영상", "수영 가는 날 수영복을 놓고 나타남. 산타는 대여점부터 찾는 중임.", RoastSource.AI),
        )
        val deck = brief.finishedDeck(RoastEvidences(reasons), TestRoasts.catalog.fallback)

        val cut = deck.toList().single { card -> card.kind == EvidenceKind.CUT }
        assertEquals("phrase_ppalri", cut.chipKey)
        assertEquals(4, cut.lineId)
        assertEquals(3, deck.size())
    }

    @Test
    fun `회귀 - 따옴표로 쪼개거나 띄어쓰기를 바꿔도 다른 사람 말을 여덟 자 넘게 옮기면 베낌이다`() {
        val messages = listOf(message(0, "주말에 장갑 꼭 돌려줄게 진짜로"), message(2, "지난번에도 그 소리 들었는데", PARTNER)) +
            (1..GYM_LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }
        val brief = TestRoasts.brief(messages)

        assertTrue(brief.copiedIn("돌아온 답은 '지난번에도' 그 소리 들었다는 말임.") != null, "따옴표로 쪼갠 상대 말")
        assertTrue(brief.copiedIn("돌아온 답은 지난 번에도 그소리 들었다는 말임.") != null, "띄어쓰기만 바꾼 상대 말")
        assertTrue(brief.copiedIn("돌아온 답은 그 소리 들었는데였음.") != null, "띄어쓰기 포함 8자 이상 그대로 옮긴 상대 말")
        assertNull(brief.copiedIn("돌아온 답은 같은 약속을 또 들었다는 말임."))

        val quoted = TextProblems.of("돌아온 답은 '지난번에도'였음.", RoastTextKind.EVIDENCE_LINE, brief, rules, null, emptyList(), brief.ownSceneOf(1), brief.partnerSceneOf(1))
        assertTrue(quoted.toList().any { reason -> "목록 밖 인용(지난번에도)" in reason }, "다른 사람 말은 한 어절 네 자까지만 든다 $quoted")
        val short = TextProblems.of("돌아온 답은 '소리' 한마디였음.", RoastTextKind.EVIDENCE_LINE, brief, rules, null, emptyList(), brief.ownSceneOf(1), brief.partnerSceneOf(1))
        assertTrue(short.toList().none { reason -> "목록 밖 인용" in reason }, short.toString())
    }

    private fun swimMessages(): List<ScoringMessage> = listOf(message(0, "오늘 빨리 모여 하체 하는 날"), message(1, "아니 어제도 하체였잖아", PARTNER)) +
        (1..GYM_LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }

    @Test
    fun `마지막 한 줄은 순위 자리가 없으면 떨어지고 확정이나 접수로 끝내면 무거운 벌점이다`() {
        assertTrue(finalReasons("'가자' 외치다 선물 배송 출발.").any { reason -> "순위 자리가 빠졌다" in reason && RoastSeverity.isHard(reason) })
        val ended = finalReasons("'가자' 남발 끝에 {rank} 확정.")
        assertTrue(ended.any { reason -> "닳은 결론 끝말(확정" in reason && RoastSeverity.penaltyOf(listOf(reason)) >= HEAVY }, ended.toString())
        assertTrue(finalReasons("{rank}도 결국 '가자'.").none(RoastSeverity::isHard), finalReasons("{rank}도 결국 '가자'.").toString())
    }

    @Test
    fun `덱마다 마지막 한 줄 꼴을 시드로 정해 입력에 싣고 마지막 한 줄이 떨어지면 그 꼴을 채워 순위를 품는다`() {
        val keys = (0 until SHAPE_SEEDS).mapNotNull { seed -> rules.finalShapeFor(seed)?.key }.toSet()
        assertTrue(keys.size >= MIN_SHAPES, keys.toString())

        val brief = TestRoasts.brief(swimMessages())
        val shape = checkNotNull(rules.finalShapeFor(0))
        assertTrue("\"final_shape\":\"${shape.phrase}\"" in TestRoasts.mapper.writeValueAsString(brief.input()))
        val filled = checkNotNull(brief.shapedFinal(null, rules))
        assertTrue(ConclusionDraft.RANK_SLOT in filled && "빨리" in filled, filled)
        val content = RoastSheet.EMPTY.toContent(brief, TestRoasts.catalog.fallback, rules)
        assertTrue(ConclusionDraft.RANK_SLOT in checkNotNull(content.conclusion).finalLine.text, content.conclusion?.finalLine?.text)
    }

    @Test
    fun `둘이 나눈 대화에서는 둘 사이 순위로 읽히는 말이 떨어지고 서버 문장에도 없다`() {
        val pair = briefOf(GIFT, listOf(phrase("gaja", "가자", "27번")), listOf("내일 아침 수영 가자 일곱 시 반"), RoastSlots(1, 0, 0), transcript = true, partners = 1)
        val reasons = TextProblems.of("'가자' 둘 중 누가 더 외쳤나 봄.", RoastTextKind.VERDICT_LINE, pair, rules).toList()
        assertTrue(reasons.any { reason -> "둘 사이 순위로 읽힌다" in reason && RoastSeverity.isHard(reason) }, reasons.toString())
        assertTrue(TextProblems.of("'가자' 둘 중 누가 더 외쳤나 봄.", RoastTextKind.VERDICT_LINE, gym, rules).toList().none { reason -> "둘 사이 순위" in reason })

        val content = RoastSheet.EMPTY.toContent(pair, TestRoasts.catalog.fallback, rules)
        val texts = listOfNotNull(content.verdictLine?.text, content.conclusion?.finalLine?.text, content.conclusion?.santaMemo?.text, content.conclusion?.title?.text) +
            content.evidence.toList().map(RoastEvidence::line)
        assertTrue(texts.none { text -> rules.pairRankIn(text) != null }, texts.toString())
    }

    @Test
    fun `판정 한 줄에 이 사람 대화에 없는 일을 넣으면 떨어진다`() {
        val reasons = RoastChecks.verdictProblemsOf("정산 독촉으로 수영 소집함.", gym, rules)
        assertTrue(reasons.any { reason -> "${EvidenceDraft.INVENTED}(정산" in reason && RoastSeverity.isHard(reason) }, reasons.toString())
        assertTrue(RoastChecks.verdictProblemsOf("'가자'로 수영 소집함.", gym, rules).none(RoastSeverity::isHard))
    }

    @Test
    fun `다른 사람이 곧바로 답한 장면을 조용하다고 쓰면 떨어진다`() {
        val messages = (0 until GYM_LINES).flatMap { day ->
            listOf(message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day"), message(day * MINUTES_PER_DAY + 2, "가는 중 오분만", PARTNER))
        }
        val brief = TestRoasts.brief(messages)
        val verdict = RoastChecks.verdictProblemsOf("'빨리' 재촉에 단톡 조용함.", brief, rules)
        assertTrue(verdict.any { reason -> EvidenceDraft.SILENCE in reason && RoastSeverity.isHard(reason) }, verdict.toString())
        assertNull(brief.silenceClaimIn("'빨리' 재촉에 다들 달려옴.", rules))
        assertNull(gym.silenceClaimIn("수영 공지에 단톡 조용함.", rules), "창이 없으면 침묵을 따지지 않는다")
    }

    @Test
    fun `칭호에 대표 칩 버릇 낱말이 없으면 떨어진다`() {
        val missing = ConclusionDraft("수영왕", 3, GAJA, "{rank}도 결국 '가자'.").checks(gym, rules).first { check -> check.field == ConclusionDraft.TITLE_FIELD }.reasons
        assertTrue(missing.any { reason -> "칭호에 대표 버릇 낱말이 없다" in reason && RoastSeverity.isHard(reason) }, missing.toString())
        val named = ConclusionDraft("가자 소집왕", 3, GAJA, "{rank}도 결국 '가자'.").checks(gym, rules).first { check -> check.field == ConclusionDraft.TITLE_FIELD }.reasons
        assertTrue(named.none { reason -> "칭호에 대표 버릇 낱말이 없다" in reason }, named.toString())
    }

    @Test
    fun `산타의 한마디가 다른 날 말풍선의 일을 엮으면 떨어지고 첫 문장의 지어낸 낱말도 떨어진다`() {
        val days = listOf(LocalDateTime.of(2026, 3, 2, 21, 0), LocalDateTime.of(2026, 5, 9, 21, 0), LocalDateTime.of(2026, 8, 1, 21, 0))
        val brief = briefOf(
            GIFT, listOf(phrase("gaja", "가자", "27번")), listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 큰일남", "다들 헬스 가자 오늘은 하체"),
            RoastSlots(2, 1, 0), quotes = listOf("가자"), transcript = true, times = days,
        )
        val crossed = ConclusionDraft("가자왕", 1, GAJA, "{rank}도 결국 '가자'.", "수영복 챙기고 헬스까지 '가자'로 끝냄.").memoCheck(brief, rules).reasons
        assertTrue(crossed.any { reason -> "다른 날 장면을" in reason && RoastSeverity.isHard(reason) }, crossed.toString())
        val invented = ConclusionDraft("가자왕", 1, GAJA, "{rank}도 결국 '가자'.", "요트 타러도 '가자'부터 칠 사람.").memoCheck(brief, rules).reasons
        assertTrue(invented.any { reason -> "${EvidenceDraft.INVENTED}(요트" in reason && RoastSeverity.isHard(reason) }, invented.toString())
    }

    @Test
    fun `짧은 말풍선 칩 카드는 네 음절보다 짧은 줄도 붙일 수 있고 말투 이야기도 떨어뜨리지 않는다`() {
        assertTrue(QuoteText.isShowable("3번") && QuoteText.isShowable("가지마"))
        assertFalse(QuoteText.isShowable("헐") || QuoteText.isShowable("ㅇㅋ"))
        val quotes = LineQuotes(listOf(LineQuote(1, "가지마", null), LineQuote(2, "내일 아침 수영 가자", null), LineQuote(3, "ㅇㅇ", null)))
        assertEquals(listOf(1), quotes.shortIds())

        val talk = EvidenceDraft(CUT, 2, HEOK, "헉존댓말상", "수영복 놓고 온 날 갑자기 존댓말로 사과함. 산타는 대여점부터 찾는 중임.").problems(gym, rules)
        assertTrue(talk.none { reason -> "말투 이야기" in reason }, talk.toString())
    }

    @Test
    fun `말수 적은 사람은 작가 입력에 quiet를 싣고 앞뒤 창을 더 많이 싣는다`() {
        val messages = SPORTS.flatMapIndexed { day, sport ->
            listOf(message(day * MINUTES_PER_DAY, "빨리 와 진짜 오늘 $sport 늦음"), message(day * MINUTES_PER_DAY + 1, "가는 중 오분만", PARTNER))
        }
        val input = TestRoasts.brief(messages).input()

        assertEquals(true, input.quiet)
        assertTrue(input.contexts.size > NORMAL_CONTEXT_LINES_PER_CHIP, input.contexts.keys.toString())
    }

    private fun card(kind: String, lineId: Int, chip: String, label: String, line: String): Map<String, Any> =
        mapOf("kind" to kind, "line_id" to lineId, "chip_key" to chip, "label" to label, "line" to line)

    private fun answerOf(vararg cards: Map<String, Any>): String = TestRoasts.mapper.writeValueAsString(
        mapOf(
            "verdict_line" to "수영 소집하다 산타까지 불러냄.", "evidence" to cards.toList(),
            "conclusion" to mapOf("title" to "가자왕", "hero_line_id" to 3, "hero_chip_key" to GAJA, "final_line" to "{rank}도 결국 '가자'.", "santa_memo" to "선물 두고 감. 답장은 '가자' 하나면 됨."),
        ),
    )

    private fun quoteReasons(text: String): List<String> =
        TextProblems.of(text, RoastTextKind.VERDICT_LINE, gym, rules).toList().filter { reason -> "인용" in reason }

    private fun finalReasons(text: String): List<String> =
        ConclusionDraft("가자왕", 1, GAJA, text).checks(gym, rules).first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 6, 12, 20, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val PARTNER = "다른사람"
        private const val GIFT = 8120
        private const val REASON = "reason"
        private const val GAJA = "phrase_gaja"
        private const val HEOK = "phrase_heok"
        private const val CUT = "cut"
        private const val SEED = 7
        private const val HEAVY = 5
        private const val SHAPE_SEEDS = 40
        private const val MIN_SHAPES = 3
        private val SPORTS = listOf("수영", "헬스", "등산", "요가", "볼링", "탁구", "당구", "축구", "농구", "배구", "야구", "테니스")
        private const val NORMAL_CONTEXT_LINES_PER_CHIP = 3
        private const val GYM_LINES = 24
        private const val TRIM_LINES = 8
        private const val MINUTES_PER_DAY = 1_440L
    }
}
