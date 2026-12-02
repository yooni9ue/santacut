package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 16차: 대표 입버릇은 덱에서 두 장까지만, 근거 칩은 기록 카드에 찍힌 숫자를 되풀이하지 않고, 지표 이름·민감한 글은 조회 때 바꾼다. 예문은 테스트용 합성 문장이다. */
class RecapRepeatBudgetTest {
    private val replacements = RecapReplacements(
        "올해 한마디는 산타 장부에 따로 적어 둠.", "선물 싣고 썰매 출발함.", "썰매 좌석 확정임.", "썰매 승객",
        listOf(RecapEvidenceReplacement(RecapCardKind.CUT, "명장면상", "이 장면은 산타 장부에 따로 남겨 둠. 내년에 다시 봄.")),
    )
    private val budget = RecapRepeatBudget(listOf(HABIT_WORD), replacements)

    @Test
    fun `대표 입버릇이 여러 장에 나오면 기록 카드와 근거 카드만 남기고 뒤쪽 작가 글을 대체 글로 바꾼다`() {
        val deck = budget.applyTo(deckWithHabitEverywhere())

        assertEquals(RecapRepeatBudget.MAX_CARDS, deck.count { card -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, HABIT_WORD) } })
        val persona = deck.filterIsInstance<RecapPersonaCard>().single()
        val conclusion = deck.filterIsInstance<RecapConclusionCard>().single()
        assertEquals("썰매 승객", persona.title)
        assertEquals(persona.title, conclusion.title, "칭호는 캐릭터·결론 카드에서 함께 바뀐다")
        assertEquals("썰매 좌석 확정임.", deck.filterIsInstance<RecapVerdictCard>().single().verdictLine)
        assertEquals("선물 싣고 썰매 출발함.", conclusion.finalLine)
        assertFalse(RecapRepeatBudget.mentionsWord(persona.personaLine.orEmpty(), HABIT_WORD), persona.personaLine)
        assertNull(persona.heroQuote)
        assertNull(persona.heroChipText, "16차 리뷰 M7: 대표 말풍선을 지워도 남으면 대표 칩을 따로 지운다")
        assertNull(conclusion.heroQuote)
        assertEquals(deck.map(RecapCard::kind), deckWithHabitEverywhere().map(RecapCard::kind), "카드 순서와 종류는 그대로다")
    }

    @Test
    fun `대표 입버릇이 두 장 안이면 아무것도 바꾸지 않는다`() {
        val deck = listOf(habitCard(), verdictCard("판 깔고 곱창 예약함."), conclusionCard("곱창소집러", "곱창 하나로 따낸 3등.", "곱창 장면은 산타가 저장함.", null))

        assertEquals(deck, budget.applyTo(deck))
    }

    @Test
    fun `근거 칩이 기록 카드의 같은 입버릇 횟수를 되풀이하면 칩 이름에 칩 비교 문구를 붙여 칩 자리에 올린다`() {
        val deck = budget.applyTo(listOf(habitCard(), evidenceCard("'빨리' 41번", "방 평균의 7배")))

        val cut = deck.filterIsInstance<RecapEvidenceCard>().single()
        assertEquals("'빨리' 방 평균의 7배", cut.chipText, "16차 리뷰 L9: 무엇의 비교인지 칩 이름을 주어로 붙인다")
        assertNull(cut.chipNote)
    }

    @Test
    fun `16차 리뷰 H1 - 1대1의 상대 비교 문구는 칩 자리에 올리지 않고 공유 스냅숏에서도 칩 글자의 상대 비교를 뺀다`() {
        val deck = budget.applyTo(listOf(habitCard(), evidenceCard("'빨리' 41번", "상대의 2배")))
        val cut = deck.filterIsInstance<RecapEvidenceCard>().single()
        assertEquals("'빨리' 41번", cut.chipText)
        assertEquals("상대의 2배", cut.chipNote, "본인 화면에는 그대로 둔다")

        val pairDeck = RecapCards(deck.mapIndexed { index, card -> card.at(index) }, pair = true)
        val shared = pairDeck.toDeckCards(RecapTopResult(3, null, 10L, false), "73.00").convertEach { card -> card }
        val sharedCut = shared.single { card -> card.kind == RecapDeckKind.CUT }
        assertNull(sharedCut.chipNote)
        val defended = RecapPartnerNotes.publicOf(RecapDeckCard(0, RecapDeckKind.CUT, "73.00", chipText = "'빨리' 상대의 2배", personaLine = "상대는 0번인 사람."))
        assertFalse("상대" in defended.chipText.orEmpty(), defended.chipText)
        assertFalse("상대" in defended.personaLine.orEmpty(), defended.personaLine)
    }

    @Test
    fun `지표 이름을 그대로 말한 마지막 한 줄과 칭호는 덱 장수와 상관없이 대체 글로 바꾸고 문장에 자연스러운 이름은 둔다`() {
        val deck = RecapRepeatBudget(emptyList(), replacements).applyTo(listOf(conclusionCard("낮은ㅋ밀도왕", "참가자 4명 중 4등, 산타 기록엔 ㅋ 밀도.", "답장 간격만 길었던 한 해.", null)))

        val conclusion = deck.filterIsInstance<RecapConclusionCard>().single()
        assertEquals("썰매 승객", conclusion.title)
        assertEquals("선물 싣고 썰매 출발함.", conclusion.finalLine)
        assertEquals("답장 간격만 길었던 한 해.", conclusion.santaMemo, "16차 리뷰 M6: '답장 간격'은 문장에서 받는다")
    }

    @Test
    fun `16차 리뷰 M2 - 건강·돈 사정을 말한 근거 한 줄과 말풍선은 조회 때 대체 문구로 바꾼다`() {
        val sick = evidenceCard("'빨리' 41번", null).copy(quote = "비염 도져서 못 감", line = "비염 나았다는 답이 옴. 산타도 안심함.")
        val cut = RecapRepeatBudget(emptyList(), replacements).applyTo(listOf(sick)).single() as RecapEvidenceCard

        assertNull(cut.quote)
        assertEquals("이 장면은 산타 장부에 따로 남겨 둠. 내년에 다시 봄.", cut.line)
        val fine = evidenceCard("'빨리' 41번", null).copy(line = "배 아파 죽겠다며 ㅋㅋ만 침. 산타도 웃음.")
        assertEquals(fine, RecapRepeatBudget(emptyList(), replacements).applyTo(listOf(fine)).single(), "웃음이 붙은 '배 아파'는 농담이다")
    }

    @Test
    fun `16차 리뷰 M7 - 세 글자까지의 대표 말은 따옴표로 들었거나 앞뒤가 한글이 아닐 때만 센다`() {
        assertTrue(RecapRepeatBudget.mentionsWord("산타도 '왜' 옮음", "왜"))
        assertFalse(RecapRepeatBudget.mentionsWord("왜냐면 곱창이니까", "왜"))
        assertTrue(RecapRepeatBudget.mentionsWord("빨리 오라며 판부터 깖", "빨리"))
        assertFalse(RecapRepeatBudget.mentionsWord("빨리빨리상 수상", "빨리"))
        assertFalse(RecapRepeatBudget.mentionsWord("괜찮아 한마디로 끝냄", "괜찮"))
        assertTrue(RecapRepeatBudget.mentionsWord("내년엔 일본 ㄱ?", "ㄱ?"))
        assertTrue(RecapRepeatBudget.mentionsWord("산타 기록엔 ㅋ밀도.", "ㅋ 밀도"), "한글이 아닌 말은 띄어쓰기를 빼고 견준다")
    }

    @Test
    fun `캐릭터 한 줄이 비면 입버릇 하나와 특징 하나만 엮은 30자 안의 서버 한 줄을 쓴다`() {
        val line = RecapPersonaCard.fallbackLineOf(listOf("최고 8연타", "평균 20.2자"), "선 안 넘는 애", listOf("ㄱ?"))
        assertTrue("'ㄱ?'" in line && "평균 20.2자" !in line, "17차: 특징 둘을 늘어놓지 않는다: $line")
        assertTrue(line.length <= RecapPersonaCard.MAX_LINE_LENGTH, line)
        val single = RecapPersonaCard.fallbackLineOf(listOf("ㅋㅎ 3개", "최고 4연타"), "선 안 넘는 애")
        assertTrue("ㅋㅎ 3개" in single && "최고 4연타" !in single, single)
        assertEquals("올해 '선 안 넘는 애' 쪽으로 산타 장부에 적힘.", RecapPersonaCard.fallbackLineOf(emptyList(), "선 안 넘는 애"))
        val lines = listOf(listOf("밤 11시 출몰"), listOf("ㅋㅎ 4,210개"), listOf("평균 11자"), listOf("주말 41%"))
            .map { traits -> RecapPersonaCard.fallbackLineOf(traits, "선 안 넘는 애", listOf("ㄱㄱ")) }
        assertTrue(lines.all { found -> found.length <= RecapPersonaCard.MAX_LINE_LENGTH }, lines.toString())
        assertTrue(lines.map { found -> found.take(TAIL) }.distinct().size > 1, lines.toString())
        assertTrue(RecapPersonaCard.fallbackLineOf(emptyList(), "아주아주아주아주아주아주 긴 유형 이름이라서 넘침").length <= RecapPersonaCard.MAX_LINE_LENGTH)
    }

    private fun deckWithHabitEverywhere(): List<RecapCard> = listOf(
        habitCard(),
        evidenceCard("'빨리' 41번", null).copy(line = "빨리 오라며 판부터 깖. 결국 본인이 예약함."),
        RecapPersonaCard(
            0, "올해의 단톡 캐릭터", "'빨리' 소집러", "빨리 소리로 방을 깨우는 사람.", listOf("밤 9시 출몰"), "GIFT_WRAPPER", "선 안 넘는 애", null, "빨리 와 곱창 식음", "빨리 지수 1위",
        ),
        verdictCard("빨리 하나로 썰매 좌석 잡음."),
        conclusionCard("'빨리' 소집러", "빨리 하나로 따낸 3등.", "빨리 장면은 산타가 따로 저장함.", "빨리 와 곱창 식음"),
    )

    private fun habitCard(): RecapStatCard =
        RecapStatCard(0, "HABIT", "phrase_ppalli", "올해 제일 많이 친 입버릇은…", "'빨리' 41번", "2위랑 격차가 꽤 남", null, null, "'빨리' 없으면 문장이 안 끝남", null, "FLIP")

    private fun evidenceCard(chip: String, note: String?): RecapEvidenceCard =
        RecapEvidenceCard(0, RecapCardKind.CUT, 1, "빨리 와 곱창 식음", chip, note, "곱창독촉상", "곱창 식는다고 독촉함. 정작 본인이 제일 늦음.", null, "산타 픽 · 명장면 부문")

    private fun verdictCard(line: String): RecapVerdictCard = RecapVerdictCard.of(GiftVerdict(GIFT), line, null)

    private fun conclusionCard(title: String, finalLine: String, memo: String, heroQuote: String?): RecapConclusionCard = RecapConclusionCard(
        0, "착한 아이", true, "썰매 탑승 완료", "GIFT_DEPARTED", "썰매탑승", 1, title, "GIFT_WRAPPER", "선 안 넘는 애", null, heroQuote, null, finalLine, memo, "+8.00",
        "이 방에 착한 아이 또 있음?", RecapHighlightResults.EMPTY,
    )

    companion object {
        private const val HABIT_WORD = "빨리"
        private const val GIFT = 7_300
        private const val TAIL = 6
    }
}
