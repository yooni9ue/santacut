package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import com.santacut.domain.dossier.model.DossierMetric
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 이슈 #232: 입버릇 기록에 첫 ㄱㄱ의 날짜·시간만 있고 그 말이 없었고, 물음표는 비율만 있어 개수를 대조할 수 없었다. 대화는 이 테스트를 위해 지은 문장이다.
 */
class PhraseFirstQuotesTest {
    private val brief: RoastBrief by lazy { TestRoasts.brief(MESSAGES) }

    @Test
    fun `입버릇마다 처음 쓴 때 보낸 본인 말풍선 표시를 찾는다`() {
        assertEquals("4월첫재쭈 ㄱㄱㅍ", brief.phraseFirsts.of("ㄱㄱ"))
        assertNull(brief.phraseFirsts.of("없는 말"))
    }

    @Test
    fun `처음 쓴 때 보낸 줄이 없으면 빼고 그 분의 다른 줄에 말이 없으면 그 분의 첫 표시를 쓴다`() {
        val quotes = LineQuotes(listOf(LineQuote(1, "점심 뭐 먹지", FIRST), LineQuote(2, "ㄱㄱ 바로 출발", FIRST)))

        assertEquals("ㄱㄱ 바로 출발", quotes.firstAt("ㄱㄱ", FIRST.plusSeconds(SECONDS)))
        assertEquals("점심 뭐 먹지", quotes.firstAt("ㅇㅋ", FIRST))
        assertNull(quotes.firstAt("ㄱㄱ", FIRST.plusDays(1)))
    }

    @Test
    fun `물음표 비율 칩과 기록 값은 센 개수를 함께 찍는다`() {
        val stats = TestDossiers.tally(MESSAGES, TestRoasts.dossier).stats
        val reading = assertNotNull(TestRoasts.dossier.metrics.readings(stats).find(DossierMetric.QUESTION_RATIO.key))

        assertEquals("2개 · 2.0%", reading.formattedValue())
        assertTrue(reading.chipValue().startsWith("2개 · "))
    }

    companion object {
        private const val PARTNER = "상대1"
        private const val SECONDS = 30L
        private const val FILLER_COUNT = 95
        private const val MINUTES = 60
        private val FIRST: LocalDateTime = LocalDateTime.of(2026, 3, 16, 13, 56)

        private fun at(month: Int, day: Int, minute: Int, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
            ScoringMessage(LocalDateTime.of(2026, month, day, 13, minute), text, speaker)

        private val MESSAGES = listOf(
            at(3, 16, 50, "4월 언제 감", PARTNER),
            at(3, 16, 56, "4월첫재쭈 ㄱㄱㅍ"),
            at(3, 16, 57, "ㅇㅋ", PARTNER),
            at(3, 20, 1, "ㄱㄱ 오늘 저녁?"),
            at(3, 20, 2, "어디서 볼까?"),
            at(3, 20, 3, "아무 데나 좋아"),
            at(3, 21, 4, "ㄱㄱ 다음 주도 ㄱㄱ"),
        ) + FILLER

        /** 물음표 비율 지표는 본인 말풍선 100개부터 읽는다. 물음표 없는 본인 말 95개로 채워 모두 100개다. */
        private val FILLER: List<ScoringMessage>
            get() = (1..FILLER_COUNT).map { order -> at(5, 1 + order / MINUTES, order % MINUTES, "오늘 기록 $order") }
    }
}
