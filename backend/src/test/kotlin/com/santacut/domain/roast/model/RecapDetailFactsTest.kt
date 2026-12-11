package com.santacut.domain.roast.model

import com.santacut.TestRecapStats
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.VolumeStats
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 이슈 #226: 물음표 보조 사실이 비율에 글 메시지 수를 곱해 82개를 81개로, 비율은 정수로 반올림해 34%로 찍었다. #232부터 개수와 비율을 가운뎃점으로 잇는다. */
class RecapDetailFactsTest {
    @Test
    fun `물음표 사실은 센 말풍선 수와 본인 말풍선 전부로 나눈 소수 첫째 자리 비율을 찍는다`() {
        val stats = TestRecapStats.heavy.copy(
            volume = VolumeStats(SELF_MESSAGES, TEXT_MESSAGES, 2_000, 30, TestRecapStats.heavy.volume.busiestDay, 3),
            style = TestRecapStats.heavy.style.copy(questionRatio = 0.336, questionCount = QUESTIONS),
        )

        val question = RecapDetailFacts.of(stats).single { detail -> detail.fact.metricKey == DossierMetric.QUESTION_RATIO.key }

        assertEquals("물음표 82개 · 33.6%", question.fact.trait)
        assertTrue(question.fact.trait.length <= RecapDetailFacts.MAX_LENGTH)
    }

    companion object {
        private const val SELF_MESSAGES = 244
        private const val TEXT_MESSAGES = 241
        private const val QUESTIONS = 82
    }
}
