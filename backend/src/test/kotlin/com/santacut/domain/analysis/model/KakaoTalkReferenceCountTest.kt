package com.santacut.domain.analysis.model

import com.santacut.domain.global.model.SeoulTime
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 이슈 #226: 서버 파일 메시지 수가 기준 셈(scripts/auto-fix/verify-report-counts.py)보다 1개 적었다. 기준 셈이 세는 줄을 서버도 세는지 경계 입력마다 본다.
 * 기댓값은 같은 입력을 기준 셈에 넣어 낸 메시지 수다(줄 정규식 `^(\d{4})\. … ([^:]+?) : (.*)$`, 이어진 줄은 앞 본문, 물음표는 여러 줄 본문 전체).
 */
class KakaoTalkReferenceCountTest {
    @Test
    fun `본문이 빈 메시지도 말풍선으로 센다`() {
        assertEquals(3, fileCountOf("${PREFIX}윤현식 : 시작\n${PREFIX}평친성필 : \n${PREFIX}윤현식 : 끝"))
    }

    @Test
    fun `본문이 공백뿐인 메시지도 말풍선으로 센다`() {
        assertEquals(3, fileCountOf("${PREFIX}윤현식 : 시작\n${PREFIX}평친성필 :    \n${PREFIX}윤현식 : 끝"))
    }

    @Test
    fun `쌍점 뒤 공백까지 없는 줄은 기준 셈처럼 메시지로 세지 않는다`() {
        assertEquals(2, fileCountOf("${PREFIX}윤현식 : 시작\n${PREFIX}평친성필 :\n${PREFIX}윤현식 : 끝"))
    }

    @Test
    fun `BOM과 파일 머리 바로 뒤 첫 메시지를 센다`() {
        val bytes = ("﻿윤현식 님과 카카오톡 대화\n저장한 날짜 : 2026. 12. 7. 오후 2:40\n\n2026년 3월 16일 월요일\n${PREFIX}윤현식 : 첫 말").toByteArray()
        val messages = RawChatFile(DataSource.KAKAO, bytes).readMessages { error("인스타그램이 아니다") }

        assertEquals(1, messages.eventsFor(SELF).size())
    }

    @Test
    fun `본문이 날짜 줄이나 시스템 줄처럼 보여도 메시지 하나이고 이어진 날짜 구분선은 세지 않는다`() {
        val text = "${PREFIX}윤현식 : 2026년 3월 16일 월요일\n2026년 3월 17일 화요일\n${PREFIX}윤현식 : 2026. 3. 16. 오후 1:56, 시스템 같은 본문"
        assertEquals(2, fileCountOf(text))
    }

    @Test
    fun `이름 끝에 공백이 있어도 센다`() {
        assertEquals(2, fileCountOf("${PREFIX}윤현식  : 본문\n${PREFIX}윤현식 : 두번째"))
    }

    @Test
    fun `CRLF와 CR 줄바꿈, 줄바꿈 없는 마지막 줄을 모두 센다`() {
        assertEquals(3, fileCountOf("${PREFIX}윤현식 : 하나\r\n${PREFIX}윤현식 : 둘\r${PREFIX}윤현식 : 셋"))
    }

    @Test
    fun `같은 시각 같은 본문 메시지는 합치지 않고 따로 센다`() {
        assertEquals(2, fileCountOf("${PREFIX}윤현식 : ㄱㄱ\n${PREFIX}윤현식 : ㄱㄱ"))
    }

    @Test
    fun `본문에 U+2028 줄 구분자가 든 메시지도 버리지 않고 센다`() {
        val events = eventsOf("${PREFIX}윤현식 : 하나 둘?\n${PREFIX}윤현식 : 셋")

        assertEquals(2, events.size)
        assertTrue(events.first().toScoringMessage(SeoulTime.ZONE).asksQuestion())
    }

    @Test
    fun `2,000자 뒤에만 있는 물음표도 물음표 말풍선으로 남긴다`() {
        val event = eventsOf("${PREFIX}윤현식 : " + "가".repeat(LONG_BODY) + "?").single()

        assertEquals(AnalysisEvent.MAX_TEXT_LENGTH, event.text.length)
        assertEquals(true, event.hiddenQuestion)
        assertTrue(event.toScoringMessage(SeoulTime.ZONE).asksQuestion())
    }

    @Test
    fun `기준 셈이 앞 본문으로 잇는 시스템 꼴 줄의 물음표도 앞 말풍선의 물음표로 센다`() {
        val events = eventsOf("${PREFIX}윤현식 : 갈래\n${PREFIX}뭐해?\n${PREFIX}윤현식 : 셋")

        assertEquals(2, events.size)
        assertEquals("갈래", events.first().text)
        assertTrue(events.first().toScoringMessage(SeoulTime.ZONE).asksQuestion())
        assertFalse(events.last().toScoringMessage(SeoulTime.ZONE).asksQuestion())
    }

    @Test
    fun `물음표가 남긴 본문에 그대로 있으면 따로 표시하지 않아 저장 형식이 바뀌지 않는다`() {
        assertEquals(null, eventsOf("${PREFIX}윤현식 : 갈래?").single().hiddenQuestion)
    }

    private fun eventsOf(text: String): List<AnalysisEvent> = KakaoTalkLines.from(text).toMessages().eventsFor(SELF).toList()

    private fun fileCountOf(text: String): Int = KakaoTalkLines.from(text).toMessages().eventsFor(SELF).size()

    companion object {
        private const val SELF = "윤현식"
        private const val PREFIX = "2026. 3. 16. 오후 1:56, "
        private const val LONG_BODY = 2100
    }
}
