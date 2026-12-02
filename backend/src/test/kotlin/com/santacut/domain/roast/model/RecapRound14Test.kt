package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapStats
import com.santacut.TestRoastAnswers.chipWordOf
import com.santacut.TestRoastAnswers.habitMessages
import com.santacut.TestRoastAnswers.heroOf
import com.santacut.TestRoastAnswers.review
import com.santacut.TestRoastAnswers.validJson
import com.santacut.TestRoasts
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.RoomStats
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 2판 S4(작가 프롬프트 19판, 편집 3판): 벌주는 말과 은퇴한 밈 틀, 기록 카드 숫자 되풀이, 캐릭터 한 줄, 기록 카드 입력과 말풍선 카드 최소 수.
 * 예문은 이 테스트를 위해 새로 지은 합성 문장이다(합성 대화와 골드 덱 문장을 옮기지 않는다).
 */
class RecapRound14Test {
    private val catalog = TestRoasts.catalog
    private val rules = catalog.rules

    /** 합성 '운동 모임' 덱의 숫자·기록 카드: 말풍선 525개, '가자' 27번, 밤 11시. */
    private val statCards = StatCardHints(
        listOf(
            StatCardHint("NUMBERS", "message_count", "525개", null, "최장 4일 연속 단톡 출근", setOf("message_count", "longest_streak_days")),
            StatCardHint("HABIT", "phrase_gaja", "'가자' 27번", "남들의 2.9배"),
            StatCardHint("TIME", "peak_hour", "밤 11시", null, "새벽 비율 41%"),
        ),
    )
    private val lines = listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 그냥 가자", "다들 헬스 가자 오늘은 하체", "27번 버스 타고 감 헉")
    private val gym = briefOf(
        GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "12번")), lines, RoastSlots(2, 1, 0),
        quotes = listOf("가자", "헉"), transcript = true, statCards = statCards,
    )
    private val gymWithoutStats = briefOf(
        GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "12번")), lines, RoastSlots(2, 1, 0), quotes = listOf("가자", "헉"), transcript = true,
    )

    @Test
    fun `벌주는 말은 작가 문장에서 떨어지고 따옴표로 든 본인 말은 보지 않는다`() {
        listOf("굳이 깎자면 수영 공지가 걸림. 산타도 트집 잡느라 바쁨.", "수영 공지는 성실함. 그래도 올해는 석탄 쪽임.", "헬스 하체 공지 올림. 결국 탈락 각임.").forEach { text ->
            val reasons = TextProblems.of(text, RoastTextKind.EVIDENCE_LINE, gym, rules).toList()
            assertTrue(reasons.any { reason -> "벌주는 말" in reason && RoastSeverity.isHard(reason) }, "$text $reasons")
        }
        assertNull(rules.punitiveIn("'깎아' 소리만 남기고 퇴장함."), "따옴표로 든 본인 말은 보지 않는다")
        val said = briefOf(GIFT, listOf(phrase("gaja", "가자", "27번")), listOf("오디션 또 탈락 ㅋㅋ 그래도 가자"), RoastSlots(1, 0, 0), quotes = listOf("가자"), transcript = true)
        val card = EvidenceDraft(REASON, 1, GAJA, "오디션가자상", "오디션 소식을 올림. 탈락 소식에도 수영은 가자고 함.").problems(said, rules)
        assertTrue(card.none { reason -> "벌주는 말" in reason }, "근거 카드가 고른 장면에 있는 말을 짚는 것은 받는다 $card")
        val bare = TextProblems.of("오디션 소식을 올림. 탈락 소식에도 수영은 가자고 함.", RoastTextKind.EVIDENCE_LINE, said, rules).toList()
        assertTrue(bare.any { reason -> "벌주는 말" in reason && RoastSeverity.isHard(reason) }, "장면 없이 재면 본인 대화에 있어도 떨어진다 $bare")
        val verdict = RoastChecks.verdictProblemsOf("오디션 탈락도 '가자'로 넘긴 한 해.", said, rules)
        assertTrue(verdict.any { reason -> "벌주는 말" in reason && RoastSeverity.isHard(reason) }, "줄 번호 없는 판정 한 줄은 예외가 없다 $verdict")
        val persona = ConclusionDraft("가자왕", 1, GAJA, "{rank}도 결국 '가자'.", personaLine = "오디션 탈락도 '가자'로 넘기는 사람.").personaCheck(said, rules)
        assertTrue(persona.reasons.any { reason -> "벌주는 말" in reason && RoastSeverity.isHard(reason) }, "캐릭터 한 줄도 예외가 없다 $persona")
        assertNull(rules.retiredFrameIn("여기서 난 수영 대신 헬스 감."), "물음표 없는 '여기서 난'은 틀이 아니다")
    }

    @Test
    fun `은퇴한 밈 틀은 떨어지고 덱 메뉴와 작가 입력 유행어에도 실리지 않는다`() {
        listOf("수영 얘기가 한창임. 여기서 난? 헬스를 해 버려.", "수영 공지를 올림. '가자' ← 이 부분 진짜 감동.", "답이 반나절 뒤에 옴. 거북아 그 속도론 절대 못 도망가.").forEach { text ->
            val reasons = TextProblems.of(text, RoastTextKind.EVIDENCE_LINE, gym, rules).toList()
            assertTrue(reasons.any { reason -> "은퇴한 밈 틀" in reason && RoastSeverity.isHard(reason) }, "$text $reasons")
        }
        (0 until SEEDS).flatMap(rules::currentFramesFor).map(FrameHint::frame).forEach { frame ->
            assertTrue(rules.retiredFrames.none { marker -> marker in frame }, frame)
        }
        val slang = TestRoasts.brief(habitMessages()).input().slang.keys
        assertTrue(slang.none { word -> rules.retiredFrames.any { marker -> marker in word } }, slang.toString())
        assertTrue("와졌어" in slang, "지금 도는 틀은 그대로 싣는다")
    }

    @Test
    fun `서버 대체 문장에는 벌주는 말이 없다`() {
        val punitive = catalog.fallback.allTexts().filter { text -> rules.punitiveIn(text) != null }
        assertEquals(emptyList(), punitive)
    }

    @Test
    fun `근거 카드 한 줄이 기록 카드 숫자를 되읽으면 떨어지고 고른 말풍선에 있는 수는 받는다`() {
        val restated = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 혼자 정해 올림. 그 뒤로도 '가자'만 27번 보냄.").problems(gym, rules)
        assertTrue(restated.any { reason -> EvidenceDraft.RESTATED_STAT in reason && RoastSeverity.isHard(reason) }, restated.toString())
        val plain = EvidenceDraft(REASON, 1, GAJA, "수영소집상", "아침 수영 일정을 혼자 정해 올림. 그 뒤로도 '가자'만 27번 보냄.").problems(gymWithoutStats, rules)
        assertTrue(plain.none { reason -> EvidenceDraft.RESTATED_STAT in reason }, "기록 카드가 없으면 칩 숫자는 펀치로 쓴다 $plain")

        assertEquals("27번", gym.restatedStatNumberIn("27번 버스로 출근함.", 1))
        assertNull(gym.restatedStatNumberIn("27번 버스로 출근함.", 4), "고른 말풍선에 있는 수는 장면의 사실이다")
        assertNull(gym.restatedStatNumberIn("밤 11시에 수영 공지 올림."), "시각은 되풀이로 보지 않는다")
        assertNull(gym.restatedStatNumberIn("한 번 더 공지함. 1분 만에 답이 옴."), "1 아래 수는 보지 않는다")
        assertEquals("525개", gym.restatedStatNumberIn("말풍선 525개를 다 수영에 씀."))
    }

    @Test
    fun `판정 한 줄과 마지막 한 줄과 산타의 한마디의 기록 카드 숫자는 무거운 벌점이다`() {
        val reasons = ConclusionDraft("가자왕", 1, GAJA, "'가자' 27번 적립해 {rank}.").checks(gym, rules)
            .first { check -> check.field == ConclusionDraft.FINAL_LINE_FIELD }.reasons
        val restated = reasons.first { reason -> ConclusionDraft.RESTATED_STAT in reason }
        assertFalse(RoastSeverity.isHard(restated), restated)
        assertEquals(HEAVY, RoastSeverity.penaltyOf(listOf(restated)))
        val memo = ConclusionDraft("가자왕", 1, GAJA, "{rank}도 결국 '가자'.", "수영 '가자' 27번은 산타도 따라 외움.").memoCheck(gym, rules)
        assertTrue(memo.reasons.any { reason -> ConclusionDraft.RESTATED_STAT in reason && !RoastSeverity.isHard(reason) }, memo.toString())
        val verdict = RoastChecks.verdictProblemsOf("'가자' 27번에 산타도 따라감.", gym, rules)
        assertTrue(verdict.any { reason -> ConclusionDraft.RESTATED_STAT in reason && !RoastSeverity.isHard(reason) }, verdict.toString())
    }

    @Test
    fun `작가 입력은 기록 카드 사실과 칩 표시와 말풍선 카드 최소 수를 싣고 기록 카드 칩에는 칩 숫자 훅을 달지 않는다`() {
        val input = TestRoasts.mapper.writeValueAsString(gym.input())
        assertTrue("\"stat_cards\"" in input && "\"big_value\":\"'가자' 27번\"" in input, input)
        val chips = gym.input().chips.toList().associateBy(RoastChipHint::chipKey)
        assertEquals(true, chips.getValue(GAJA).onStatCard)
        assertNull(chips.getValue("phrase_heok").onStatCard)
        assertEquals(2, gym.input().minQuotedCards)
        assertFalse("coveredKeys" in input || "covered_keys" in input, "칩 표시용 key 목록은 작가에게 보내지 않는다")

        assertTrue(HookFlag.CHIP_NUMBER in gymWithoutStats.hooksOf(1), gymWithoutStats.hooksOf(1).toString())
        assertFalse(HookFlag.CHIP_NUMBER in gym.hooksOf(1), gym.hooksOf(1).toString())
        assertFalse("\"stat_cards\"" in TestRoasts.mapper.writeValueAsString(gymWithoutStats.input()), "기록 카드가 없으면 싣지 않는다")
    }

    @Test
    fun `칩 값 자리를 쓰는 마지막 한 줄 꼴만 기록 카드 대표 칩에서 뺀다`() {
        val valued = rules.finalShapes.filter(FinalShape::usesValue).map(FinalShape::key)
        assertEquals(listOf("savings"), valued)
        assertTrue(statCards.covers(GAJA) && statCards.covers("longest_streak_days") && !statCards.covers("phrase_heok"))
    }

    @Test
    fun `캐릭터 한 줄은 대표 버릇에 묶이면 작가 문장으로 싣고 빠지거나 떨어지면 대체 없이 비운다`() {
        val brief = TestRoasts.brief(habitMessages())
        val word = chipWordOf(brief, heroOf(brief).second)
        val writtenReview = review(brief, validJson(brief, personaLine = "약속 잡을 때마다 ${word}부터 꺼내는 사람."))
        val written = RoastSheet.EMPTY.absorb(writtenReview, brief, rules).toContent(brief, catalog.fallback, rules)
        val persona = assertNotNull(written.conclusion?.personaLine, writtenReview.checks.toList().toString())
        assertEquals(RoastSource.AI, persona.source)

        val missing = RoastSheet.EMPTY.absorb(review(brief, validJson(brief)), brief, rules).toContent(brief, catalog.fallback, rules)
        assertNull(missing.conclusion?.personaLine, "18판까지의 응답은 캐릭터 한 줄 없이 둔다")
        assertEquals(RoastSource.AI, missing.conclusion?.title?.source)

        val ungrounded = review(brief, validJson(brief, personaLine = "산타 썰매를 혼자 끄는 듬직한 사람."))
        assertFalse(ungrounded.checks.passed(ConclusionDraft.PERSONA_FIELD), ungrounded.checks.toList().toString())
        val failed = RoastSheet.EMPTY.absorb(ungrounded, brief, rules)
        assertFalse(ConclusionDraft.PERSONA_FIELD in failed.missingFields(), "캐릭터 한 줄은 고쳐 쓰기를 부르지 않는다")
        assertNull(failed.toContent(brief, catalog.fallback, rules).conclusion?.personaLine)
    }

    @Test
    fun `캐릭터 한 줄은 글자 수와 지어낸 숫자를 지키고 기록 카드 숫자는 벌점만 받는다`() {
        val draft = ConclusionDraft("가자왕", 1, GAJA, "{rank}도 결국 '가자'.")
        val short = draft.copy(personaLine = "가자 외침.").personaCheck(gym, rules)
        assertFalse(short.passed, short.toString())
        val invented = draft.copy(personaLine = "'가자'를 31번 외치며 수영 가는 사람.").personaCheck(gym, rules)
        assertTrue(invented.reasons.any { reason -> "숫자 표현" in reason }, invented.toString())
        val restated = draft.copy(personaLine = "'가자' 27번으로 수영을 소집하는 사람.").personaCheck(gym, rules)
        assertTrue(restated.passed, restated.toString())
        assertTrue(restated.reasons.any { reason -> "기록 카드 숫자" in reason }, restated.toString())
        val grounded = draft.copy(personaLine = "아침 수영도 '가자' 한마디로 여는 사람.").personaCheck(gym, rules)
        assertTrue(grounded.passed && grounded.reasons.isEmpty(), grounded.toString())
    }

    @Test
    fun `말풍선을 붙일 칩이 모자라면 말풍선 카드 최소 수를 싣지 않는다`() {
        val bare = briefOf(GIFT, listOf(phrase("gaja", "가자", "27번")), emptyList(), RoastSlots(2, 1, 0), quotes = listOf("가자"), transcript = true)
        assertNull(bare.minQuotedCards())
        val one = briefOf(GIFT, listOf(phrase("gaja", "가자", "27번")), lines, RoastSlots(2, 1, 0), quotes = listOf("가자"), transcript = true)
        assertEquals(1, one.minQuotedCards())
    }

    @Test
    fun `기록 카드 숫자는 단위까지 견주고 순위·사람 수·날짜와 따옴표 안 수는 보지 않는다`() {
        val hints = StatCardHints(
            listOf(
                StatCardHint("NUMBERS", "message_count", "525개", "방 평균의 2.4배 · 5명 중 1위", "최장 4일 연속 단톡 출근"),
                StatCardHint("DAYS", "busiest_day", "하루 14개", null, "8월 14일 · 내 평소의 3배"),
            ),
        )
        assertEquals("525개", hints.restatedNumberIn("말풍선 525개를 다 씀."))
        assertNull(hints.restatedNumberIn("525번 버스 타고 출근함."), "단위가 다르면 다른 사실이다")
        assertNull(hints.restatedNumberIn("5명 중 1위 같은 기세임."), "순위와 사람 수는 보지 않는다")
        assertNull(hints.restatedNumberIn("14일에 공지 올림."), "날짜의 일은 기록 카드 사실이 아니다")
        assertEquals("14개", hints.restatedNumberIn("하루에 공지 14개를 올림."))
        assertNull(hints.restatedNumberIn("'525개' 소리만 남김."), "따옴표로 든 본인 말 안의 수는 보지 않는다")
    }

    @Test
    fun `기록 카드에 없는 제 칩 값은 근거 카드에 써도 되고 기록 카드 덧붙는 사실에 찍힌 칩은 기록 카드 칩이다`() {
        val hints = StatCardHints(listOf(StatCardHint("HABIT", GAJA, "'가자' 27번", null, "2위 '헉' 12번"), StatCardHint("DAYS", "attendance_days", "출석 9번")))
        val brief = briefOf(
            GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "12번"), phrase("hmm", "흠", "9번")), lines, RoastSlots(2, 1, 0),
            quotes = listOf("가자", "헉", "흠"), transcript = true, statCards = hints,
        )
        assertTrue(brief.isOnStatCard("phrase_heok"), "덧붙는 사실의 2위 입버릇도 기록 카드에 찍혔다")
        assertFalse(brief.isOnStatCard("phrase_hmm"))
        assertEquals("12번", brief.restatedStatNumberIn("헉 소리만 12번 냄.", chipKey = "phrase_heok"))
        assertNull(brief.restatedStatNumberIn("흠 소리만 9번 냄.", chipKey = "phrase_hmm"), "기록 카드에 없는 제 칩 값은 칩 숫자 펀치다")
        assertEquals("9번", brief.restatedStatNumberIn("흠 소리만 9번 냄."))
    }

    @Test
    fun `실제 기록 카드의 입버릇 2위·3위 칩도 기록 카드 칩으로 본다`() {
        val cards = TestRecapStats.builderOf(TestRecapStats.heavy).cards(true, 0, Int.MAX_VALUE)
        val hints = StatCardHints.of(null, cards, true)
        val habit = cards.toList().first { stat -> stat.kind == RecapStatKind.HABIT }
        assertTrue(hints.covers(habit.metricKey))
        val ranked = Regex("'([^']+)' ([0-9,]+번)").findAll(habit.secondaryLine.orEmpty()).toList()
        ranked.forEach { match -> assertTrue(hints.covers("phrase_other", RoastChip("'${match.groupValues[1]}'", match.groupValues[2])), match.value) }
        val number = Regex("[0-9][0-9,]*번").find(habit.bigValue)?.value
        if (number != null) assertEquals(number.replace(",", ""), hints.restatedNumberIn("그 말만 ${number} 침."))
    }

    @Test
    fun `둘이 나눈 대화의 기록 카드 사실에는 상대 말에서 나온 비교를 싣지 않는다`() {
        val stat = TestRecapStats.builderOf(TestRecapStats.heavy).cards(false, 0, Int.MAX_VALUE).toList().first()
            .copy(comparison = "상대의 3배", secondaryLine = "새벽 비율 41% · 상대는 0번")
        val pair = StatCardHints.of(null, RecapStats(listOf(stat)), false).toList().single()
        assertNull(pair.comparison)
        assertEquals("새벽 비율 41%", pair.detail)
        val group = StatCardHints.of(null, RecapStats(listOf(stat)), true).toList().single()
        assertEquals("상대의 3배", group.comparison, "여럿이 나눈 대화는 그대로 싣는다")

        val numbers = RecapNumbers(600, null, 5, RoomStats(1_000, 2, 1, 400, RoomBuckets(400, 0, 0, 0, 0)))
        val head = StatCardHints.of(numbers, RecapStats.EMPTY, null).toList().single()
        assertTrue(head.comparison?.let(RecapNumbers::isPairShare) != true, head.toString())
        assertTrue(head.detail.orEmpty().contains("갠톡"), "방 집계가 둘이면 갠톡이라 쓴다: $head")
    }

    @Test
    fun `기록 카드 글에 나오는 숫자 단위는 모두 견주는 단위이거나 보지 않는 단위다`() {
        val known = StatCardHints.COUNTED_UNITS + StatCardHints.IGNORED_UNITS
        val texts = listOf(TestRecapStats.heavy, TestRecapStats.average, TestRecapStats.quiet).flatMap { stats ->
            listOf(true, false).flatMap { group ->
                (0 until SEEDS).flatMap { seed -> TestRecapStats.builderOf(stats).cards(group, seed, Int.MAX_VALUE).toList() }
                    .flatMap { stat -> listOfNotNull(stat.bigValue, stat.comparison, stat.secondaryLine, stat.trait, stat.value) }
            }
        } + Files.readString(Path.of(STATS_JSON))
        val units = texts.flatMap { text -> UNIT_AFTER_NUMBER.findAll(text).map { match -> match.groupValues[1] }.toList() }.toSet()
        assertTrue(units.isNotEmpty())
        val unknown = units.filterNot { unit -> known.any(unit::startsWith) }
        assertEquals(emptyList(), unknown, "새 단위는 StatCardHints.COUNTED_UNITS나 IGNORED_UNITS에 넣는다")
    }

    companion object {
        private const val STATS_JSON = "src/main/resources/recap/stats.json"

        /** 수 바로 뒤(띄어쓰기 하나까지)의 단위 글자. 슬롯 자리 표시({count})는 수가 아니라 보지 않는다. */
        private val UNIT_AFTER_NUMBER = Regex("[0-9][0-9,]*(?:\\.[0-9]+)?\\s?([가-힣%]+)")
        private const val GIFT = 8120
        private const val REASON = "reason"
        private const val GAJA = "phrase_gaja"
        private const val SEEDS = 12
        private const val HEAVY = 5
    }
}
