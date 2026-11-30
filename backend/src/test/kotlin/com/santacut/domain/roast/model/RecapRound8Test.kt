package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapFacts.thanks
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 9차(작가 프롬프트 13판) 판정관 지적 고침: 틀 끝말 되풀이, 짧은·쉼표 박자 근거, 방 펀치 되풀이, 1:1 대화, 잦음·시간대 근거, 같은 이야기 카드,
 * 대체 문구 말투와 적은 횟수, 저장본·응답 어긋남, 짧은 답 판정, 대표 말 되풀이.
 */
class RecapRound8Test {
    private val rules = TestRoasts.catalog.rules
    private val fallback = TestRoasts.catalog.fallback

    private val sweet = briefOf(
        GIFT, listOf(metric(KIND, 33.0, 99.0), phrase("hwaiting", "화이팅", "18번"), phrase("chukhahae", "축하", "4번")),
        listOf("고마워 자기 진짜 최고야", "오늘 하루도 화이팅이야 점심 꼭 챙겨", "내일 면접 화이팅 할 수 있어", "와 진짜 축하한다 대박"),
        RoastSlots(2, 0, 0), quotes = listOf("화이팅", "축하"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 1,
        times = listOf(NOON, LocalDateTime.of(2026, 3, 7, 2, 30), NOON, NOON),
    )

    private fun lineProblems(brief: RoastBrief, lineId: Int?, chipKey: String, line: String, kind: String = "reason"): List<String> =
        EvidenceDraft(kind, lineId, chipKey, "응원배송상", line).problems(brief, rules)

    @Test
    fun `틀 끝말로 맺은 판정 한 줄은 이 사람 대화의 구체 낱말이 있을 때만 받는다`() {
        val parroted = TextProblems.templateTail("화이팅 남발로 출발, 딸깍.", sweet, rules).toList()
        val concrete = TextProblems.templateTail("면접 응원으로 출발, 딸깍.", sweet, rules).toList()

        assertTrue(parroted.any { reason -> "틀 끝말만" in reason }, parroted.toString())
        assertFalse(concrete.any { reason -> "틀 끝말만" in reason }, concrete.toString())
        assertEquals("면접", sweet.concreteWordIn("면접 응원으로 출발, 딸깍.", rules))
        assertNull(sweet.concreteWordIn("화이팅 남발로 출발, 딸깍.", rules))
    }

    @Test
    fun `마지막 한 줄은 유행어·틀 표지가 없어도 구체 낱말로 찌르면 펀치로 받는다`() {
        val concrete = TextProblems.of("면접 전날 응원 배송 완료.", RoastTextKind.FINAL_LINE, sweet, rules).toList()
        val plain = TextProblems.of("응원을 계속 해 주면 좋겠다.", RoastTextKind.FINAL_LINE, sweet, rules).toList()

        assertFalse(concrete.any { reason -> "밈 펀치가 아니다" in reason }, concrete.toString())
        assertTrue(plain.none { reason -> "밈 펀치가 아니다" in reason }, "12차부터 밈 펀치 벌점은 없고 판정 말로 잰다")
        assertNull(sweet.verdictAnchorIn("응원을 계속 해 주면 좋겠다."))
    }

    @Test
    fun `근거 한 줄은 쉼표로 박자를 잇거나 짧거나 입버릇+외침 꼴이면 떨어진다`() {
        val full = lineProblems(sweet, 2, "phrase_hwaiting", "화이팅 뒤에 점심 꼭 챙기라는 말까지 붙였음. 응원에 식단 관리 옵션 추가됨.")
        val comma = lineProblems(sweet, 2, "phrase_hwaiting", "화이팅을 점심 메뉴랑 같이 챙겨 보냈음, 응원에 식단 관리 옵션 추가됨.")
        val short = lineProblems(sweet, 2, "phrase_hwaiting", "점심까지 챙김. 응원 풀코스임.")
        val lazy = lineProblems(sweet, 2, "phrase_hwaiting", "화이팅을 크게 외침. 하루 응원 충전이 끝까지 가는 중이라 산타도 놀람.")

        assertEquals(emptyList(), full.filter(RoastSeverity::isHard))
        assertTrue(comma.any { reason -> "쉼표로 이었다" in reason }, comma.toString())
        assertTrue(short.any { reason -> "한 줄이 짧다" in reason }, short.toString())
        assertTrue(lazy.any { reason -> "입버릇 +" in reason }, lazy.toString())
        assertNull(rules.lazyBeatEndingIn("새벽에 프레임 고치자고 먼저 외침.", listOf("프레임")))
        assertNull(rules.lazyBeatEndingIn("회식 가자고 외침.", listOf("화이팅")))
        assertEquals("연발함", rules.lazyBeatEndingIn("'고마워' 연발함.", listOf("고마워")))
        assertFalse(lineProblems(sweet, 2, "phrase_hwaiting", "회식 가자고 외침. 화이팅까지 얹어서 메뉴판보다 먼저 도착함.").any { reason -> "입버릇 +" in reason })
    }

    @Test
    fun `고마워 0번 깎인 말 카드는 매번 빼먹는다고 써도 잦음 낱말로 떨어지지 않는다`() {
        val coal = briefOf(COAL, listOf(thanks()), listOf("이건 내가 다 했음"), RoastSlots(0, 1, 0))

        val reasons = EvidenceDraft("cut", null, ThanksFactSpec.KEY, "감사실종상", "매번 고마워를 빼먹음. 받은 쪽만 일 년 내내 서운한 중.").problems(coal, rules)

        assertFalse(reasons.any { reason -> "잦음 낱말" in reason }, reasons.toString())
    }

    @Test
    fun `게으른 첫 박자의 연발·남발은 잦음 낱말로 한 번 더 떨어뜨리지 않는다`() {
        val reasons = lineProblems(sweet, 4, "phrase_chukhahae", "'축하' 남발함. 박수가 말보다 먼저 도착하는 바람에 산타가 놀람.")

        assertTrue(reasons.any { reason -> "입버릇 +" in reason }, reasons.toString())
        assertFalse(reasons.any { reason -> "잦음 낱말" in reason }, reasons.toString())
    }

    @Test
    fun `잦음 낱말 기준은 횟수·N번에 1번·비율 꼴에만 쓰고 한 번에 N개와 다른 단위는 막지 않는다`() {
        val claim = "기쁜 일마다 보냄. 산타가 다 셌음."
        val rejected = { value: String -> TextProblems.frequencyClaims(claim, rules, RoastChip("칩", value)).toList().isNotEmpty() }

        assertTrue(rejected("3번"))
        assertFalse(rejected("0번"))
        assertFalse(rejected("12번"))
        assertFalse(rejected("1,250번"))
        assertFalse(rejected("4번에 1번"))
        assertTrue(rejected("1,250번에 1번"))
        assertTrue(rejected("15%"))
        assertFalse(rejected("21%"))
        assertFalse(rejected("한 번에 0.7개"))
        assertFalse(rejected("6.9자"))
        assertFalse(rejected("3분"))
    }

    @Test
    fun `첫 박자를 할 듯·인 셈 같은 의존 명사로 맺어도 밋밋하다고 보지 않는다`() {
        assertFalse(TextProblems.isFlatEnding("면접 전날마다 화이팅 보낼 듯.", rules, meme = true))
        assertFalse(TextProblems.isFlatEnding("이 정도면 응원 담당인 셈.", rules, meme = true))
        assertTrue(TextProblems.isFlatEnding("점심 응원 폭격.", rules, meme = true))
    }

    @Test
    fun `둘이 나눈 대화에는 단톡·방·다들을 쓰지 않는다`() {
        val group = lineProblems(sweet, 2, "phrase_hwaiting", "화이팅 뒤에 점심 챙기라는 말까지 붙였음. 방 안 메뉴도 응원으로 정해짐.")
        val pair = lineProblems(sweet, 2, "phrase_hwaiting", "화이팅 뒤에 점심 챙기라는 말까지 붙였음. 둘 사이 메뉴도 응원으로 정해짐.")

        assertTrue(sweet.isOneOnOne())
        assertTrue(group.any { reason -> "단톡·방·다들" in reason }, group.toString())
        assertEquals(emptyList(), pair)
        assertEquals("1:1", sweet.input().chatType)
        assertEquals(2, sweet.input().participantCount)
        assertNull(rules.groupWordIn("한 방에 정리했음."))
        assertNotNull(rules.groupWordIn("방에 들어오자마자 말함."))
        val alone = briefOf(GIFT, emptyList(), partners = 0)
        assertNull(alone.input().chatType)
        assertNull(alone.isGroupChat())
        assertFalse(alone.isOneOnOne())
    }

    @Test
    fun `구체 낱말은 대화에 낱말째로 있는 명사꼴이어야 하고 동사꼴·흔한 말은 치지 않는다`() {
        val chat = briefOf(GIFT, emptyList(), listOf("그 사람 언제 볼까", "회비는 내일까지 보내"), transcript = true)

        assertNull(chat.concreteWordIn("볼까 소리에 출발, 딸깍.", rules))
        assertNull(chat.concreteWordIn("사람 챙기다 출발, 딸깍.", rules))
        assertEquals("회비", chat.concreteWordIn("회비까지 챙기고 출발, 딸깍.", rules))
        val pizza = briefOf(GIFT, emptyList(), listOf("오늘 저녁 피자 시킴", "라면은 별로"), transcript = true)
        assertEquals(emptyList(), TextProblems.templateTail("피자 들고 겨우 통과야~", pizza, rules).toList())
        assertEquals("라면", pizza.concreteWordIn("라면 끓이다 출발, 딸깍.", rules))
        assertNull(chat.concreteWordIn("회비왕 등극, 딸깍.", rules))
        val weak = TextProblems.of("사람 챙기다 출발 완료.", RoastTextKind.FINAL_LINE, chat, rules).toList()
        assertTrue(weak.none { reason -> "밈 펀치가 아니다" in reason }, weak.toString())
        assertNull(chat.verdictAnchorIn("사람 챙기다 출발함."))
    }

    @Test
    fun `잦다는 말은 칩 횟수가 받쳐 줄 때만 쓴다`() {
        val thin = lineProblems(sweet, 4, "phrase_chukhahae", "대박 소식 들을 때마다 '축하'부터 꽂았음. 박수가 말보다 먼저 도착함.")
        val thick = lineProblems(sweet, 3, "phrase_hwaiting", "면접 얘기 나올 때마다 화이팅부터 보냈음. 합격 문자보다 응원이 먼저 옴.")

        assertTrue(thin.any { reason -> "잦음 낱말" in reason }, thin.toString())
        assertFalse(thick.any { reason -> "잦음 낱말" in reason }, thick.toString())
    }

    @Test
    fun `시간대 낱말은 고른 말풍선을 보낸 시각이 받쳐 주면 쓸 수 있다`() {
        val dawn = lineProblems(sweet, 2, "phrase_hwaiting", "새벽에도 화이팅 뒤에 점심 챙기라고 붙였음. 응원에 식단 관리 옵션 추가됨.")
        val noon = lineProblems(sweet, 3, "phrase_hwaiting", "새벽에 면접 잘 보라며 화이팅 보냈음. 합격 문자보다 응원이 먼저 옴.")

        assertFalse(dawn.any { reason -> "시간대" in reason }, dawn.toString())
        assertTrue(noon.any { reason -> "시간대" in reason }, noon.toString())
        assertTrue("새벽" in sweet.timeWordsOfLine(2))
    }

    @Test
    fun `어색한 말 짝은 바른 꼴과 함께 떨어진다`() {
        assertEquals("보초 들 → 보초 서", rules.badCollocationIn("밤새 보초 들고 대기함."))
        assertNull(rules.badCollocationIn("분위기 덥혀짐."))
        assertNull(rules.badCollocationIn("보초 서고 대기함."))
        assertNull(rules.badCollocationIn("'보초 들' 소리만 남김."))
    }

    @Test
    fun `한 덱에서 같은 이야기 카드와 방 낱말로 연 둘째 박자 되풀이는 뒤 카드가 떨어진다`() {
        val group = briefOf(
            GIFT, listOf(metric(KIND, 16.0, 99.0), phrase("hwakin", "확인", "22번"), metric(QUESTION, 0.34, 97.0)),
            listOf("입금 확인했어 고마워", "확인 고마워 다들", "토요일 다들 가능?"), RoastSlots(3, 0, 0), kinds = TestRoasts.dossier.kinds,
            transcript = true, partners = 4,
        )
        val drafts = EvidenceDrafts(
            listOf(
                EvidenceDraft("reason", 1, KIND, "입금감사상", "입금 확인하자마자 고마워까지 붙였음. 방 공기가 단번에 말랑해짐."),
                EvidenceDraft("reason", 2, "phrase_hwakin", "확인도장상", "회비 들어올 때 '확인'부터 도장 찍었음. 장부 정리가 실시간 중계됨."),
                EvidenceDraft("reason", 3, QUESTION, "날짜투표상", "토요일 되는지 물음표 달아 돌렸음. 방 분위기가 바로 정리되는 중."),
            ),
        )
        val checks = drafts.checks(group, rules)

        assertTrue(checks[1].reasons.any { reason -> "같은 이야기" in reason }, checks[1].reasons.toString())
        assertTrue(checks[2].reasons.any { reason -> "방·단톡·분위기·공기로 열었다" in reason }, checks[2].reasons.toString())
    }

    @Test
    fun `대표 말이 근거 카드 말풍선과 같으면 같은 칩의 남은 줄로 바꿔 띄운다`() {
        val deck = briefOf(
            GIFT, listOf(phrase("hwaiting", "화이팅", "18번"), metric(KIND, 33.0, 99.0)),
            listOf("오늘 하루도 화이팅이야 점심 꼭 챙겨", "고마워 자기 진짜 최고야", "내일 면접 화이팅 할 수 있어"), RoastSlots(3, 1, 0), kinds = TestRoasts.dossier.kinds,
        )
        val evidence = EvidenceDrafts(listOf(EvidenceDraft("reason", 1, "phrase_hwaiting", "점심응원상", "점심 챙기라며 화이팅 붙였음. 응원에 식단까지 들어감.")))

        val resolved = ConclusionDraft("응원 배송러", 1, "phrase_hwaiting", "면접 전날 응원 배송 완료.").resolved(deck, evidence)

        assertEquals(3, resolved.heroLineId)
    }

    @Test
    fun `대체 문구는 보고서 말투 대신 음슴체로 맺는다`() {
        val report = Regex("(?:었|았|였|했|졌|렸|웠)다\\.")
        val texts = fallback.allTexts()

        assertTrue(texts.none(report::containsMatchIn), texts.filter(report::containsMatchIn).toString())
    }

    @Test
    fun `횟수가 적은 입버릇 칩의 대체 이유 카드는 방을 움직였다고 말하지 않는다`() {
        val low = RoastChipFact("phrase_heol", RoastChip("'헐'", "3번"), ChipDirection.GOOD)
        val many = RoastChipFact("phrase_heol", RoastChip("'헐'", "30번"), ChipDirection.GOOD)

        val lowLines = (0 until SEEDS).map { seed -> fallback.evidenceOf(EvidenceKind.REASON, 0, low, seed = seed).line }
        val manyLines = (0 until SEEDS).map { seed -> fallback.evidenceOf(EvidenceKind.REASON, 0, many, seed = seed).line }

        assertTrue(low.chip.isLowCount())
        assertFalse(many.chip.isLowCount())
        assertTrue(lowLines.none { line -> "굴러감" in line || "판 깔고" in line || "데움" in line }, lowLines.toString())
        assertNotEquals(lowLines.toSet(), manyLines.toSet())
    }

    @Test
    fun `둘이 나눈 대화나 말수 적은 사람의 대체 한 줄은 방 효과 문구를 빼고 고른다`() {
        val fact = RoastChipFact("laugh_density", RoastChip("ㅋ 밀도", "33%"), ChipDirection.EITHER)
        val room = Regex("단톡|다들|분위기|공기|(?<![가-힣])방")

        val lines = (0 until SEEDS).map { seed -> fallback.evidenceOf(EvidenceKind.REASON, 0, fact, seed = seed, avoidRoom = true).line }

        assertTrue(lines.none(room::containsMatchIn), lines.toString())
    }

    @Test
    fun `항목 점수를 알면 저장할 근거 카드를 덱에 실을 꼴로 미리 채워 저장본과 응답이 같다`() {
        val brief = RoastBrief(
            GiftVerdict(GIFT), RoastFacts(listOf(metric(KIND, 33.0, 99.0))), RoastQuotes.EMPTY, RoastTopics.EMPTY, RoastLines.EMPTY, BlockedWords.EMPTY,
            slots = RoastSlots(1, 0, 0), dimensions = STRONG,
        )

        val stored = RoastSheet.EMPTY.toContent(brief, fallback, rules)
        val served = stored.forDeck(GiftVerdict(GIFT), STRONG, fallback)

        assertTrue(stored.evidence.countOf(EvidenceKind.CUT) >= 1)
        assertEquals(stored.evidence.toList(), served.evidence.toList())
    }

    @Test
    fun `근거 카드 수는 말수 적은 사람이면 세 장까지로 줄인다`() {
        assertEquals(RoastSlots(1, 2, 0), RoastSlots(3, 2, 0).cappedAt(3))
        assertEquals(RoastSlots(1, 1, 0), RoastSlots(3, 1, 0).cappedAt(2))
        assertEquals(RoastSlots(0, 2, 1), RoastSlots(0, 3, 1).cappedAt(3))
        assertEquals(RoastSlots(2, 1, 0), RoastSlots(2, 1, 0).cappedAt(5))
        assertEquals(RoastSlots(0, 1, 0), RoastSlots(0, 1, 1).cappedAt(1))
    }

    @Test
    fun `깎인 말 칩도 같은 버릇 묶음이면 깎인 말 자리 수로 한 번만 센다`() {
        val night = RoastFact("night_ratio", "새벽 비율", "높음", "time", RoastChip("새벽 출몰률", "41%"), direction = ChipDirection.BAD)
        val morning = RoastFact("morning_ratio", "아침 비율", "높음", "time", RoastChip("아침 출몰률", "30%"), direction = ChipDirection.BAD)
        val coal = briefOf(COAL, listOf(night, morning), listOf("오늘도 새벽까지 깨어 있음"), RoastSlots(0, 3, 1))

        assertEquals(1, coal.placeableSupply().bad)
    }

    @Test
    fun `깎인 말 칩이 없는 말수 적은 선물 사용자도 저장한 근거 카드가 세 장을 넘지 않는다`() {
        val quiet = TestRoasts.brief(TestDossiers.selves(List(QUIET_MESSAGES) { "고마워 오늘도 화이팅 진짜 최고야" }))

        val stored = RoastSheet.EMPTY.toContent(quiet, fallback, rules)
        val served = stored.forDeck(quiet.verdict, TestRoasts.MIXED, fallback)

        assertTrue(quiet.slots.total() <= QUIET_CARDS, quiet.slots.toString())
        assertTrue(stored.evidence.size() <= QUIET_CARDS, stored.evidence.toList().toString())
        assertEquals(stored.evidence.toList(), served.evidence.toList())
    }

    @Test
    fun `말풍선을 붙일 수 없는 좋은 칩과 같은 버릇 칩은 이유 자리 수로 세지 않는다`() {
        val supply = briefOf(
            GIFT, listOf(metric(KIND, 33.0, 99.0), phrase("hwaiting", "화이팅", "18번"), phrase("heol", "헐", "3번")),
            listOf("고마워 자기 진짜 최고야", "헐 그렇네"), RoastSlots(3, 0, 0), kinds = TestRoasts.dossier.kinds,
        ).placeableSupply()

        assertTrue(supply.good + supply.either <= 2, supply.toString())
    }

    companion object {
        private const val GIFT = 8500
        private const val COAL = 4000
        private const val QUIET_MESSAGES = 30
        private const val QUIET_CARDS = 3
        private const val KIND = "kind_words_density"
        private const val QUESTION = "question_ratio"
        private const val SEEDS = 12
        private val NOON: LocalDateTime = LocalDateTime.of(2026, 3, 4, 12, 0)
        private val STRONG = ScoreComponents(listOf(BigDecimal(90), BigDecimal(85), BigDecimal(80), BigDecimal(70)))
    }
}
