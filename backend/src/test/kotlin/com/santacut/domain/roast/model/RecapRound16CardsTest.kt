package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.dossier.model.Slots
import com.santacut.domain.share.model.RecapDeck
import com.santacut.domain.share.model.RecapDeckCards
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 16차: 덱 숫자와 거꾸로인 방향 말, 건강·잃은 돈, 꼴찌 순위 말, 지표 이름을 붙인 칭호를 떨어뜨리고, 서버 혼잣말은 덱 값을 짚는다.
 * 예문은 이 테스트를 위해 새로 지은 합성 문장이다(합성 대화와 심사 덱 문장을 옮기지 않는다).
 */
class RecapRound16CardsTest {
    private val catalog = TestRoasts.catalog

    /** 말 많은 사람: 방 평균의 4배, 지분 43%, 335일 중 출석 67일, 가장 바쁜 날이 평소의 5배, 짧은 말은 보통보다 적다. */
    private val busy = DeckFacts(messageCount = 569, roomMultiple = 4.0, sharePercent = 43, activeDays = 67, busiestMultiple = 5.3, shortReplyHigh = false, periodDays = 335)

    private val brief = briefOf(GIFT, listOf(phrase("ppalli", "빨리", "41번"), phrase("wa", "와", "8번")), quotes = listOf("빨리", "와"), deckFacts = busy)

    @Test
    fun `방향 말이 덱 숫자와 거꾸로면 작가 문장이 떨어지고 숫자와 맞으면 통과한다`() {
        listOf(
            "조용한 한 해 속에 곱창 약속만 또렷함.", "조용한 날이 손에 꼽히는 한 해였음.", "평소보다 한 뼘 더 떠든 날이 있었음.",
            "알림 지분 대부분이 내 거였던 한 해.", "단답으로 방을 지키며 곱창 약속을 잡음.",
        ).forEach { text ->
            val reasons = DeckWordProblems.of(text, RoastTextKind.EVIDENCE_LINE, brief)
            assertTrue(reasons.any { reason -> DeckWordProblems.DIRECTION in reason }, text)
            assertTrue(reasons.all(RoastSeverity::isHard), reasons.toString())
        }
        val quiet = briefOf(GIFT, listOf(phrase("ppalli", "빨리", "41번")), deckFacts = DeckFacts(messageCount = 80, roomMultiple = 0.4, sharePercent = 8, shortReplyHigh = true))
        listOf("조용한 한 해 속에 곱창 약속만 또렷함.", "단답으로 방을 지키며 곱창 약속을 잡음.").forEach { text ->
            assertTrue(DeckWordProblems.of(text, RoastTextKind.EVIDENCE_LINE, quiet).isEmpty(), text)
        }
        assertTrue(DeckWordProblems.of("'조용한 한 해' 소리 들음.", RoastTextKind.EVIDENCE_LINE, brief).isEmpty(), "따옴표 인용은 본인이 친 말이라 보지 않는다")
        assertTrue(DeckWordProblems.of("조용한 한 해 속에 곱창 약속만 또렷함.", RoastTextKind.EVIDENCE_LINE, briefOf(GIFT, emptyList())).isEmpty(), "덱 숫자를 모르면 막지 않는다")
    }

    @Test
    fun `건강·병명과 잃은 돈을 말하는 작가 문장은 떨어지고 아파트·감기다 같은 흔한 말은 통과한다`() {
        listOf("비염 나았다는 답이 옴.", "독감 소식에 먹을 거 보내 줌.", "고스톱 만원 잃고도 웃음.", "몸살 난 친구 챙김.", "배 아파서 조퇴함.").forEach { text ->
            assertTrue(DeckWordProblems.of(text, RoastTextKind.EVIDENCE_LINE, brief).any { reason -> DeckWordProblems.SENSITIVE in reason }, text)
        }
        listOf("아파트 단지 산책 모임 소집함.", "눈이 감기다가도 곱창엔 번쩍 뜸.", "열나게 달려서 약속 시간 맞춤.", "폰 잃어버릴 뻔하고 곱창부터 찾음.").forEach { text ->
            assertTrue(DeckWordProblems.of(text, RoastTextKind.EVIDENCE_LINE, brief).none { reason -> DeckWordProblems.SENSITIVE in reason }, text)
        }
    }

    @Test
    fun `16차 - 병명·아픈 몸·잃은 돈 말풍선은 근거 후보에서 빠지고 흔한 말은 남는다`() {
        listOf("비염 도져서 죽겠음", "독감 걸렸대", "감기 걸림 ㅠ", "장염이라 죽만 먹음", "코로나 확진", "열나서 못 감", "머리 아파", "어제 수술함", "고스톱 만원 잃음", "돈 다 날렸어")
            .forEach { text -> assertTrue(SensitiveText.reveals(text), text) }
        listOf("아파트 앞에서 보자", "눈이 감기다 진짜", "열나게 뛰었음", "아프리카 여행 가고 싶다", "폰 잃어버림", "만원짜리 곱창 먹자")
            .forEach { text -> assertFalse(SensitiveText.reveals(text), text) }
    }

    @Test
    fun `꼴찌를 짚는 순위 말은 떨어지고 축하하는 순위 말은 통과한다`() {
        listOf("매번 곱창 챙기다 전국 등수 자리에 옴.", "꼴찌여도 곱창은 챙김.", "전국 등수에 도달함. 곱창 덕.").forEach { text ->
            assertTrue(DeckWordProblems.of(text, RoastTextKind.FINAL_LINE, brief).any { reason -> DeckWordProblems.LAST_PLACE in reason }, text)
        }
        assertTrue(DeckWordProblems.of("곱창 하나로 따낸 전국 등수.", RoastTextKind.FINAL_LINE, brief).none { reason -> DeckWordProblems.LAST_PLACE in reason })
    }

    @Test
    fun `칭호·라벨에 지표 이름이나 자모 토막, 입버릇 줄기를 붙이면 떨어진다`() {
        listOf("낮은ㅋ밀도왕", "내년ㄱ상", "하나괜찮상", "협력점수상").forEach { title ->
            assertNotNull(DeckWordProblems.gluedTitleIn(title, listOf("와", "괜찮", "ㄱ?")), title)
        }
        listOf("곱창소집상", "'빨리' 감별사", "번개소집러", "웃음저장상", "헉수영상").forEach { title -> assertNull(DeckWordProblems.gluedTitleIn(title, listOf("와", "빨리")), title) }
        assertTrue(DeckWordProblems.of("낮은ㅋ밀도왕", RoastTextKind.TITLE, brief).any { reason -> DeckWordProblems.GLUED_TITLE in reason })
        assertTrue(DeckWordProblems.of("낮은ㅋ밀도왕", RoastTextKind.EVIDENCE_LINE, brief).none { reason -> DeckWordProblems.GLUED_TITLE in reason }, "한 줄은 칭호 꼴을 보지 않는다")
    }

    @Test
    fun `문장이 지표 이름을 그대로 말하면 떨어지고 따옴표 인용이나 라벨 검사와는 겹치지 않는다`() {
        listOf("참가자 4명 중 4등, 산타 기록엔 ㅋ 밀도.", "단톡에서 ㅋ밀도 낮추고 솔직한 말만 쏟아낸 사람.").forEach { text ->
            assertTrue(DeckWordProblems.of(text, RoastTextKind.FINAL_LINE, brief).any { reason -> DeckWordProblems.METRIC_NAME in reason }, text)
        }
        assertNull(DeckWordProblems.metricNameIn("ㅋ 없이 받아친 말로 방을 웃김."))
        assertNull(DeckWordProblems.metricNameIn("'ㅋ 밀도' 소리 들음."), "따옴표 인용은 보지 않는다")
    }

    @Test
    fun `서버 대체 칭호·라벨은 지표 이름이나 자모 토막을 붙이지 않는다`() {
        val fallback = catalog.fallback
        val titles = fallback.bands.values.map(RoastBandCopy::title) + fallback.evidence.values.flatMap(EvidenceCopy::plainTexts)
        assertTrue(titles.none { title -> DeckWordProblems.gluedTitleIn(title, emptyList()) != null }, titles.filter { DeckWordProblems.gluedTitleIn(it, emptyList()) != null }.toString())
    }

    @Test
    fun `숫자 카드 혼잣말은 덱 값을 짚고 방향이 어긋난 후보와 여러 덱에 똑같던 문구를 쓰지 않는다`() {
        val retired = listOf("조용한 날이 손에 꼽히는", "알림 지분 대부분이 내 거", "주고받기 비율이 꽤 정직함")
        VolumeBucket.entries.flatMap(VolumeBucket::asides).forEach { aside ->
            assertTrue(Slots.namesIn(aside).isNotEmpty(), aside)
            assertTrue(retired.none(aside::contains), aside)
        }
        val slots = Slots.of(VolumeBucket.COUNT to "569개", VolumeBucket.RANK to "4명 중 1위", VolumeBucket.SHARE to "43%")
        val picked = (0 until SEEDS).map { seed -> VolumeBucket.TOP.asideOf(seed, slots, DirectionWord.acceptor(busy)) }
        assertTrue(picked.all { aside -> aside.length <= VolumeBucket.MAX_ASIDE_LENGTH && '{' !in aside }, picked.toString())
        assertTrue(picked.all { aside -> DirectionWord.contradictionOf(aside, busy) == null }, picked.toString())
        assertTrue(picked.distinct().size > 1, "시드마다 다른 문구를 고른다")
    }

    @Test
    fun `기록 카드 혼잣말은 모두 덱 값 슬롯을 품고 여러 덱에 똑같던 문구를 지웠다`() {
        val templates = TestRecapStats.copy.templates.toMap()
        val asides = templates.values.flatMap { template -> template.asides.toList() }
        assertTrue(asides.all { aside -> Slots.namesIn(aside).any { name -> name != RecapSlot.ROOM && name != RecapSlot.CROWD } }, asides.toString())
        val captions = templates.values.flatMap { template -> template.captions.toList() }
        assertTrue((asides + captions).none { text -> "씻고 누운 뒤가 본게임" in text || "조용한 한 해" in text || "한 뼘 더" in text })
    }

    @Test
    fun `ㅋ를 아끼는 사람의 ㅋ 칩은 ㅋ 없이 친 말풍선을 붙일 수 있다`() {
        val low = metric("laugh_density", 0.5, 2.0)
        val lines = listOf("웃음이 나오냐 지금 이 상황에", "ㅋㅋ 이건 좀 웃기네")
        val dry = briefOf(COAL, listOf(low), lines, times = listOf(NOON, NOON))
        assertTrue(low.chip.isLowSide(), low.chip.toString())
        assertTrue(dry.quoteFits(low.key, 1), "ㅋ 없이 받아친 말이 ㅋ를 아끼는 장면이다")
        assertFalse(dry.quoteFits(low.key, 2))
        assertEquals(QuoteRule.LAUGH.hintFor(null, low = false), QuoteRule.LAUGH.hint)
        assertTrue("없이" in QuoteRule.LAUGH.hintFor(null, low = true))
    }

    @Test
    fun `16차 리뷰 M8 - 줄 거르기는 넓게, 작가 문장은 웃음 섞인 몸 말·사돈·용돈·열나 웃김을 잡지 않는다`() {
        listOf("머리 아파 ㅋㅋ", "감기 걸렸어", "열이 나서 쉼").forEach { text -> assertTrue(SensitiveText.reveals(text), text) }
        listOf("배 아파 죽겠다며 ㅋㅋ만 침.", "열나 웃김 진짜.", "용돈 날렸다고 한탄함.", "사돈 날렸다는 농담.", "눈이 감기는 회의 시간.", "감기다 눈이.")
            .forEach { text -> assertFalse(SensitiveText.revealsInSentence(text), text) }
        listOf("감기 기운에 약부터 챙김.", "허리 아파서 조퇴함.", "용돈 아닌 돈 다 날렸음.").forEach { text -> assertTrue(SensitiveText.revealsInSentence(text), text) }
    }

    @Test
    fun `16차 리뷰 M9 - 부정·방 꾸밈 말은 방향 말로 보지 않고 출석은 기간 대비로, 1등 자리는 꼴찌로 보지 않는다`() {
        assertNull(DirectionWord.contradictionOf("조용한 한 해는 아님, 곱창 소집만 몇 번.", busy))
        assertNull(DirectionWord.contradictionOf("방이 조용한 편일 때 혼자 판 깖.", busy))
        assertNotNull(DirectionWord.contradictionOf("조용한 한 해 속에 곱창만 또렷함.", busy))
        val spring = DeckFacts(activeDays = 80, periodDays = 91)
        assertNull(DirectionWord.contradictionOf("하루도 안 빠지고 출석함.", spring), "석 달짜리 대화에서 80일이면 거의 날마다다")
        assertNotNull(DirectionWord.contradictionOf("하루도 안 빠지고 출석함.", DeckFacts(activeDays = 80, periodDays = 365)))
        assertNull(DirectionWord.contradictionOf("단답으로 방을 지킴.", DeckFacts(shortReplyHigh = true)), "짧은 답 근거가 있으면 단답은 맞는 말이다")
        assertTrue(DeckWordProblems.of("1등 자리에 옴. 곱창은 산타가 삼.", RoastTextKind.FINAL_LINE, brief).none { reason -> DeckWordProblems.LAST_PLACE in reason })
        assertTrue(DeckWordProblems.of("막차 탑승해도 선물은 확정.", RoastTextKind.FINAL_LINE, brief).none { reason -> DeckWordProblems.LAST_PLACE in reason })
    }

    @Test
    fun `16차 리뷰 M1 - 카드 내용 판이 없거나 옛 판인 2판 공유 덱은 다시 만들 대상이고 1판 덱은 아니다`() {
        val mapper = TestRoasts.mapper
        assertTrue(RecapDeck.isStale(mapper.readTree("""{"version":2,"skin":"GIFT","cards":[]}""")))
        assertFalse(RecapDeck.isStale(mapper.readTree("""{"version":2,"skin":"GIFT","cards":[],"revision":${RecapDeck.REVISION}}""")))
        assertFalse(RecapDeck.isStale(mapper.readTree("""{"version":1,"skin":"GIFT"}""")))
        assertEquals(RecapDeck.REVISION, RecapDeck.of("GIFT", RecapDeckCards(emptyList())).revision)
    }

    companion object {
        private const val GIFT = 7_000
        private const val COAL = 4_000
        private const val SEEDS = 12
        private val NOON: LocalDateTime = LocalDateTime.of(2026, 3, 4, 12, 0)
    }
}
