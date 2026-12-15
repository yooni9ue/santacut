package com.santacut.domain.share.model

import com.santacut.TestDossiers
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 남이 보는 공개 결과 응답에 싣는 카드([RecapDeckCard.forPublic])와 21판 심판 덱 구조 값의 저장. */
class RecapDeckCardPublicTest {
    private val mapper = TestDossiers.mapper

    @Test
    fun `공개 카드는 정확한 도착 시각을 빼고 분까지 찍힌 도착 표시는 날짜만 남긴다`() {
        val card = RecapDeckCard(0, RecapDeckKind.VERDICT, SCORE, deliveryEta = ETA, deliveryLabel = "12월 25일 새벽 2:24", details = listOf("남는 줄"))

        val shown = card.forPublic()

        assertNull(shown.deliveryEta)
        assertEquals("12월 25일", shown.deliveryLabel)
        assertEquals(listOf("남는 줄"), shown.details)
    }

    @Test
    fun `도착 표시 전에 저장한 판정 카드는 도착 예정 시각의 서울 날짜만 싣는다`() {
        val card = RecapDeckCard(0, RecapDeckKind.VERDICT, SCORE, deliveryEta = ETA)

        assertEquals("12월 25일", card.forPublic().deliveryLabel)
    }

    @Test
    fun `날짜를 찾지 못한 도착 표시는 싣지 않는다`() {
        val card = RecapDeckCard(0, RecapDeckKind.CONCLUSION, SCORE, deliveryLabel = "새벽 2:24")

        assertNull(card.forPublic().deliveryLabel)
    }

    @Test
    fun `도착 표시를 표시 줄로 품은 선고·요약 카드는 공개 카드에서 표시 줄을 뺀다`() {
        listOf(RecapDeckKind.GIFT_SENTENCE, RecapDeckKind.SHARE_SUMMARY).forEach { kind ->
            val card = RecapDeckCard(0, kind, SCORE, deliveryLabel = "12월 25일 새벽 2:24", details = listOf("12월 25일 새벽 2:24"))

            val shown = card.forPublic()

            assertNull(shown.details)
            assertEquals("12월 25일", shown.deliveryLabel)
        }
    }

    @Test
    fun `21판 심판 덱 구조 값은 저장한 JSON에서 같은 값으로 다시 읽는다`() {
        val deck = RecapDeck.of("GIFT", RecapDeckCards(listOf(BREAKDOWN, GROUP)))

        val read = RecapDeck.from(mapper.readTree(mapper.writeValueAsString(deck)), mapper)

        assertEquals(deck, read)
    }

    companion object {
        private const val SCORE = "70.63"
        private const val ETA = "2026-12-24T17:24:00Z"
        private val BREAKDOWN = RecapDeckCard(
            0, RecapDeckKind.SCORE_BREAKDOWN, SCORE, items = listOf(RecapDeckScoreItem("공감", BigDecimal("82.5"), 30, BigDecimal("24.75"))),
            excluded = listOf(RecapDeckScoreExcluded("협력", "근거가 모자라 뺌")), weightSum = 80, formula = "(공감 82.50×30) ÷ 30 = 82.50",
        )
        private val GROUP = RecapDeckCard(
            1, RecapDeckKind.GROUP_TABLE, SCORE, rows = listOf(RecapDeckGroupRow("본인", "착한 아이", SCORE, "총대 메는 애", true)), basis = "근거",
            lines = listOf(RecapDeckSceneLine("본인", "ㅋㅋ", "2026-03-01 12:00")), months = listOf(RecapDeckMonthCount(1, 3)), hours = listOf(RecapDeckHourCount(2, 4)),
            titles = listOf(RecapDeckRoomTitle("수다왕", 1, 3, "120개")),
        )
    }
}
