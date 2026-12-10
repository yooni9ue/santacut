package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.analysis.model.ScoreFormula
import com.santacut.domain.analysis.model.ScoreFormulaVersion
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.RoomStats
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 결과 화면 '점수와 지표 기준'(2026-12-10 오너 보고: 비교 집단과 점수 공식을 밝히지 않았다). */
class RecapDefinitionsTest {
    private val respectMissing = ScoreFormula(
        ScoreFormulaVersion.EXCLUDE_LOW_CONFIDENCE, 7800, 7225, LowConfidenceDimensions(listOf(ScoreDimension.RESPECTFUL_COMMUNICATION)),
    )
    private val group = RoomStats(1_200, 6, 2, 900, RoomBuckets(1_000, 100, 200, 300, 400), activeOthers = 4)

    @Test
    fun `가중치와 컷은 산타컷이 정한 값이고 연타는 3분 안에 다른 사람 말 없이 이어진 묶음이라고 밝힌다`() {
        val definitions = textsOf(RecapDefinitions.of(respectMissing, null, null, null))

        assertEquals("공감 30% · 응원 25% · 존중 25% · 협력 20%. 가중치는 산타컷이 정한 값이에요. 실제 사람들을 재서 정한 값이 아니에요.", definitions["weights"])
        assertTrue(definitions.getValue("cut_line").startsWith("65점 컷은 산타컷이 정한 선물 기준선이에요."))
        assertTrue(definitions.getValue("burst").contains("다른 사람 말이 끼지 않고, 앞 말풍선과 3분 안에"))
        assertTrue(definitions.getValue("delivery").startsWith("실제 선물은 배송되지 않아요."))
    }

    @Test
    fun `근거 부족 항목을 뺀 총점은 뺀 항목과 바꾸기 전후 점수를 밝힌다`() {
        val text = textsOf(RecapDefinitions.of(respectMissing, null, null, null)).getValue("score_formula")

        assertTrue(text.startsWith("근거 부족으로 총점에서 뺀 항목: 존중."), text)
        assertTrue(text.contains("바꾸기 전 공식(네 항목 모두 합산)이면 72.25점, 지금 공식은 78.00점이에요."), text)
    }

    @Test
    fun `예전 공식 결과는 다시 계산하지 않았다고 밝히고 뺀 항목이 없으면 바꾸기 전과 같다고 말한다`() {
        val legacy = ScoreFormula(ScoreFormulaVersion.ALL_DIMENSIONS, 7000, null, LowConfidenceDimensions.NONE)
        val complete = ScoreFormula(ScoreFormulaVersion.EXCLUDE_LOW_CONFIDENCE, 7600, 7600, LowConfidenceDimensions.NONE)

        assertTrue(textsOf(RecapDefinitions.of(legacy, null, null, null)).getValue("score_formula").contains("다시 계산하지 않아요"))
        assertTrue(textsOf(RecapDefinitions.of(complete, null, null, null)).getValue("score_formula").contains("바꾸기 전 공식과 같은 76.00점"))
    }

    @Test
    fun `방 평균과 방 순위, 산타컷 순위는 모집단과 사람 수를 밝히고 근거가 없으면 뺀다`() {
        val definitions = textsOf(RecapDefinitions.of(respectMissing, group, 1_234L, Instant.parse("2026-12-10T06:30:00Z")))

        assertTrue(definitions.getValue("room_average").startsWith("'나를 뺀 4명 평균'은 분석 기간에 말풍선을 10개 이상 보낸 다른 참여자 4명의 한 사람 평균이에요."))
        assertTrue(definitions.getValue("room_average").contains("나를 뺀 5명의 말풍선을 합친 비율"))
        assertEquals("'이 방 참여자 6명 중 2위'는 분석 기간에 이 방에서 한 번이라도 말한 6명 사이에서 말풍선 수로 매긴 순위예요.", definitions["room_rank"])
        assertTrue(definitions.getValue("service_rank").contains("12월 10일 15:30 기준 산타컷에서 점수를 받은 참가자 1,234명 사이의 총점 순위"))
        val bare = textsOf(RecapDefinitions.of(respectMissing, null, null, null))
        assertNull(bare["room_average"])
        assertNull(bare["room_rank"])
        assertNull(bare["service_rank"])
    }

    @Test
    fun `메시지 수·입버릇 횟수·물음표 비율을 세는 규칙을 밝힌다`() {
        val definitions = textsOf(RecapDefinitions.of(respectMissing, null, null, null))

        assertTrue(definitions.getValue("message_count").contains("사진·동영상·이모티콘·삭제된 메시지도"))
        assertTrue(definitions.getValue("phrase_count").contains("'ㅇㅋㅇㅋ'는 'ㅇㅋ' 2번으로 세고 'ㅇㅋㅇㅋ'로도 따로 1번 세요."))
        assertTrue(definitions.getValue("question_ratio").contains("물음표(? 또는 ？)가 하나라도 든 내 말풍선 수를 분석 기간 내 말풍선 전부(사진·이모티콘 포함)로 나눈 값"))
        assertTrue(definitions.getValue("question_ratio").contains("백분율은 소수 둘째 자리에서 반올림해 소수 첫째 자리까지 써요(예: 82개 ÷ 244개 = 33.6%)"))
    }

    private fun textsOf(definitions: RecapDefinitions): Map<String, String> = definitions.toList().associate { definition -> definition.key to definition.text }
}
