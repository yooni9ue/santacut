package com.santacut.domain.share.model

import com.santacut.TestDossiers
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecapDeckTest {
    private val mapper = TestDossiers.mapper

    @Test
    fun `카드 덱은 2판을 붙인 JSON으로 저장하고 판을 확인한 트리에서 같은 값으로 다시 읽는다`() {
        val json = mapper.writeValueAsString(DECK)

        assertTrue(json.startsWith("{\"version\":2,"))
        assertTrue(json.contains("\"bands\":[{"))
        assertEquals(DECK, RecapDeck.from(mapper.readTree(json), mapper))
    }

    @Test
    fun `카드 종류가 쓰지 않는 필드와 농담을 끈 문구는 저장하지 않는다`() {
        val json = mapper.writeValueAsString(DECK)

        assertFalse(json.contains("null"))
        assertFalse(json.contains("Mild", ignoreCase = true))
        assertFalse(json.contains("\"gift\""))
    }

    @Test
    fun `모르는 종류의 카드는 덱을 버리지 않고 그 카드만 건너뛴다`() {
        val json = mapper.writeValueAsString(DECK).replaceFirst("\"kind\":\"CUTLINE\"", "\"kind\":\"FUTURE_KIND\"")

        val read = RecapDeck.from(mapper.readTree(json), mapper)

        assertEquals(DECK.cards.size() - 1, read.cards.size())
    }

    @Test
    fun `리캡 2판 모양 카드(캐릭터, 미니 컷 표를 실은 판정, 요약 칸을 실은 결론)도 같은 값으로 다시 읽고 빈 필드는 저장하지 않는다`() {
        val deck = RecapDeck.of("COAL", RecapDeckCards(listOf(PERSONA, SHAPED_VERDICT, CONCLUSION)))
        val json = mapper.writeValueAsString(deck)

        assertTrue(json.contains("\"traits\":[\"새벽 2시 출몰\",\"최장 23일 연속\"]"), json)
        assertTrue(json.contains("\"highlights\":[{\"label\":\"말풍선\",\"value\":\"3,412개\"}]"), json)
        assertTrue(json.contains("\"bandPosition\":3"), json)
        assertFalse(json.contains("null"))
        assertEquals(deck, RecapDeck.from(mapper.readTree(json), mapper))
    }

    @Test
    fun `도착 예정일은 남이 보는 화면이라 서울 날짜만 표시한다`() {
        assertEquals("2026년 12월 25일", VERDICT.displayDeliveryEta())
        assertEquals(null, VERDICT.copy(deliveryEta = null).displayDeliveryEta())
    }

    companion object {
        private val VERDICT = RecapDeckCard(
            0, RecapDeckKind.VERDICT, "73.73", 3, 50, verdict = "착한 아이", passed = true, grade = "굴뚝에 걸쳐서 통과",
            cutDistance = "+8.73", verdictLine = "판정 한 줄.", deliveryEta = "2026-12-24T15:30:00Z",
        )
        private val PERSONA = RecapDeckCard(
            0, RecapDeckKind.PERSONA, "58.10", 7, null, "참가자 9명 중 7등", kicker = "올해의 단톡 캐릭터", title = "레전드 자칭왕",
            personaLine = "새벽 두 시에 혼자 레전드를 수여하는 사람.", traits = listOf("새벽 2시 출몰", "최장 23일 연속"),
        )
        private val SHAPED_VERDICT = RecapDeckCard(
            1, RecapDeckKind.VERDICT, "58.10", 7, null, "참가자 9명 중 7등", verdict = "내년 유망주", passed = false, grade = "내년 맨 앞줄 대기",
            teaser = "그래서 산타의 올해 판정은…", bandPosition = 3, deliveryNote = "선물은 내년 12월 25일로 예약됨",
            bands = RecapDeckBands(listOf(RecapDeckBand("내년 맨 앞줄 대기", "55~64", true))),
        )
        private val CONCLUSION = RecapDeckCard(
            2, RecapDeckKind.CONCLUSION, "58.10", 7, null, "참가자 9명 중 7등", title = "레전드 자칭왕",
            highlights = RecapDeckHighlights(listOf(RecapDeckHighlight("말풍선", "3,412개"))),
        )
        private val DECK = RecapDeck.of(
            "GIFT",
            RecapDeckCards(
                listOf(
                    VERDICT,
                    RecapDeckCard(
                        1, RecapDeckKind.CUTLINE, "73.73", 3, 50, grade = "굴뚝에 걸쳐서 통과", bandDetail = "바지 걸렸는데 통과",
                        bands = RecapDeckBands(listOf(RecapDeckBand("굴뚝에 걸쳐서 통과", "65~74", true))),
                    ),
                    RecapDeckCard(
                        2, RecapDeckKind.REASON, "73.73", 3, 50, ordinal = 1, quote = "내일 몇 시에 볼까", chipText = "'ㄱ?' 발사 횟수 19번",
                        label = "약속발사상", line = "판은 늘 여기서 열렸다.", dimTag = "협력 +",
                    ),
                ),
            ),
        )
    }
}
