package com.santacut.domain.analysis.model

import com.santacut.ErrorCodeAssertions.assertErrorCode
import com.santacut.domain.global.exception.ErrorCode
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KakaoTalkLinesTest {
    @ParameterizedTest
    @ValueSource(strings = ["kakao-pc.txt", "kakao-ios.txt", "kakao-android.txt"])
    fun `PC, iOS, Android 내보내기에서 같은 메시지를 읽는다`(fixture: String) {
        val messages = KakaoTalkLines.from(fixtureText(fixture)).toMessages()
        assertEquals(EXPECTED_MESSAGES, messages.toList())
    }

    @Test
    fun `오전 12시는 0시, 오후 12시는 12시로 읽는다`() {
        val text = """
            2026. 11. 14. 오전 12:00, 산타 : 자정
            2026. 11. 14. 오후 12:00, 산타 : 정오
        """.trimIndent()
        val times = KakaoTalkLines.from(text).toMessages().toList().map { it.occurredAt }
        assertEquals(listOf(Instant.parse("2026-11-13T15:00:00Z"), Instant.parse("2026-11-14T03:00:00Z")), times)
    }

    @Test
    fun `첫 메시지 줄의 형식으로 정하고 다른 형식의 줄은 앞 메시지 본문에 잇는다`() {
        val text = """
            --------------- 2026년 11월 14일 토요일 ---------------
            [산타] [오전 9:00] 첫 줄
            2026. 11. 14. 오전 9:01, 루돌프 : 인용한 줄
        """.trimIndent()
        val messages = KakaoTalkLines.from(text).toMessages().toList()
        assertEquals(1, messages.size)
        assertEquals("첫 줄\n2026. 11. 14. 오전 9:01, 루돌프 : 인용한 줄", messages.single().text)
    }

    @Test
    fun `날짜 구분선 전의 PC 메시지 줄과 첫 메시지 전의 줄은 버린다`() {
        val text = """
            [산타] [오전 9:00] 날짜 모름
            --------------- 2026년 11월 14일 토요일 ---------------
            [산타] [오전 9:01] 날짜 있음
        """.trimIndent()
        val messages = KakaoTalkLines.from(text).toMessages().toList()
        assertEquals(listOf("날짜 있음"), messages.map { it.text })
    }

    @Test
    fun `있을 수 없는 날짜인 줄은 메시지로 읽지 않고 시스템 줄처럼 버린다`() {
        val text = """
            2026. 11. 14. 오전 9:00, 산타 : 정상
            2026. 13. 40. 오전 9:00, 산타 : 이상한 날짜
        """.trimIndent()
        val messages = KakaoTalkLines.from(text).toMessages().toList()
        assertEquals(listOf("정상"), messages.map { it.text })
    }

    @ParameterizedTest
    @ValueSource(strings = [ANDROID_PREFIX, IOS_PREFIX])
    fun `모바일 내보내기의 말풍선은 사진·이모티콘·삭제 안내·같은 본문 되풀이까지 한 번씩 세고 시스템 줄과 날짜 줄은 세지 않는다`(prefix: String) {
        val text = MOBILE_VARIANTS.replace("{p}", prefix)
        val messages = KakaoTalkLines.from(text).toMessages().toList()
        val counts = messages.groupingBy { it.speaker }.eachCount()
        assertEquals(mapOf("윤현식" to 7, "평친성필" to 3, "평친 동준 🎄" to 1, "산타:루돌프" to 1), counts)
        assertEquals(12, messages.size)
        assertEquals(listOf("ㄱㄱ", "ㄱㄱ", "사진", "이모티콘", "동영상", "삭제된 메시지입니다.", "비율 3 : 2 어때"), messages.filter { it.speaker == "윤현식" }.map { it.text })
        assertEquals("19일 점심 이후 가능\n18일은?", messages.first { it.speaker == "평친성필" }.text)
    }

    @Test
    fun `Android 내보내기의 24시간 표기 줄도 메시지로 읽는다`() {
        val text = """
            2026년 3월 16일 13:56, 윤현식 : 4월첫재쭈 ㄱㄱㅍ
            2026년 3월 16일 오후 1:57, 평친성필 : ㅇㅋ
        """.trimIndent()
        val times = KakaoTalkLines.from(text).toMessages().toList().map { it.occurredAt }
        assertEquals(listOf(Instant.parse("2026-03-16T04:56:00Z"), Instant.parse("2026-03-16T04:57:00Z")), times)
    }

    @Test
    fun `Android 내보내기도 오전 12시는 0시, 오후 12시는 12시로 읽는다`() {
        val text = """
            2026년 11월 14일 오전 12:00, 산타 : 자정
            2026년 11월 14일 오후 12:00, 산타 : 정오
        """.trimIndent()
        val times = KakaoTalkLines.from(text).toMessages().toList().map { it.occurredAt }
        assertEquals(listOf(Instant.parse("2026-11-13T15:00:00Z"), Instant.parse("2026-11-14T03:00:00Z")), times)
    }

    @Test
    fun `메시지를 하나도 읽지 못하면 UNSUPPORTED_FILE_FORMAT이다`() {
        val lines = KakaoTalkLines.from(fixtureText("not-chat.txt"))
        assertErrorCode(ErrorCode.UNSUPPORTED_FILE_FORMAT) { lines.toMessages() }
    }

    @Test
    fun `줄이 상한보다 많으면 줄바꿈뿐인 파일이어도 읽기 전에 UNSUPPORTED_FILE_FORMAT이다`() {
        val text = "2026. 11. 14. 오전 9:00, 산타 : 시작" + "\n".repeat(KakaoTalkLines.MAX_LINES)
        assertErrorCode(ErrorCode.UNSUPPORTED_FILE_FORMAT) { KakaoTalkLines.from(text) }
    }

    @Test
    fun `이어진 줄이 수만 개여도 본문은 이벤트 본문 상한까지만 모으고 금방 끝난다`() {
        val text = "2026. 11. 14. 오전 9:00, 산타 : 시작\n" + "이어진줄".repeat(10).plus("\n").repeat(CONTINUATION_LINES)
        val message = assertTimeoutPreemptively<ChatMessage>(Duration.ofSeconds(5)) { KakaoTalkLines.from(text).toMessages().toList().single() }
        assertEquals(AnalysisEvent.MAX_TEXT_LENGTH, message.text.length)
        assertTrue(message.text.startsWith("시작\n이어진줄"))
    }

    private fun fixtureText(name: String): String {
        val stream = checkNotNull(javaClass.getResourceAsStream("/fixtures/upload/$name"))
        return RawChatFile(DataSource.KAKAO, stream.use { it.readBytes() }).decodeText()
    }

    companion object {
        private const val CONTINUATION_LINES = 80_000
        private const val ANDROID_PREFIX = "2026년 11월 23일 "
        private const val IOS_PREFIX = "2026. 11. 23. "

        /** 모바일 내보내기 변형. `{p}`는 날짜 접두어다. 본문 되풀이, 자리표시, 여러 줄, 시스템 줄, 이름의 공백·쌍점·이모지, 본문의 ` : `를 담는다. */
        private val MOBILE_VARIANTS = """
            윤현식 님과 카카오톡 대화
            저장한 날짜 : 2026. 12. 7. 오후 2:40

            2026년 11월 23일 월요일
            {p}오전 12:01, 윤현식 : ㄱㄱ
            {p}오전 12:01, 윤현식 : ㄱㄱ
            {p}오전 9:00, 윤현식 : 사진
            {p}오전 9:01, 윤현식 : 이모티콘
            {p}오전 9:02, 윤현식 : 동영상
            {p}오전 9:03, 윤현식 : 삭제된 메시지입니다.
            {p}오전 9:04, 평친성필님이 들어왔습니다.
            {p}오후 12:30, 평친성필 : 19일 점심 이후 가능
            18일은?
            {p}오후 12:31, 평친성필 : 사진 3장
            {p}오후 12:32, 평친성필 : ㅇㅋ
            {p}오후 12:33, 평친 동준 🎄 : 나도
            {p}오후 12:34, 산타:루돌프 : 왔다
            {p}오후 12:35, 윤현식 : 비율 3 : 2 어때
            2026년 11월 24일 화요일
        """.trimIndent()

        private val EXPECTED_MESSAGES = listOf(
            ChatMessage("산타", Instant.parse("2026-11-13T15:05:00Z"), "다들 잘 자"),
            ChatMessage("루돌프", Instant.parse("2026-11-14T00:30:00Z"), "좋은 아침"),
            ChatMessage("산타", Instant.parse("2026-11-14T03:00:00Z"), "점심 같이 먹자\n둘째 줄"),
            ChatMessage("산타", Instant.parse("2026-11-14T04:07:00Z"), "사진"),
            ChatMessage("산타 클로스", Instant.parse("2026-11-14T04:20:00Z"), "비율 3 : 2"),
            ChatMessage("산타", Instant.parse("2026-11-14T14:59:00Z"), "자정 직전"),
            ChatMessage("산타", Instant.parse("2026-11-14T23:00:00Z"), "다음 날 아침"),
        )
    }
}
