package com.santacut.domain.roast.service

import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.roast.model.RecapStatCopy
import com.santacut.domain.roast.model.StatCardHints
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.client.ScriptedChatModel
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.springframework.ai.chat.client.ChatClient
import java.time.Clock
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 작가 입력의 기록 카드 사실(stat_cards, 작가 프롬프트 19판)을 RoastService가 조회 때와 같은 규칙으로 만드는지. 실제 문구(recap/stats.json)와 합성 집계를 쓴다.
 */
class RoastServiceStatCardsTest {
    private fun serviceOf(copy: RecapStatCopy): RoastService {
        val properties = RoastModelProperties()
        return RoastService(
            mock(RoastRepository::class.java), RoastClient(ChatClient.builder(ScriptedChatModel(emptyList())), properties), TestRoasts.catalog, TestRoasts.dossier,
            TestRoasts.mapper, properties, Clock.systemUTC(), copy,
        )
    }

    @Test
    fun `조서 집계로 숫자 카드와 기록 카드 사실을 모두 싣고 둘이 나눈 대화면 갠톡이라 쓴다`() {
        val service = serviceOf(TestRecapStats.copy)
        val hints = service.statCardsOf(TestRecapStats.heavy, SEED, false).toList()
        val expected = TestRecapStats.builderOf(TestRecapStats.heavy).cards(false, SEED, Int.MAX_VALUE).toList().map { stat -> stat.metricKey }
        assertEquals(listOf("message_count") + expected, hints.map { hint -> hint.metricKey })
        assertEquals("3,412개", hints.first().bigValue)
        assertTrue(hints.first().detail.orEmpty().contains("갠톡"), hints.first().toString())
        assertTrue(service.statCardsOf(null, SEED, true).isEmpty())
    }

    @Test
    fun `기록 카드를 만들다 실패하면 리캡을 막지 않고 기록 카드 사실 없이 쓴다`() {
        val broken = mock(RecapStatCopy::class.java)
        assertEquals(StatCardHints.EMPTY.toList(), serviceOf(broken).statCardsOf(TestRecapStats.heavy, SEED, true).toList())
    }

    companion object {
        private const val SEED = 7
    }
}
