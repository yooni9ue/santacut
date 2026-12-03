package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftGrade
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 10차(작가 프롬프트 14판) 판정관 지적 고침: 칭찬 평가로 닫은 펀치와 칭찬만 한 덱, 산타 말투가 아닌 판정·마지막 한 줄, 순위 자랑,
 * 틀 끝말 대체 문장, 대표 입버릇 지키기, 항목 점수 깎인 말, 말풍선 없는 카드, 지어낸 합성어·외모 단정어, 대화 종류에 맞춘 공유 문구.
 */
class RecapRound9Test {
    private val rules = TestRoasts.catalog.rules
    private val fallback = TestRoasts.catalog.fallback

    private val sweet = briefOf(
        GIFT, listOf(metric(KIND, 33.0, 99.0), phrase("hwaiting", "화이팅", "18번"), phrase("gomawo", "고마워", "53번")),
        listOf("고마워 자기 진짜 최고야", "자기도 오늘 하루 화이팅이야", "포폴부터 모의면접까지 다 고마워 진심으로", "회사 1층에 놓고 왔어 약봉투"),
        RoastSlots(2, 0, 0), quotes = listOf("화이팅", "고마워"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 1,
    )

    private fun card(kind: String, lineId: Int?, chipKey: String, label: String, line: String) = EvidenceDraft(kind, lineId, chipKey, label, line)

    @Test
    fun `근거 한 줄의 둘째 박자를 칭찬 평가로 닫으면 떨어지고 놀림으로 닫으면 받는다`() {
        val praise = card(REASON, 2, "phrase_hwaiting", "응원배송상", "카톡 첫마디부터 화이팅 보내며 힘 실어줌. 하루를 활기차게 시작하는 에너지가 됨.").problems(sweet, rules)
        val tease = card(REASON, 2, "phrase_hwaiting", "응원배송상", "카톡 첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림.").problems(sweet, rules)

        assertTrue(praise.any { reason -> "칭찬 평가" in reason }, praise.toString())
        assertFalse(tease.any { reason -> "칭찬 평가" in reason }, tease.toString())
        assertEquals("대단함", rules.evaluativeCloserIn("주변 챙기는 솜씨가 대단함."))
    }

    @Test
    fun `덱의 칭찬 카드 펀치가 모두 칭찬 낱말이면 마지막 칭찬 카드가 떨어진다`() {
        val warm = card(REASON, 1, KIND, "칭찬배송상", "자기 최고야를 인사처럼 건넸음. 듣는 쪽 마음까지 다정하게 녹는 중.")
        val praise = card(REASON, 2, "phrase_hwaiting", "응원배송상", "카톡 첫마디부터 화이팅 보내고 시작했음. 받는 쪽 기분이 훈훈하게 풀리는 중.")
        val tease = card(REASON, 2, "phrase_hwaiting", "응원배송상", "카톡 첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림.")

        val allPraise = EvidenceDrafts(listOf(warm, praise)).checks(sweet, rules)
        val undercut = EvidenceDrafts(listOf(warm, tease)).checks(sweet, rules)

        assertTrue(allPraise.last().reasons.any { reason -> "칭찬 카드가 모두" in reason }, allPraise.toString())
        assertTrue(undercut.none { check -> check.reasons.any { reason -> "칭찬 카드가 모두" in reason } }, undercut.toString())
    }

    @Test
    fun `판정 한 줄·마지막 한 줄은 본인 말투·끝 표시 없음·말풍선 옮기기·묘사 끝이면 떨어진다`() {
        val voice = TextProblems.of("모의면접 도와줘서 고마워", RoastTextKind.VERDICT_LINE, sweet, rules).toList()
        val copied = TextProblems.of("포폴부터 모의면접까지 다 고마워.", RoastTextKind.FINAL_LINE, sweet, rules).toList()
        val described = TextProblems.of("약봉투 챙기며 고마워 연발함.", RoastTextKind.FINAL_LINE, sweet, rules).toList()
        val santa = TextProblems.of("약봉투까지 챙긴 응원단, 선물 확정.", RoastTextKind.FINAL_LINE, sweet, rules).toList()

        assertTrue(voice.any { reason -> "본인 말투" in reason }, voice.toString())
        assertTrue(voice.any { reason -> "끝 표시가 없다" in reason }, voice.toString())
        assertTrue(copied.any { reason -> "거의 그대로" in reason }, copied.toString())
        assertTrue(described.any { reason -> "버릇 묘사로 끝난다" in reason }, described.toString())
        assertFalse(santa.any { reason -> "본인 말투" in reason || "끝 표시" in reason || "거의 그대로" in reason || "버릇 묘사" in reason }, santa.toString())
    }

    @Test
    fun `대화 속 구체 낱말로 찌른 마지막 한 줄은 덱 칩과 겹치지 않아도 일반론으로 떨어지지 않는다`() {
        val conclusion = ConclusionDraft("응원 배송러", 2, "phrase_hwaiting", "약봉투까지 챙긴 응원단, 선물 확정.")
        val reasons = conclusion.checks(sweet, rules).flatMap(RoastCheck::reasons)

        assertFalse(reasons.any { reason -> reason.startsWith("final_line") && "일반론" in reason }, reasons.toString())
    }

    @Test
    fun `작가 판정 한 줄·마지막 한 줄·칭호의 순위 자랑은 떨어지고 대체 문장 풀에는 틀 끝말과 순위 자랑이 없다`() {
        val claimed = TextProblems.of("'화이팅' 소리 들고 등극, 티~원.", RoastTextKind.FINAL_LINE, sweet, rules).toList()
        val pool = GiftGrade.entries.flatMap { grade ->
            val verdict = GiftVerdict(sampleOf(grade))
            val band = fallback.bandOf(grade)
            TestRoasts.catalog.punch.poolOf(verdict).fallbacks() + band.all() +
                (0 until SEEDS).mapNotNull { seed -> TestRoasts.catalog.punch.verdictFor(verdict, seed, rules)?.fallback }
        }

        assertTrue(claimed.any { reason -> "순위 자랑" in reason }, claimed.toString())
        pool.forEach { text ->
            assertEquals(null, rules.templateTailIn(text), text)
            assertEquals(null, rules.rankClaimIn(text), text)
        }
    }

    @Test
    fun `지어낸 합성어·추상 명사 칭호·외모 단정어는 떨어지고 본인이 쓴 외모 말은 받는다`() {
        val compound = TextProblems.of("선제시 고기러", RoastTextKind.TITLE, sweet, rules).toList()
        val kingInside = TextProblems.of("정산왕 고마움", RoastTextKind.TITLE, sweet, rules).toList()
        val label = TextProblems.of("의사물음상", RoastTextKind.LABEL, sweet, rules).toList()
        val looks = TextProblems.of("마라탕 사주는 너는 연말 최고 훈남임.", RoastTextKind.SANTA_MEMO, sweet, rules).toList()
        val said = briefOf(GIFT, listOf(metric(KIND, 33.0, 99.0)), listOf("오늘 훈남 소리 들었음 진짜"), RoastSlots(1, 0, 0), transcript = true)

        assertTrue(compound.any { reason -> "지어낸 합성어" in reason }, compound.toString())
        assertFalse(kingInside.any { reason -> "합성어" in reason }, "작가 프롬프트 17판(12차)부터 '왕'은 칭호 안팎 어디서든 받는다 $kingInside")
        assertTrue(kingInside.any { reason -> "추상 명사" in reason }, kingInside.toString())
        assertTrue(label.any { reason -> "지어낸 합성어" in reason }, label.toString())
        assertTrue(looks.any { reason -> "외모" in reason }, looks.toString())
        assertFalse(TextProblems.of("연말 훈남 인증 완료함.", RoastTextKind.SANTA_MEMO, said, rules).toList().any { reason -> "외모" in reason })
    }

    @Test
    fun `가장 튀는 입버릇이 대표 사실이 되고 덱에서 빠지면 대체 카드 자리를 그 칩이 차지한다`() {
        val roaster = briefOf(
            GIFT,
            listOf(
                metric(KIND, 16.0, 99.0), metric(LAUGH, 1.2, 82.0),
                phrase("mwoim", "뭐임", "38번").copy(specificity = 3.2), phrase("nodap", "노답", "27번").copy(specificity = 3.5),
            ),
            listOf("고마워 진짜 올해 단톡 복지 담당", "사기당했네 ㅋㅋㅋ 개웃기다", "와 이 자신감 뭐임 인정 ㅋㅋ", "400장 중에 고른 게 이거면 노답"),
            RoastSlots(2, 1, 0), quotes = listOf("뭐임", "노답"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 9,
        )
        val written = listOf(
            RoastEvidence(EvidenceKind.REASON, 1, KIND, roaster.chipOf(KIND), roaster.quoteOf(1), "다정투입상", "톡방 복지 담당이라며 고마워함. 복지 예산은 본인 지갑에서 나가는 중.", RoastSource.AI),
            RoastEvidence(EvidenceKind.REASON, 2, LAUGH, roaster.chipOf(LAUGH), roaster.quoteOf(2), "웃음투척상", "사기당한 이야기에 빵 터짐. 위로는 웃음 끝나고 배송 예정임.", RoastSource.AI),
        )
        val fallbackCut = fallback.evidenceOf(EvidenceKind.CUT, 0, checkNotNull(roaster.facts.chipFacts().find("phrase_mwoim")))
        val deck = roaster.finishedDeck(RoastEvidences(written + fallbackCut), fallback)

        assertEquals("phrase_nodap", roaster.signatureKey())
        assertTrue("phrase_nodap" in deck.chipKeys(), deck.chipKeys().toString())
        assertEquals(4, deck.toList().first { card -> card.chipKey == "phrase_nodap" }.lineId)
    }

    @Test
    fun `선물 덱의 깎인 말이 항목 점수 카드뿐이면 입버릇 칩 카드로 바꾸고 항목 문구는 시드마다 다르다`() {
        val chat = briefOf(
            GIFT, listOf(metric(KIND, 33.0, 99.0), phrase("ppalri", "빨리", "41번")),
            listOf("고마워 자기 진짜 최고야", "빨리 보내라 주말 전에"), RoastSlots(1, 1, 0), quotes = listOf("빨리"), kinds = TestRoasts.dossier.kinds, transcript = true,
        )
        val reason = RoastEvidence(EvidenceKind.REASON, 1, KIND, chat.chipOf(KIND), chat.quoteOf(1), "칭찬배송상", "자기 최고야를 인사처럼 건넸음. 듣는 쪽 광대가 종일 승천 중.", RoastSource.AI)
        val completed = RoastEvidences(listOf(reason)).completedFor(true, STRONG, fallback)
        val deck = chat.finishedDeck(completed, fallback)
        val mildLines = (0 until SEEDS).map { seed -> RoastEvidences(listOf(reason)).completedFor(true, STRONG, fallback, seed = seed).toList().last().line }.toSet()

        assertTrue(completed.chipKeys().any { key -> key.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) })
        val cut = deck.toList().single { card -> card.kind == EvidenceKind.CUT }
        assertEquals("phrase_ppalri", cut.chipKey)
        assertEquals(2, cut.lineId)
        assertTrue(mildLines.size > 1, mildLines.toString())
        assertTrue(mildLines.none { line -> "그나마" in line }, mildLines.toString())
    }

    @Test
    fun `말풍선 없는 새벽 출몰률 카드에는 새벽에 보낸 줄을 붙인다`() {
        val owl = briefOf(
            GIFT, listOf(phrase("rejeondeu", "레전드", "34번"), metric(NIGHT, 0.41, 99.0).copy(quoteRule = QuoteRule.NIGHT)),
            listOf("이거 레전드 아니냐 진짜", "새벽 세시에 라면 끓이는 중"), RoastSlots(1, 1, 0), quotes = listOf("레전드"), transcript = true,
            times = listOf(NOON, LocalDateTime.of(2026, 5, 2, 3, 10)),
        )
        val night = RoastEvidence(EvidenceKind.CUT, null, NIGHT, owl.chipOf(NIGHT), null, "새벽출몰상", "새벽에 편의점 조합만 찾아냄. 잠 대신 야식 칼로리만 쌓이는 중.", RoastSource.AI)
        val deck = owl.finishedDeck(RoastEvidences(listOf(night)), fallback)

        assertEquals(2, deck.toList().single().lineId)
    }

    @Test
    fun `요즘 밈 틀은 허용 유행어로 세고 라우럴은 지어낸 유행어가 아니며 낡은 줄임말은 막는다`() {
        assertEquals(null, rules.inventedIn("방이 조용해짐. 혼자 라우럴 외치는 중임."))
        assertEquals(1, rules.slangCountIn("방이 조용해짐. 혼자 라우럴 외치는 중임."))
        assertTrue(rules.isPunch("야식 고르다 썰매에 와졌어."))
        assertTrue(rules.bannedIn("새벽까지 떠든 건 스불재.") != null)
        assertTrue(rules.bannedIn("그 연타는 할많하않.") != null)
        assertTrue(rules.bannedIn("이 정도면 실화냐.") != null)
        assertEquals(setOf("거북아 그 속도론"), rules.slangStemsIn("답장이 반나절 걸림. 거북아 그 속도론 절대 못 도망가."))
    }

    @Test
    fun `화살표는 따옴표 인용 바로 뒤에서만, 합쇼체는 후기 말투 틀에서만, 이것은 내가 틀은 본인 말투로 보지 않는다`() {
        val framed = TextProblems.of("면접 응원 끝에 '화이팅'. ← 이 부분 진짜 감동.", RoastTextKind.EVIDENCE_LINE, sweet, rules).toList()
        val stray = TextProblems.of("면접 응원 끝에 화이팅 보냄. ← 이게 진짜 응원임.", RoastTextKind.EVIDENCE_LINE, sweet, rules).toList()

        assertFalse(framed.any { reason -> "화살표" in reason || "첫 박자 끝" in reason }, framed.toString())
        assertTrue(stray.any { reason -> "화살표" in reason }, stray.toString())
        assertEquals(null, rules.toneIn("말은 짧지만 또 듣고 싶은 축하입니다."))
        assertTrue(rules.toneIn("축하가 제일 좋습니다.") != null)
        assertEquals(null, rules.firstPersonIn("이것은 내가 알림을 끄게 된 이야기다."))
        assertEquals("내가", rules.firstPersonIn("내가 알림을 껐음."))
    }

    @Test
    fun `회귀 - 리뷰 지적 오탐, 깎인 말·범위 한정 평가, 나다 동사, 밈 틀 박자, 본인이 쓴 금지 유행어·순위 말은 막지 않는다`() {
        val cut = card("cut", null, KIND, "핑계완벽상", "약속 미루는 말이 매번 새로움. 핑계 하나는 완벽함.").problems(sweet, rules)
        val limited = card(REASON, 2, "phrase_hwaiting", "응원배송상", "카톡 첫마디부터 화이팅 보내고 시작했음. 답장 속도만 빠름.").problems(sweet, rules)
        val said = briefOf(
            GIFT, listOf(metric(KIND, 33.0, 99.0)), listOf("이번 롤드컵 우승 진짜 억까 아니냐", "콘서트 앞자리 잡았다"), RoastSlots(1, 0, 0), transcript = true,
        )

        assertFalse(cut.any { reason -> "칭찬 평가" in reason }, cut.toString())
        assertFalse(limited.any { reason -> "칭찬 평가" in reason }, limited.toString())
        listOf("고기 냄새 나는 단톡임.", "말투에 티 나도 모름.", "화 나는 건 산타임.").forEach { text -> assertEquals(null, rules.firstPersonIn(text), text) }
        assertEquals("나는", rules.firstPersonIn("나는 산타임."))
        assertFalse(rules.praisesIn("면접 응원 끝에 '화이팅'. ← 이 부분 진짜 감동."))
        assertFalse(rules.praisesIn("기록을 또 세웠음. 최고 기록만 갈아치우는 중."))
        assertFalse(EvidenceDrafts.allPraise(listOf("야식을 또 시킴. 착한 아이 명단에서 미끄러질 뻔함."), rules))
        assertFalse(TextProblems.of("롤드컵 우승까지 억까라 부르는 중.", RoastTextKind.SANTA_MEMO, said, rules).toList().any { reason -> "순위 자랑" in reason || "금지어" in reason })
        assertTrue(TextProblems.of("억까 소리 들고 썰매 등극.", RoastTextKind.FINAL_LINE, sweet, rules).toList().any { reason -> "순위 자랑" in reason })
        assertTrue(rules.isQuotable("eokka", "억까"))
        assertFalse(rules.isQuotable("kingbat", "킹받네"))
    }

    @Test
    fun `같은 밈 틀을 다시 쓴 근거 카드는 그 카드만 떨어지고 흔한 문법은 밈 틀로 세지 않는다`() {
        val first = card(REASON, 1, KIND, "칭찬배송상", "자기 최고야를 인사처럼 건넸음. 웃은 건 아님.")
        val second = card(REASON, 2, "phrase_hwaiting", "응원배송상", "카톡 첫마디부터 화이팅 보내고 시작했음. 감동한 건 아님.")
        val checks = EvidenceDrafts(listOf(first, second)).checks(sweet, rules)

        assertTrue(checks[1].reasons.any { reason -> "밈 틀(" in reason && RoastSeverity.isHard(reason) }, "13차: 덱에 정해 주는 밈 틀 두 번째는 떨어진다 $checks")
        assertFalse(checks[0].reasons.any { reason -> "밈 틀(" in reason }, checks.toString())
        assertEquals(0, rules.slangCountIn("내일은 내가 하겠어요 그건 아님 그 사람이 하겠어 말했다"))
        assertEquals(1, rules.slangCountIn("오늘은 일찍 자려고 하겠어. 새벽에 또 깸."))
        assertEquals("건 아님", rules.punchClashIn("드립이 좀 웃김. 웃은 건 아님.", "응원이 좀 길었음. 감동한 건 아님."))
    }

    @Test
    fun `저장할 덱은 마무리한 근거 카드 그대로 응답에도 실린다`() {
        val brief = RoastBrief(
            GiftVerdict(GIFT), RoastFacts(listOf(metric(KIND, 33.0, 99.0), phrase("ppalri", "빨리", "41번"))), RoastQuotes(listOf("빨리")), RoastTopics.EMPTY,
            RoastLines(listOf(RoastLine(1, NOON, "고마워 자기 진짜 최고야", emptyList()), RoastLine(2, NOON, "빨리 보내라 주말 전에", emptyList()))), BlockedWords.EMPTY,
            slots = RoastSlots(1, 1, 0), lineQuotes = LineQuotes(listOf(LineQuote(1, "고마워 자기 진짜 최고야", NOON), LineQuote(2, "빨리 보내라 주말 전에", NOON))),
            phrases = TestRoasts.dossier.phrases, kinds = TestRoasts.dossier.kinds, dimensions = STRONG,
        )

        val stored = RoastSheet.EMPTY.toContent(brief, fallback, rules)
        val served = stored.forDeck(GiftVerdict(GIFT), STRONG, fallback)

        assertEquals(stored.evidence.toList(), served.evidence.toList())
        assertTrue(stored.evidence.toList().none { card -> card.chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) && card.kind == EvidenceKind.CUT }, stored.evidence.toList().toString())
    }

    @Test
    fun `공유 문구는 둘이 나눈 대화면 단톡방 대신 갠톡이라 쓴다`() {
        assertTrue("갠톡" in GiftVerdict(GIFT).shareText(groupChat = false))
        assertTrue("단톡방" in GiftVerdict(GIFT).shareText(groupChat = true))
        assertEquals(GiftVerdict(GIFT).shareText(), GiftVerdict(GIFT).shareText(groupChat = null))
    }

    companion object {
        private const val GIFT = 8000
        private const val SEEDS = 6
        private const val REASON = "reason"
        private const val KIND = "kind_words_density"
        private const val LAUGH = "laugh_density"
        private const val NIGHT = "night_ratio"
        private val NOON: LocalDateTime = LocalDateTime.of(2026, 3, 4, 12, 0)
        private val STRONG = ScoreComponents(listOf(BigDecimal(80), BigDecimal(82), BigDecimal(78), BigDecimal(84)))

        private fun sampleOf(grade: GiftGrade): Int = (0..10_000 step 100).first { hundredths -> GiftGrade.of(hundredths) == grade }
    }
}
