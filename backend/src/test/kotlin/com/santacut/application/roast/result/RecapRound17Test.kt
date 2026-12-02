package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.roast.model.DeckFacts
import com.santacut.domain.roast.model.DirectionWord
import com.santacut.domain.roast.model.RecapStyleRule
import com.santacut.domain.roast.model.RoastBrief
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 17차: 덱 값 없는 서버 고정 문장, 사실 되풀이, 적은 쪽 칩 문구, 방향 말 표, 동사 '와' 칩. 예문은 테스트용 합성 문장이다. */
class RecapRound17Test {
    private val replacements = RecapReplacements(
        null, null, null, null,
        genericTexts = setOf(GENERIC_VERDICT, GENERIC_FINAL, GENERIC_MEMO, GENERIC_TITLE),
        genericTemplates = listOf("{phrase} 말풍선으로 산타 서류가 완성됨. 변명 칸은 비어 있음."),
    )

    @Test
    fun `덱 값 없는 고정 판정·마지막 한 줄·칭호는 이 덱의 사실 문장으로 바꾸고 고정 한마디는 뺀다`() {
        val deck = RecapPlainLines(replacements, SEED).applyTo(genericDeck())

        val verdict = deck.filterIsInstance<RecapVerdictCard>().single().verdictLine
        val conclusion = deck.filterIsInstance<RecapConclusionCard>().single()
        val persona = deck.filterIsInstance<RecapPersonaCard>().single()
        listOf(verdict, conclusion.finalLine, conclusion.title).forEach { text ->
            assertFalse(replacements.isGeneric(text), text)
            assertTrue(listOf("'ㄱㄱ'", "'뭐임'", "'노답'", "밤").any(text::contains), "덱 값을 품는다: $text")
        }
        assertNotEquals(verdict, conclusion.finalLine, "18차: 두 자리를 같은 문장으로 바꾸지 않는다")
        assertEquals(conclusion.title, persona.title, "칭호는 캐릭터·결론 카드에서 함께 바뀐다")
        assertTrue(conclusion.title.length <= MAX_TITLE, conclusion.title)
        assertNull(conclusion.santaMemo, "18차: 고정 한마디는 덱 값 문장으로 바꾸지 않고 뺀다")
        assertTrue(DIGIT.containsMatchIn(verdict), "18차: 판정 한 줄은 덱 값 두 개를 엮은 사실 문장이다: $verdict")
        val phrases = listOf("'ㄱㄱ'", "'뭐임'")
        val shown = deck.filterNot { card -> card is RecapPersonaCard }
        phrases.forEach { phrase -> assertTrue(shown.count { card -> RecapCardTexts.of(card).any { text -> phrase in text } } <= RecapFactBudget.MAX_CARDS, "칭호는 캐릭터·결론 두 장을 한 자리로 센다: $phrase") }
    }

    @Test
    fun `덱 시드가 다르면 다른 대체 문장을 고르고 작가 문장은 건드리지 않는다`() {
        val finals = (0 until SEEDS).map { seed -> RecapPlainLines(replacements, seed).applyTo(genericDeck()).filterIsInstance<RecapConclusionCard>().single().finalLine }
        assertTrue(finals.none(replacements::isGeneric), "18차: 시드와 상관없이 덱 값 사실 문장이다: $finals")

        val written = genericDeck().map { card -> if (card is RecapVerdictCard) card.copy(verdictLine = "곱창 예약하고 본인이 늦음.") else card }
        assertEquals("곱창 예약하고 본인이 늦음.", RecapPlainLines(replacements, SEED).applyTo(written).filterIsInstance<RecapVerdictCard>().single().verdictLine)
    }

    @Test
    fun `입버릇 자리만 채운 고정 근거 한 줄은 다른 틀로 바꾸지 않고 뺀다`() {
        val cut = evidence("새해 말풍선으로 산타 서류가 완성됨. 변명 칸은 비어 있음.", "'뭐임' 38번", RecapCardKind.CUT)

        val line = (RecapPlainLines(replacements, SEED).applyTo(listOf(cut)).single() as RecapEvidenceCard).line

        assertNull(line, "18차: \"'뭐임' 나올 때마다 밑줄\" 같은 서버 틀이 여러 덱에 찍혔다")
    }

    @Test
    fun `한 사실이 보조 사실·특징·요약 칸에 세 장 넘게 나오면 덱 뒤쪽 보조 사실부터 덜어 낸다`() {
        val deck = listOf(
            stat("TIME", "peak_hour", "밤 10시", listOf("피크 달 11월 · 16개", "주말 18%")),
            stat("DAYS", "busiest_day_multiple", "하루 11개", listOf("피크 달 11월 · 16개", "출석 130일")),
            stat("STYLE", "avg_length", "20.2자", listOf("피크 달 11월 · 16개", "최고 8연타")),
            persona(listOf("평균 20.2자", "최고 8연타")),
            conclusion().copy(highlights = RecapHighlightResults(listOf(RecapHighlightResult("평균", "20.2자"), RecapHighlightResult("말풍선", "569개")))),
        )

        val trimmed = RecapFactBudget.applyTo(deck)

        listOf("16개", "20.2자", "8연타").forEach { token ->
            assertTrue(trimmed.count { card -> RecapCardTexts.of(card).any { text -> token in text } } <= RecapFactBudget.MAX_CARDS, token)
        }
        assertEquals("밤 10시", (trimmed.first() as RecapStatCard).bigValue, "큰 값은 덜어 내지 않는다")
        assertEquals(deck.map(RecapCard::kind), trimmed.map(RecapCard::kind))
    }

    @Test
    fun `깎인 말 칩과 1대1 덱의 근거 칩은 보통보다 적다는 비교 문구를 싣지 않는다`() {
        val budget = RecapRepeatBudget(emptyList(), replacements)
        val cut = evidence("ㅋ 없이 넘김. 산타도 정색함.", "ㅋ 밀도 3개에 1번", RecapCardKind.CUT).copy(quote = "새해 첫 출근이다ㅋ", chipNote = "보통 사람의 2분의 1")
        assertNull((budget.applyTo(listOf(cut)).single() as RecapEvidenceCard).chipNote)

        val reason = cut.copy(kind = RecapCardKind.REASON)
        assertEquals("보통 사람의 2분의 1", (budget.applyTo(listOf(reason)).single() as RecapEvidenceCard).chipNote, "단톡 이유 카드는 그대로다")
        val pair = RecapRepeatBudget(emptyList(), replacements, pair = true)
        assertNull((pair.applyTo(listOf(reason)).single() as RecapEvidenceCard).chipNote, "17차: 상대보다 열 배 웃는 사람에게 '2분의 1'")
    }

    @Test
    fun `방향 말 표는 말 길이·말수·모임 주도·잦음·최다 입버릇 주장을 덱 숫자와 견준다`() {
        val long = DeckFacts(longWriter = true, shortReplyHigh = false)
        assertNotNull(DirectionWord.contradictionOf("짧고 굵게가 철칙", long))
        assertNull(DirectionWord.contradictionOf("짧고 굵게가 철칙", DeckFacts(longWriter = false)))
        assertNotNull(DirectionWord.contradictionOf("말수는 적어도 축하할 땐 확실하게 나서는 사람.", DeckFacts(messageCount = 900, roomMultiple = 3.7)))
        assertNotNull(DirectionWord.contradictionOf("낮 12시에 점심 회의 소집함.", DeckFacts(organizer = false)))
        assertNull(DirectionWord.contradictionOf("낮 12시에 점심 회의 소집함.", DeckFacts(organizer = true)))

        val counts = DeckFacts(phraseCounts = mapOf("고마워" to 4, "노답" to 27, "ㅇㅋ" to 4, "괜찮" to 2))
        assertNotNull(DirectionWord.contradictionOf("뭐임이라 외치면서도 매번 고마움을 먼저 챙기는 사람.", counts))
        assertNull(DirectionWord.contradictionOf("매번 노답이라 외치는 사람.", counts))
        assertNull(DirectionWord.contradictionOf("오늘도 고마움을 챙김.", counts), "'오늘'의 '늘'은 잦음 말이 아니다")
        val ranked = DeckFacts(phraseCounts = mapOf("ㅇㅋ" to 4, "고마워" to 4, "괜찮" to 2))
        assertNotNull(DirectionWord.contradictionOf("'괜찮' 아껴 쳤는데 그게 최다 입버릇임.", ranked))
        assertNull(DirectionWord.contradictionOf("'ㅇㅋ'가 최다 입버릇임.", ranked), "공동 1위는 맞는 말이다")
    }

    @Test
    fun `한 음절 입버릇이 다른 낱말 뒤 문장 끝에만 나오면 용언이라 그 칩의 장면이 아니다`() {
        assertTrue(RoastBrief.isTrailingVerb("와", "엑셀 표 만들어 와"))
        assertTrue(RoastBrief.isTrailingVerb("와", "내일 커피 사 와!"))
        assertFalse(RoastBrief.isTrailingVerb("와", "와 이걸 혼자 다 했어?"))
        assertFalse(RoastBrief.isTrailingVerb("빨리", "빨리 와"))
    }

    @Test
    fun `두 번째 스타일 카드는 첫 카드와 같은 길이 계열을 고르지 않는다`() {
        val family = RecapStyleRule.familyKeysOf("longest_message_length")
        assertTrue("avg_length" in family && "short_ratio" in family, family.toString())
        assertEquals(setOf("unknown_metric"), RecapStyleRule.familyKeysOf("unknown_metric"))
        assertNotEquals(family, RecapStyleRule.familyKeysOf("burst_max"))
    }

    private fun genericDeck(): List<RecapCard> = listOf(
        RecapStatCard(0, "TIME", "peak_hour", "올해 제일 바빴던 시간대는…", "밤 10시", "하루 마감은 밤에", null, null, "밤 10시 출근 도장", null, "SLOT"),
        RecapStatCard(
            0, "HABIT", "phrase_gogo", "올해 제일 많이 친 입버릇은…", "'ㄱㄱ' 41번", "2위랑 격차가 남", null, null, "'ㄱㄱ' 없으면 출발 안 함", null, "FLIP",
            ranking = listOf("'ㄱㄱ' 41번", "'뭐임' 23번", "'노답' 12번"),
        ),
        persona(listOf("출석 130일")).copy(title = GENERIC_TITLE),
        RecapVerdictCard.of(GiftVerdict(GIFT), GENERIC_VERDICT, null),
        conclusion(),
    )

    private fun stat(kind: String, key: String, big: String, details: List<String>): RecapStatCard =
        RecapStatCard(0, kind, key, "올해 기록은…", big, "캡션", null, null, "혼잣말", null, "FLIP", details = details)

    private fun persona(traits: List<String>): RecapPersonaCard =
        RecapPersonaCard(0, "올해의 단톡 캐릭터", "곱창소집러", "곱창 하나로 방을 깨우는 사람.", traits, "GIFT_WRAPPER", "선 안 넘는 애", null, null, null)

    private fun conclusion(): RecapConclusionCard = RecapConclusionCard(
        0, "착한 아이", true, "썰매 탑승 완료", "GIFT_DEPARTED", "썰매탑승", 1, GENERIC_TITLE, "GIFT_WRAPPER", "선 안 넘는 애", null, null, null, GENERIC_FINAL,
        GENERIC_MEMO, "+8.00", "이 방에 착한 아이 또 있음?", RecapHighlightResults.EMPTY,
    )

    private fun evidence(line: String, chip: String, kind: RecapCardKind): RecapEvidenceCard =
        RecapEvidenceCard(0, kind, 1, "새해 첫 출근이다", chip, null, "명장면상", line, null, "산타 픽 · 명장면 부문")

    companion object {
        private const val GENERIC_VERDICT = "썰매 좌석 확정임."
        private const val GENERIC_FINAL = "썰매 짐칸 예약 마쳤음."
        private const val GENERIC_MEMO = "올해 대화 명장면은 산타가 수첩에 따로 적어 뒀음."
        private const val GENERIC_TITLE = "썰매 승객"
        private const val SEED = 7
        private const val SEEDS = 6
        private const val GIFT = 7_300
        private const val MAX_TITLE = 8
        private val DIGIT = Regex("[0-9]")
    }
}
