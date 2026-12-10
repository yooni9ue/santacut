package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 12차(작가 프롬프트 16판): 말풍선 앞뒤 창, 지어낸 낱말, 판정 말 마지막 한 줄과 닳은 판결 끝말, 근거 카드 둘째 박자, 숫자·시간·화살표·베낌 규칙 완화와 조임,
 * 판정 한 줄 닳은 밈, 횟수 적은 칩 대표·칭호, 기능어 칩, 고쳐 쓰기 로그, 근거 카드 최소 수, 말풍선 없는 항목 점수 깎인 말.
 * 예문은 10차 실측 덱(합성 대화 nightowl·organizer·pusher·quietish·roaster·sweet)의 문장과 본인 말을 옮긴 것이다.
 */
class RecapRound11Test {
    private val rules = TestRoasts.catalog.rules
    private val fallback = TestRoasts.catalog.fallback

    private val nightowl = briefOf(
        GIFT, listOf(phrase("michyeotda", "미쳤", "32번"), phrase("rejeondeu", "레전드", "34번")),
        listOf("근데 크래미 샐러드는 미쳤다 마요네즈 개많이 넣음", "와 프레임 144 고정 레전드다 ㅋㅋ", "불닭 리조또는 실패 너무 짰음 ㅋㅋㅋ"),
        RoastSlots(1, 1, 0), quotes = listOf("레전드", "미쳤"), transcript = true, times = listOf(NIGHT, NIGHT, NIGHT),
    )

    @Test
    fun `대화에 없는 명사는 관찰 문장이면 떨어지고 펀치면 무거운 벌점이며 말풍선과 칩과 덱 공용 낱말은 받는다`() {
        val invented = EvidenceDraft(CUT, 1, MICHYEOTDA, "새벽감탄상", "불닭 리조또 짜다면서 크래미엔 미쳤다 붙임. 새벽 자취 요리에 과한 평가 남발함.").problems(nightowl, rules)

        assertTrue(invented.any { reason -> "지어낸 장면 낱말(요리" in reason && !RoastSeverity.isHard(reason) }, invented.toString())
        assertTrue(invented.none { reason -> "(자취" in reason }, "13차: 관찰이 깨끗하면 펀치의 비유 낱말 하나는 받는다")
        val observed = EvidenceDraft(REASON, 2, REJEONDEU, "프레임자랑상", "고생했다고 자물쇠 멘트 날리고 레전드 붙임. 감격한 건 아님.").problems(nightowl, rules)
        assertTrue(observed.any { reason -> "대화에 없는 낱말(자물쇠" in reason && RoastSeverity.isHard(reason) }, observed.toString())
        assertEquals("장부", nightowl.inventedNounIn("크래미 장부째로 선물 자루행.", rules))
        assertEquals("자물쇠", nightowl.inventedNounIn("고생했다고 자물쇠 멘트 날림. 감격한 건 아님.", rules))
        assertNull(nightowl.inventedNounIn("크래미 샐러드 들고 썰매 탑승 완료.", rules))
        assertNull(nightowl.inventedNounIn("프레임 자랑하다 굴뚝에 걸쳐 통과.", rules))
        assertNull(nightowl.inventedNounIn("레전드왕", rules), "사람을 부르는 꼬리를 떼고 본다")
        assertNull(briefOf(GIFT, emptyList()).inventedNounIn("장부째로 선물 자루행.", rules), "대화가 없는 입력은 보지 않는다")
    }

    @Test
    fun `앞뒤 창은 본인과 상대 메시지를 가려 싣고 작가 입력과 검증이 같은 앞 두 개와 뒤 네 개를 본다`() {
        val messages = listOf(
            message(0, "토요일 다들 참가함?", PARTNER), message(1, "저도요", PARTNER), message(2, "2분 만에 답 안하는거 보니 또 잠"),
            message(28, "안 잠 화장실", PARTNER), message(29, "빨리 와 몸풀어야 됨"), message(30, "사진"), message(31, "ㅇㅋ 간다", PARTNER),
        )
        val learned = mutableListOf<String>()
        val contexts = LineContexts.of(messages, setOf(1), rules, rules.namePattern(listOf("도윤")), "", mutableListOf(), learned)
        val window = contexts.textsOf(1)

        assertTrue("안 잠 화장실" in window, window.toString())
        assertTrue(window.none { text -> "사진" == text })
        assertEquals(
            listOf("앞2 [다른 사람] 05-09 10:00 -2분|토요일 다들 참가함?", "앞1 [다른 사람] 05-09 10:01 -1분|저도요", "뒤1 [다른 사람] 05-09 10:28 +26분|안 잠 화장실", "뒤2 [본인] 05-09 10:29 +27분|빨리 와 몸풀어야 됨", "뒤3 [다른 사람] 05-09 10:31 +29분|ㅇㅋ 간다"),
            contexts.toInput(listOf(1)).getValue("1"),
        )
        assertEquals(listOf("빨리 와 몸풀어야 됨"), contexts.textsOf(1, selfOnly = true))
        assertTrue(learned.isEmpty())
    }

    @Test
    fun `상대 메시지에서 배운 이름은 창과 본인 줄에서 모두 가리고 호칭 없는 성명도 가린다`() {
        val messages = listOf(
            message(0, "승우형 곧 온대", PARTNER), message(1, "빨리 와 몸풀어야 됨"), message(2, "박승우 경기 곧 시작", PARTNER),
        )
        val masked = mutableListOf<String>()
        val learned = mutableListOf<String>()
        val window = LineContexts.of(messages, setOf(1), rules, null, "빨리 와 몸풀어야 됨", masked, learned).textsOf(1)

        assertTrue(window.none { text -> "승우" in text }, window.toString())
        assertTrue("승우" in learned && "박승우" !in learned && "박승우" !in masked, "어림 성명은 창 안에서만 가린다: $learned / $masked")
        val common = LineContexts.of(
            listOf(message(0, "오늘은 어차피 선물을 석탄은 고마워 이번주 진짜로 제대로", PARTNER), message(1, "빨리 와 몸풀어야 됨")), setOf(1), rules, null, "", masked, learned,
        ).textsOf(1)
        assertEquals(listOf("오늘은 어차피 선물을 석탄은 고마워 이번주 진짜로 제대로"), common, "흔한 말은 이름으로 가리지 않는다")
        val many = (0 until PPALRI_LINES).flatMap { day ->
            listOf(
                ScoringMessage(LocalDateTime.of(2026, 4, 1 + day, 20, 0), "승우형 곧 온대", PARTNER),
                ScoringMessage(LocalDateTime.of(2026, 4, 1 + day, 20, 1), "빨리 와 몸풀어야 됨 $day 진짜 빨리"),
                ScoringMessage(LocalDateTime.of(2026, 4, 1 + day, 20, 2), "승우 늦는대", PARTNER),
            )
        } + ScoringMessage(LocalDateTime.of(2026, 5, 1, 21, 0), "승우 오면 바로 시작함")
        val brief = TestRoasts.brief(many)
        val input = brief.inputText(TestRoasts.mapper)

        assertFalse("승우" in input, "작가 입력 어디에도 배운 이름이 남지 않는다")
        assertNotNull(brief.blockedIn("승우 늦음"))
    }

    @Test
    fun `아·라·니로 끝나는 성명과 조사 붙은 두 글자 이름은 창에서 가리고 작가 문장에 쓰면 이름 의심으로 떨어진다`() {
        val masked = mutableListOf<String>()
        val learned = mutableListOf<String>()
        val windows = LineContexts.of(
            listOf(message(0, "박보라 못 온대", PARTNER), message(1, "2분 만에 답 안하는거 보니 또 잠"), message(2, "승우가 늦는대", PARTNER)),
            setOf(1), rules, null, "2분 만에 답 안하는거 보니 또 잠", masked, learned,
        )
        val window = windows.textsOf(1)

        assertTrue(window.none { text -> "박보라" in text || "승우" in text }, window.toString())
        assertTrue(windows.hidesName("박보라") && "박보라" !in masked && "승우" !in masked, "어림 이름은 차단 목록에 넣지 않는다: $masked")
        val vocative = LineContexts.of(listOf(message(0, "김윤아 못 온대", PARTNER), message(1, "빨리 와")), setOf(1), rules, null, "", mutableListOf(), mutableListOf())
        assertTrue(vocative.textsOf(1).none { text -> "김윤" in text }, "부르는 말 꼴 성명은 원래 가리기가 잡는다")
        listOf("김윤아", "이지아", "박수아", "정유라", "박보라", "최하니", "김동해").forEach { name ->
            assertEquals(listOf(name), rules.bareFullNamesIn("$name 못 온대") { false }, name)
        }
        val brief = RoastBrief(
            GiftVerdict(GIFT), RoastFacts(emptyList()), RoastQuotes(emptyList()), RoastTopics.EMPTY,
            RoastLines(listOf(RoastLine(1, NIGHT, "2분 만에 답 안하는거 보니 또 잠", emptyList()))), BlockedWords.EMPTY, contexts = windows,
        )
        val reasons = TextProblems.of("박보라 안 온다는 말에 또 잠 타령함. 출석부는 산타가 씀.", RoastTextKind.EVIDENCE_LINE, brief, rules).toList()
        assertTrue(reasons.any { reason -> reason == "이름 의심(박보라)" && RoastSeverity.isHard(reason) }, reasons.toString())
    }

    @Test
    fun `앞뒤 창의 말은 로그 사유에서 가리고 카드 문장에 그대로 옮기면 말풍선 베낌이다`() {
        val windows = LineContexts.of(
            listOf(message(0, "토요일 다들 참가함?", PARTNER), message(1, "2분 만에 답 안하는거 보니 또 잠"), message(28, "안 잠 화장실", PARTNER)),
            setOf(1), rules, null, "", mutableListOf(), mutableListOf(),
        )
        val brief = RoastBrief(
            GiftVerdict(GIFT), RoastFacts(emptyList()), RoastQuotes(emptyList()), RoastTopics.EMPTY,
            RoastLines(listOf(RoastLine(1, NIGHT, "2분 만에 답 안하는거 보니 또 잠", emptyList()))), BlockedWords.EMPTY, contexts = windows,
        )
        val checks = RoastChecks(listOf(RoastCheck("evidence[0]", listOf("line: 앞 카드와 같은 낱말(화장실)", "숫자 표현(세 번)", "line: 글자 수 57자(12~50자)"))))

        val logged = checks.loggedReasons(brief, null, rules)
        assertTrue(logged.none { reason -> "화장실" in reason }, logged.toString())
        assertTrue(logged.any { reason -> "(12~50자)" in reason }, "숫자·단위 값은 남긴다: $logged")
        assertTrue(RoastChecks(listOf(RoastCheck("evidence[0]", listOf("line: 앞 카드와 같은 낱말(화장실)")))).loggedReasons(brief).none { reason -> "화장실" in reason })
        assertNotNull(brief.copiedIn("토요일 다들 참가함? 하고 단톡 깨움."))
        val nested = RoastChecks(listOf(RoastCheck("evidence[0]", listOf("line: 말풍선 베낌((숫자)분 만에 답 안)", "line: 앞 카드와 같은 낱말((이름)한테)"))))
        assertEquals(listOf("evidence[0] line: 말풍선 베낌(○○)", "evidence[0] line: 앞 카드와 같은 낱말(○○)"), nested.loggedReasons(brief, null, rules))
        assertNull(brief.inventedNounIn("또 잠이라고 놀림. 화장실 간 거였음.", rules, 1), "고른 말풍선 창의 상대 반응 낱말은 근거다")
        assertEquals("화장실", brief.inventedNounIn("또 잠이라고 놀림. 화장실 간 거였음.", rules))
    }

    @Test
    fun `앞뒤 창에 나온 낱말은 한 장면으로 엮어도 되고 창 밖 낱말은 그대로 엮은 것이다`() {
        val quote = "2분 만에 답 안하는거 보니 또 잠"

        assertNull(nightowl.joinedFactsIn("크래미 보고 리조또 얘기함.", rules, "근데 크래미 샐러드는 미쳤다", listOf("불닭 리조또는 실패")))
        assertNotNull(nightowl.joinedFactsIn("크래미 보고 리조또 얘기함.", rules, "근데 크래미 샐러드는 미쳤다"))
        assertNull(nightowl.joinedFactsIn("답 보고 잠 얘기함.", rules, quote, listOf("안 잠 화장실")))
    }

    @Test
    fun `마지막 한 줄은 순위 자리가 없으면 떨어지고 자루행으로 끝나면 무거운 벌점이며 밈 펀치가 아니라는 벌점은 없다`() {
        val worn = finalReasons("크래미 사진 들고 {rank} 자루행.")
        val anchored = finalReasons("크래미 사진 들고 {rank} 찍음.")
        val unranked = finalReasons("크래미 사진 들고 선물 배송 출발.")

        assertTrue(worn.any { reason -> "닳은 판결 끝말" in reason }, worn.toString())
        assertTrue(unranked.any { reason -> "순위 자리가 빠졌다" in reason && RoastSeverity.isHard(reason) }, "18판: 순위 자리는 꼭 쓴다 $unranked")
        assertTrue(RoastSeverity.penaltyOf(worn) > RoastSeverity.penaltyOf(anchored) + 3, "$worn / $anchored")
        assertTrue((worn + anchored).none { reason -> "밈 펀치가 아니다" in reason || "판정과 묶지 않은" in reason })
    }

    @Test
    fun `사유 카드 둘째 박자가 칭찬이면 크게 감점하고 부인 꼬리표는 감점하지 않으며 깎인 말 칭찬은 떨어진다`() {
        val praise = EvidenceDraft(REASON, 2, REJEONDEU, "프레임자랑상", "프레임 고정되자마자 레전드 붙여서 보냄. 따뜻함 폭발함.").problems(nightowl, rules)
        val twist = EvidenceDraft(REASON, 2, REJEONDEU, "프레임자랑상", "프레임 고정되자마자 레전드 붙여서 보냄. 감격한 건 아님.").problems(nightowl, rules)
        val cut = EvidenceDraft(CUT, 1, MICHYEOTDA, "샐러드감탄상", "크래미 샐러드에 마요네즈 붓고 미쳤다 함. 모두의 템포를 끌어올림.").problems(nightowl, rules)

        assertTrue(RoastSeverity.penaltyOf(praise) >= RoastSeverity.penaltyOf(twist) + 5, "$praise / $twist")
        assertTrue(cut.any { reason -> "깎인 말 둘째 박자가 칭찬이다" in reason && RoastSeverity.isHard(reason) }, cut.toString())
    }

    @Test
    fun `말풍선과 칩 값에 있는 수와 넷째는 숫자로 떨어지지 않고 지어낸 수와 은퇴한 54000은 떨어진다`() {
        val quoted = EvidenceDraft(REASON, 2, REJEONDEU, "프레임자랑상", "프레임 144 찍히자 레전드부터 박음. 그래픽 카드가 먼저 운 각.").problems(nightowl, rules)
        val invented = EvidenceDraft(REASON, 2, REJEONDEU, "프레임자랑상", "프레임 세 번 찍히자 레전드부터 박음. 그래픽 카드가 먼저 운 각.").problems(nightowl, rules)

        assertFalse(quoted.any { reason -> "숫자 표현" in reason }, quoted.toString())
        assertTrue(invented.any { reason -> "숫자 표현" in reason }, invented.toString())
        assertNull(rules.numberIn("넷째 줄에서 또 레전드."))
        assertNotNull(rules.numberIn("오늘 밤 레전드 54000개 보낼 거야."), "19판: 54000 틀은 은퇴해 숫자 허용 말에서 뺐다")
        assertNotNull(rules.numberIn("오늘 밤 레전드 500개 보낼 거야."))
        assertNotNull(rules.numberIn("레전드 5번 외침.", sources = listOf("53번")), "숫자는 통째로 같아야 받쳐 준다")
        assertNull(rules.numberIn("레전드 53번 외침.", sources = listOf("53번")))
    }

    @Test
    fun `화살표는 따옴표 인용 바로 뒤에만 쓰고 따옴표 안 짧은 조각은 말풍선 베낌으로 세지 않는다`() {
        val arrow = { text: String -> TextProblems.of(text, RoastTextKind.EVIDENCE_LINE, nightowl, rules).toList() }

        assertFalse(arrow("프레임 고정에 붙인 '레전드' ← 이 부분 진짜 감동.").any { reason -> "화살표" in reason })
        assertTrue(arrow("프레임 고정에 붙인 '← 이 부분' 레전드 감동.").any { reason -> "화살표" in reason }, "여는 따옴표 바로 뒤 화살표는 받지 않는다")
        assertTrue(arrow("프레임 고정에 레전드 남김. ← 이 부분 진짜 감동.").any { reason -> "화살표" in reason })
        assertNull(nightowl.copiedIn("샐러드에 '미쳤다' 붙인 거 감동."))
        assertNotNull(nightowl.copiedIn("크래미 샐러드는 미쳤다 마요네즈 넣음."))
    }

    @Test
    fun `말풍선 카드의 시간대 말은 보낸 시간대로 재고 시간대 잦음은 그 시간대 칩이 받쳐야 한다`() {
        val sweet = briefOf(
            GIFT, listOf(phrase("hwaiting", "화이팅", "18번")), listOf("오늘 하루도 화이팅이야 점심 꼭 챙겨"), RoastSlots(1, 0, 0),
            quotes = listOf("화이팅"), transcript = true, times = listOf(LocalDateTime.of(2026, 3, 4, 8, 5)),
        )
        val timed = EvidenceDraft(REASON, 1, "phrase_hwaiting", "응원릴레이상", "아침 여덟 시마다 화이팅 외침. 출근길 에너지 전파해 버림.").problems(sweet, rules)
        val night = EvidenceDraft(REASON, 1, "phrase_hwaiting", "응원릴레이상", "새벽에 화이팅 보내고 점심 챙기라 함. 잔소리 배달 완료.").problems(sweet, rules)

        assertTrue(timed.any { reason -> "시간대 잦음" in reason && RoastSeverity.isHard(reason) }, timed.toString())
        assertTrue(night.any { reason -> "칩이 말하지 않는 시간대(새벽)" in reason }, night.toString())
        assertTrue(TextProblems.frequencyClaims("택시마다 화이팅 외침. 기사님도 응원받음.", rules, RoastChip("'화이팅'", "18번")).toList().isEmpty())
        val peak = TextProblems.frequencyClaims("밤 아홉 시마다 화이팅. 알림이 먼저 출근함.", rules, RoastChip("평균 답장", "3시간"), timeSources = listOf("평균 답장", "3시간"))
        assertTrue(peak.toList().any { reason -> "시간대 잦음" in reason }, "3시간은 시각이 아니다")
        listOf("한밤마다 화이팅 보냄. 산타도 깸.", "매일밤마다 화이팅 보냄. 산타도 깸.").forEach { text ->
            assertTrue(TextProblems.frequencyClaims(text, rules, RoastChip("'화이팅'", "18번")).toList().any { reason -> "시간대 잦음" in reason }, text)
        }
    }

    @Test
    fun `판정 한 줄의 닳은 밈은 떨어진다`() {
        listOf("티~원, 레전드 싣고 출발함.", "레전드 타령으로 썰매 탑승, 딸깍 끝.", "레전드 들고 굴뚝 통과야~", "레전드냐고? 아뇨아뇨아뇨.").forEach { verdict ->
            assertTrue(RoastChecks.verdictProblemsOf(verdict, nightowl, rules).any { reason -> "닳은 밈" in reason && RoastSeverity.isHard(reason) }, verdict)
        }
    }

    @Test
    fun `횟수 적은 칩은 대표와 칭호에 쓰지 않고 짧은 답이 잦은 사람은 짧은 말풍선 칩을 대표로 본다`() {
        val quietish = briefOf(GIFT, listOf(phrase("chukhahae", "축하", "4번"), metric("short_ratio", 0.51, 90.0)), listOf("헐 축하해 진짜로", "거의 다 옴"), RoastSlots(1, 1, 0),
            transcript = true)
        val hero = ConclusionDraft("축하 릴레이 왕", 1, "phrase_chukhahae", "축하 인사 들고 썰매 탑승 완료.").checks(quietish, rules)

        assertTrue(hero.first { check -> check.field == ConclusionDraft.HERO_FIELD }.reasons.any { reason -> "횟수 적은 칩" in reason })
        assertTrue(hero.first { check -> check.field == ConclusionDraft.TITLE_FIELD }.reasons.any { reason -> "횟수 적은 칩 낱말(축하)" in reason })
        assertTrue(quietish.heroKey() != "phrase_chukhahae")
        assertTrue(rules.isHabitStopword("또") && rules.isHabitStopword("좀") && !rules.isHabitStopword("빨리"))
    }

    @Test
    fun `마지막 한 줄과 산타의 한마디는 받아 둔 판정 한 줄을 그대로 옮기면 떨어진다`() {
        val kept = "레전드 값으로 컷 위로 넉넉."
        val context = ConclusionContext(keptVerdict = kept)
        val draft = ConclusionDraft("레전드 사냥꾼", 2, REJEONDEU, kept, kept)

        assertTrue(draft.checks(nightowl, rules, context).first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons.any { reason -> "똑같은 문장" in reason })
        assertTrue(draft.memoCheck(nightowl, rules, context).reasons.any { reason -> "똑같은 문장" in reason })
    }

    @Test
    fun `고쳐 쓰기 로그는 맡긴 필드 안에서 떨어진 필드만 센다`() {
        val checks = RoastChecks(listOf(RoastCheck("verdict_line", listOf("글자 수 0자(6~24자)")), RoastCheck("evidence[0]", listOf("숫자 표현(세 번)"))))

        assertEquals(listOf("evidence[0]"), checks.failedFieldsIn(listOf(EvidenceDrafts.FIELD)))
        assertEquals(listOf("verdict_line", "evidence[0]"), checks.failedFieldsIn(null))
        val deck = RoastChecks(listOf(RoastCheck(RoastChecks.DECK_FIELD, listOf("유행어는 덱 전체에 3개까지(4개)")), RoastCheck(RoastChecks.JSON_FIELD, listOf("JSON으로 읽을 수 없다"))))
        assertEquals(listOf(RoastChecks.DECK_FIELD, RoastChecks.JSON_FIELD), deck.failedFieldsIn(listOf(EvidenceDrafts.FIELD)))
        assertFalse(RoastChip("평균 길이", "3분").isFewTimes(), "횟수 적은 칩은 '번'으로 센 칩만이다")
    }

    @Test
    fun `근거 카드가 셋보다 적으면 주 카드를 늘려 셋으로 맞춘다`() {
        assertEquals(RoastSlots(2, 1, 0), RoastSlots(1, 1, 0).raisedTo(3))
        assertEquals(RoastSlots(0, 2, 1), RoastSlots(0, 1, 1).raisedTo(3))
        assertEquals(RoastSlots(3, 2, 0), RoastSlots(3, 2, 0).raisedTo(3))
    }

    @Test
    fun `선물 덱의 말풍선 없는 항목 점수 깎인 말은 버릇 칩 깎인 말로 바꾸거나 빼고 조회 때 다시 넣지 않는다`() {
        val reasons = RoastEvidences(
            listOf(
                RoastEvidence(EvidenceKind.REASON, 2, REJEONDEU, null, "와 프레임 144 고정 레전드다 ㅋㅋ", "프레임자랑상", "프레임 고정에 레전드. 그래픽 카드가 먼저 운 각.", RoastSource.AI),
                RoastEvidence(EvidenceKind.REASON, 3, "phrase_x", null, "불닭 리조또는 실패 너무 짰음 ㅋㅋㅋ", "리조또실패상", "리조또 망한 사진 보냄. 요리사는 아닌 걸로.", RoastSource.AI),
            ),
        )
        val dimension = RoastEvidence(EvidenceKind.CUT, null, "dimension_respectful_communication", null, null, "존중조연상", "존중 점수가 꼴찌 줄에 섰음.", RoastSource.FALLBACK)
        val noCut = briefOf(GIFT, listOf(phrase("rejeondeu", "레전드", "34번")), listOf("근데 크래미", "와 프레임 144 고정 레전드다 ㅋㅋ", "불닭 리조또"), RoastSlots(2, 1, 0), transcript = true)
        val deck = noCut.finishedDeck(RoastEvidences(reasons.toList() + dimension), fallback)

        assertTrue(deck.toList().none { card -> card.chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) && card.quote == null }, deck.toList().toString())
        val content = RoastContent(
            "gift", RoastText("레전드 싣고 출발.", RoastSource.AI), deck, fallback.conclusionOf(GiftVerdict(GIFT).grade(), null, "레전드 값으로 컷 위로 넉넉."), cutDropped = true,
        )
        assertEquals(deck.size(), content.forDeck(GiftVerdict(GIFT), TestRoasts.MIXED, fallback).evidence.size())
    }

    private fun finalReasons(text: String): List<String> =
        ConclusionDraft("레전드 사냥꾼", 2, REJEONDEU, text).checks(nightowl, rules).first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 5, 9, 10, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val GIFT = 7600
        private const val REASON = "reason"
        private const val CUT = "cut"
        private const val MICHYEOTDA = "phrase_michyeotda"
        private const val REJEONDEU = "phrase_rejeondeu"
        private const val PARTNER = "상대"
        private val NIGHT: LocalDateTime = LocalDateTime.of(2026, 3, 4, 2, 30)
        private const val PPALRI_LINES = 20
    }
}
