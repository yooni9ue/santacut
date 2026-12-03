package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRecapFacts.COAL
import com.santacut.TestRecapFacts.PUSHER_LINES
import com.santacut.TestRecapFacts.ROASTER_LINES
import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapFacts.pusherFacts
import com.santacut.TestRecapFacts.roasterFacts
import com.santacut.TestRecapFacts.thanks
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftGrade
import com.santacut.domain.analysis.model.GiftVerdict
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 6차 심사 지적 1: 결론 경로. 5차 실측에서 선물 덱 결론이 무너졌다(sweet '올해 다정왕국는 너야.', organizer '따뜻한 말에 산타도 라우럴.').
 * 구간 잠금(는 너야는 90점 이상 틀), 받침 조사, 지어낸 유행어, 본인 말 대표, 대표 버릇으로 만든 대체 결론을 본다.
 * 회귀 예문은 합성 대화(sweet·organizer·pusher·roaster·nightowl 페르소나)의 본인 말과 5차 덱 문장을 옮긴 것이다.
 */
class RecapConclusionPathTest {
    private val catalog = TestRoasts.catalog
    private val rules = catalog.rules
    private val sweet = briefOf(SWEET, listOf(metric("kind_words_density", 50.0, 99.0), phrase("josimhi", "조심히", "71번")), SWEET_LINES, RoastSlots(2, 1, 0))
    private val premium = briefOf(PREMIUM, listOf(metric("kind_words_density", 50.0, 99.0)), SWEET_LINES, RoastSlots(2, 1, 0))
    private val pusher = briefOf(COAL, pusherFacts(), PUSHER_LINES)

    @Test
    fun `회귀 - 75~89점 덱의 마지막 한 줄이 90점 이상 틀(는 너야)을 쓰면 다른 구간의 표현으로 떨어진다`() {
        val problems = TextProblems.of("올해 다정왕국은 너야.", RoastTextKind.FINAL_LINE, sweet, rules).toList()

        assertTrue(problems.any { reason -> reason.startsWith("다른 구간의 표현(는 너야)") }, problems.toString())
        assertNull(premium.foreignMarkIn("올해의 선물 일순위는 너야."))
    }

    @Test
    fun `는 너야 틀은 90점 이상 구간 풀에만 있고 다른 구간도 유행어 없는 대체 마지막 한 줄이 있다`() {
        assertEquals(emptyList(), catalog.punch.violations(rules))
        GiftGrade.entries.filterNot { grade -> grade == GiftGrade.PREMIUM }.forEach { grade ->
            val pool = catalog.punch.poolOf(GiftVerdict(sampleOf(grade)))
            assertFalse(pool.markers().contains(YOU_ARE), grade.name)
            assertTrue(pool.hasPlain(rules), grade.name)
            assertFalse(catalog.fallback.bandOf(grade).plainFinalLine.contains(YOU_ARE), grade.name)
        }
        assertTrue(catalog.punch.poolOf(GiftVerdict(PREMIUM)).markers().contains(YOU_ARE))
    }

    @Test
    fun `회귀 - 빈칸 낱말 뒤 조사가 받침과 어긋나면 떨어진다`() {
        assertEquals(listOf("조사가 받침과 맞지 않는다(다정왕국는)"), TextProblems.particles("올해 다정왕국는 너야.", listOf("다정왕국")).toList())
        assertEquals(emptyList(), TextProblems.particles("올해 다정왕국은 너야.", listOf("다정왕국")).toList())
        assertEquals(listOf("조사가 받침과 맞지 않는다(빨리'이야)"), TextProblems.particles("올해 너는 '빨리'이야~", listOf("빨리")).toList())
        assertEquals(emptyList(), TextProblems.particles("올해 너는 '빨리'야~", listOf("빨리")).toList())
        assertEquals(emptyList(), TextProblems.particles("올해 너는 'ㅇㅇ'이야~", listOf("ㅇㅇ")).toList())
        assertEquals(emptyList(), TextProblems.particles("노답이네 진짜.", listOf("노답")).toList())

        val conclusion = ConclusionDraft("다정왕국", 1, "kind_words_density", "올해 다정왕국는 너야.").check(sweet, rules)
        assertTrue(conclusion.reasons.any { reason -> reason.startsWith("final_line: 조사가 받침과 맞지 않는다") }, conclusion.reasons.toString())
    }

    @Test
    fun `서버가 펀치 틀 빈칸을 채울 때 조사를 받침에 맞춘다`() {
        assertEquals("새벽 수다는 완벽한 스불재.", template("(버릇)은 완벽한 스불재.").filledWith("새벽 수다", null, null))
        assertEquals("'노답' 소리는 완벽한 스불재.", template("(버릇)은 완벽한 스불재.").filledWith("'노답' 소리", null, null))
        assertEquals("올해 너는 '빨리'야~", template("올해 너는 '(입버릇)'이야~").filledWith(null, "빨리", null))
        assertEquals("올해 너는 '노답'이야~", template("올해 너는 '(입버릇)'이야~").filledWith(null, "노답", null))
        assertEquals("새벽 출몰이라고요? 예?", template("(사실)이라고요? 예?").filledWith("새벽 출몰", null, null))
        assertEquals("장문 쓰기라고요? 예?", template("(사실)이라고요? 예?").filledWith("장문 쓰기", null, null))
        assertEquals("올해의 다정왕국은 너야.", template("올해의 (칭호)는 너야.").filledWith(null, null, "다정왕국"))
        assertEquals("새벽 출몰로 굴뚝 프리패스.", template("(버릇)으로 굴뚝 프리패스.").filledWith("새벽 출몰", null, null))
        assertNull(template("올해 너는 '(입버릇)'이야~").filledWith("새벽 출몰", null, null))
    }

    @Test
    fun `회귀 - slang 목록 밖 밈 낱말(럭키비키)은 지어낸 유행어로 떨어지고 11월 유행어가 된 라우럴과 흔한 말은 걸리지 않는다`() {
        val problems = TextProblems.of("따뜻한 말에 산타도 쿠키럴.", RoastTextKind.FINAL_LINE, sweet, rules).toList()

        assertTrue(problems.any { reason -> reason.startsWith("지어낸 유행어(쿠키럴") }, problems.toString())
        assertTrue(rules.slang.allowed.toList().any { word -> word.word == LOUDER })
        assertNull(rules.inventedIn("따뜻한 말에 산타도 라우럴."))
        assertNull(rules.inventedIn("그럴 거면 넌 나가라."))
        assertNull(rules.inventedIn("이럴 줄 알았다."))
        assertNull(rules.inventedIn("올해 너는 '라우럴'이야~"))
        assertEquals("쿠키럴", rules.inventedIn("새벽마다 쿠키럴."))
        listOf("내추럴", "센트럴", "제너럴", "리버럴", "뉴트럴").forEach { word -> assertNull(rules.inventedIn("올해 감성은 $word 그 자체다."), word) }
    }

    @Test
    fun `회귀 - 입버릇이 맞는 줄이 하나뿐인 짧은 석탄 덱은 그 줄을 깎인 말과 대표에 함께 써도 결론이 통과한다`() {
        val short = briefOf(COAL, listOf(phrase("ppalri", "빨리", "84번"), metric("active_days", 247.0, 80.0)), SHORT_COAL_LINES, RoastSlots(0, 1, 1))
        val evidence = EvidenceDrafts(
            listOf(
                EvidenceDraft("cut", 1, PhraseFactSpec.KEY_PREFIX + "ppalri", "재촉연사상", "빨리 소리로 방을 몬다. 포장지가 모자라다."),
                EvidenceDraft("keep", null, "active_days", "개근도장상", "남긴 날만큼은 성실했다. 리본이 풀렸다."),
            ),
        )

        val check = ConclusionDraft("빨리 독촉꾼", 1, PhraseFactSpec.KEY_PREFIX + "ppalri", "빨리 소리 때문에 {rank} 퇴사할게여.").check(short, rules, evidence = evidence)

        assertEquals(PhraseFactSpec.KEY_PREFIX + "ppalri", short.quoteCutKey())
        assertEquals(PhraseFactSpec.KEY_PREFIX + "ppalri", short.heroKey())
        assertFalse(short.hasFreeHeroLine(setOf(1)))
        assertEquals(emptyList(), check.reasons)
    }

    @Test
    fun `짧은 덱이라도 대표로 쓸 다른 입버릇 줄이 남아 있으면 근거 카드 줄을 대표로 다시 쓰지 않는다`() {
        val short = briefOf(COAL, listOf(phrase("ppalri", "빨리", "84번"), metric("active_days", 247.0, 80.0)), SHORT_COAL_LINES + "빨리빨리 좀 하자", RoastSlots(0, 1, 1))
        val evidence = EvidenceDrafts(listOf(EvidenceDraft("cut", 1, PhraseFactSpec.KEY_PREFIX + "ppalri", "재촉연사상", "빨리 소리로 방을 몬다. 루돌프가 놀랐다.")))

        val check = ConclusionDraft("빨리 독촉꾼", 1, PhraseFactSpec.KEY_PREFIX + "ppalri", "빨리 소리 때문에 {rank} 퇴사할게여.").check(short, rules, evidence = evidence)

        assertTrue(short.hasFreeHeroLine(setOf(1)))
        assertTrue(check.reasons.any { reason -> reason.startsWith("다섯 장 덱이라") }, check.reasons.toString())
    }

    @Test
    fun `회귀 - 본인 말풍선이 있는 덱은 통계 칩만 대표로 띄우지 못하고 가장 센 본인 말 입버릇을 대표로 받는다`() {
        val statHero = ConclusionDraft("새벽 독촉꾼", null, "night_ratio", "새벽 출몰 때문에 {rank} 퇴사할게여.").check(pusher, rules)
        val quoteHero = ConclusionDraft("빨리 독촉꾼", 2, PhraseFactSpec.KEY_PREFIX + "ppalri", "빨리 소리 때문에 {rank} 퇴사할게여.").check(pusher, rules)

        assertEquals(PhraseFactSpec.KEY_PREFIX + "ppalri", pusher.heroKey())
        assertEquals(PhraseFactSpec.KEY_PREFIX + "ppalri", pusher.input().heroQuoteChipKey)
        assertTrue(statHero.reasons.any { reason -> reason.contains(STAT_HERO) }, statHero.reasons.toString())
        assertFalse(quoteHero.reasons.any { reason -> reason.contains(STAT_HERO) }, quoteHero.reasons.toString())
    }

    @Test
    fun `회귀 - nightowl 덱은 새벽 통계 대신 이거 레전드다 진짜의 입버릇을 대표로 받고 본인 말이 없으면 통계 대표를 허용한다`() {
        val nightowl = briefOf(COAL, listOf(metric("night_ratio", 0.65, 99.0), phrase("rejeondeu", "레전드"), thanks()), NIGHTOWL_LINES)
        val quoteless = briefOf(COAL, pusherFacts())

        assertEquals(PhraseFactSpec.KEY_PREFIX + "rejeondeu", nightowl.heroKey())
        assertNull(quoteless.heroKey())
        val statHero = ConclusionDraft("새벽 출몰러", null, "night_ratio", "새벽 출몰 때문에 {rank} 퇴사할게여.").check(quoteless, rules)
        assertFalse(statHero.reasons.any { reason -> reason.contains(STAT_HERO) }, statHero.reasons.toString())
    }

    @Test
    fun `회귀 - 작가 결론이 끝내 떨어지면 칭호와 마지막 한 줄을 대표 버릇으로 만든다`() {
        val content = RoastSheet.EMPTY.toContent(pusher, catalog.fallback, rules)
        val conclusion = assertNotNull(content.conclusion)
        val band = catalog.fallback.bandOf(GiftGrade.COAL)

        assertEquals("빨리 대답좀", conclusion.heroQuote)
        assertTrue(conclusion.title.text.contains("빨리"), conclusion.title.text)
        assertTrue(conclusion.finalLine.text.contains("빨리"), conclusion.finalLine.text)
        assertFalse(conclusion.title.text == band.title)
        assertEquals(RoastSource.FALLBACK, conclusion.finalLine.source)
        assertTrue(rules.isPunch(conclusion.finalLine.text), conclusion.finalLine.text)
        assertNull(RoastTextKind.FINAL_LINE.lengthProblemOf(conclusion.finalLine.text))
    }

    @Test
    fun `회귀 - roaster 대체 결론은 석탄 수집가와 착한 척할 거면 넌 나가라 대신 그 사람 버릇을 말한다`() {
        val roaster = briefOf(COAL, roasterFacts(), ROASTER_LINES)
        val conclusion = assertNotNull(RoastSheet.EMPTY.toContent(roaster, catalog.fallback, rules).conclusion)

        assertFalse(conclusion.title.text == STOCK_TITLE, conclusion.title.text)
        assertFalse(conclusion.finalLine.text == STOCK_FINAL, conclusion.finalLine.text)
        assertNotNull(conclusion.heroQuote)
    }

    @Test
    fun `짧은 답이나 ㅇㅇ이 넉넉한 사람만 ㅇㅇ만 치는 애 근거를 저장한다`() {
        val replier = TestRoasts.brief(TestDossiers.selves(List(MESSAGES) { index -> if (index % 2 == 0) "ㅇㅇ" else "내일 저녁 뭐 먹을까 고민이다" }), COAL)
        val talker = TestRoasts.brief(TestDossiers.selves(List(MESSAGES) { "다음 주말에 같이 놀러 가자 어디든 좋아" }), COAL)

        assertTrue(replier.shortReplier)
        assertFalse(talker.shortReplier)
        assertTrue(RoastSheet.EMPTY.toContent(replier, catalog.fallback, rules).isShortReplier())
        assertNull(RoastSheet.EMPTY.toContent(talker, catalog.fallback, rules).shortReplier)
    }

    private fun template(text: String): PunchTemplate = PunchTemplate(text, "틀", "틀 대체 문장.")

    private fun sampleOf(grade: GiftGrade): Int = (0..MAX_HUNDREDTHS step STEP).first { hundredths -> GiftGrade.of(hundredths) == grade }

    companion object {
        private const val SWEET = 8210
        private const val PREMIUM = 9300
        private const val MAX_HUNDREDTHS = 10_000
        private const val STEP = 100
        private const val MESSAGES = 120
        private const val YOU_ARE = "는 너야"
        private const val LOUDER = "라우럴"
        private const val STAT_HERO = "본인 말풍선이 있는 덱이라 대표는 본인 말과 그 칩으로 고른다"
        private const val STOCK_TITLE = "석탄 수집가"
        private const val STOCK_FINAL = "착한 척할 거면 넌 나가라."

        /** 합성 sweet의 본인 말풍선. */
        private val SWEET_LINES = listOf("오늘 얘기 들어줘서 고마워", "조심히 가 내일 봐", "오늘 너무 웃겼어 ㅋㅋ")

        /** 입버릇 '빨리'가 한 줄에만 든 짧은 석탄 덱의 본인 말풍선. */
        private val SHORT_COAL_LINES = listOf("빨리 대답좀", "아직도 안 옴?", "읽었으면 말을 해")

        /** 합성 nightowl의 본인 말풍선. */
        private val NIGHTOWL_LINES = listOf("헐 벌써 세시네", "이거 레전드다 진짜", "야식 뭐 먹지")
    }
}
