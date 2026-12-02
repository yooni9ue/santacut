package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 16차: 대표 입버릇은 덱에서 두 장까지만, 근거 칩은 기록 카드에 찍힌 숫자를 되풀이하지 않는다. 예문은 테스트용 합성 문장이다. */
class RecapRepeatBudgetTest {
    private val replacements = RecapReplacements("올해 한마디는 산타 장부에 따로 적어 둠.", "선물 싣고 썰매 출발함.", "썰매 좌석 확정임.", "썰매 승객")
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
        assertNull(conclusion.heroQuote)
        assertEquals(deck.map(RecapCard::kind), deckWithHabitEverywhere().map(RecapCard::kind), "카드 순서와 종류는 그대로다")
    }

    @Test
    fun `대표 입버릇이 두 장 안이면 아무것도 바꾸지 않는다`() {
        val deck = listOf(habitCard(), verdictCard("판 깔고 곱창 예약함."), conclusionCard("곱창소집러", "곱창 하나로 따낸 3등.", "곱창 장면은 산타가 저장함.", null))

        assertEquals(deck, budget.applyTo(deck))
    }

    @Test
    fun `근거 칩이 기록 카드의 같은 입버릇 횟수를 되풀이하면 칩 비교 문구를 칩 자리에 올린다`() {
        val deck = budget.applyTo(listOf(habitCard(), evidenceCard("'빨리' 41번", "방 평균의 7배")))

        val cut = deck.filterIsInstance<RecapEvidenceCard>().single()
        assertEquals("방 평균의 7배", cut.chipText)
        assertNull(cut.chipNote)
    }

    @Test
    fun `지표 이름을 그대로 말한 마지막 한 줄과 칭호는 덱 장수와 상관없이 대체 글로 바꾼다`() {
        val deck = RecapRepeatBudget(emptyList(), replacements).applyTo(listOf(conclusionCard("낮은ㅋ밀도왕", "참가자 4명 중 4등, 산타 기록엔 ㅋ 밀도.", "곱창 장면은 산타가 저장함.", null)))

        val conclusion = deck.filterIsInstance<RecapConclusionCard>().single()
        assertEquals("썰매 승객", conclusion.title)
        assertEquals("선물 싣고 썰매 출발함.", conclusion.finalLine)
        assertEquals("곱창 장면은 산타가 저장함.", conclusion.santaMemo)
    }

    @Test
    fun `한 글자 입버릇은 따옴표로 들었거나 홀로 쓴 것만 센다`() {
        assertTrue(RecapRepeatBudget.mentionsWord("산타도 '왜' 옮음", "왜"))
        assertFalse(RecapRepeatBudget.mentionsWord("왜냐면 곱창이니까", "왜"))
        assertTrue(RecapRepeatBudget.mentionsWord("내년엔 일본 ㄱ?", "ㄱ?"))
        assertTrue(RecapRepeatBudget.mentionsWord("산타 기록엔 ㅋ밀도.", "ㅋ 밀도"), "띄어쓰기를 빼고 견준다")
    }

    @Test
    fun `캐릭터 한 줄이 비면 특징을 엮은 서버 한 줄을 쓴다`() {
        assertEquals("ㅋㅎ 3개에 최고 4연타까지, 숫자로 남긴 한 해.", RecapPersonaCard.fallbackLineOf(listOf("ㅋㅎ 3개", "최고 4연타"), "선 안 넘는 애"))
        assertEquals("올해 '선 안 넘는 애' 쪽으로 산타 장부에 적힘.", RecapPersonaCard.fallbackLineOf(emptyList(), "선 안 넘는 애"))
    }

    private fun deckWithHabitEverywhere(): List<RecapCard> = listOf(
        habitCard(),
        evidenceCard("'빨리' 41번", null).copy(line = "빨리 오라며 판부터 깖. 결국 본인이 예약함."),
        RecapPersonaCard(0, "올해의 단톡 캐릭터", "빨리소집러", "빨리 소리로 방을 깨우는 사람.", listOf("밤 9시 출몰"), "GIFT_WRAPPER", "선 안 넘는 애", null, "빨리 와 곱창 식음", null),
        verdictCard("빨리 하나로 썰매 좌석 잡음."),
        conclusionCard("빨리소집러", "빨리 하나로 따낸 3등.", "빨리 장면은 산타가 따로 저장함.", "빨리 와 곱창 식음"),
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
    }
}
