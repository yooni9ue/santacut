package com.santacut.domain.roast.model

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClockGapClaimTest {
    @Test
    fun `앞 시각과 차이가 다른 N분 뒤 시각은 잘못 쓴 간격이다 - dev 실측 2시 30분에서 5분 뒤인 2시 49분`() {
        assertTrue(ClockGapClaim.misstatedIn("9월 22일 오후 2시 30분에 배낚시를 제안했다가 상대가 거절하자 5분 뒤인 오후 2시 49분에 받아들였어요."))
    }

    @Test
    fun `앞 시각과 차이가 같은 간격은 그대로 둔다`() {
        assertFalse(ClockGapClaim.misstatedIn("오후 2시 47분에 '님들 대답'이라고 보낸 뒤 6분 만인 2시 53분에 다시 재촉했어요."))
        assertFalse(ClockGapClaim.misstatedIn("오후 2시 38분에 거절하자 11분 뒤인 오후 2시 49분에 받아들였어요."))
        assertFalse(ClockGapClaim.misstatedIn("밤 11시 50분에 묻고 20분 뒤인 12시 10분에 답했어요."))
    }

    @Test
    fun `앞 시각이 없거나 간격만 쓴 문장은 따지지 않는다`() {
        assertFalse(ClockGapClaim.misstatedIn("상대가 답하자 5분 뒤인 오후 2시 49분에 받아들였어요."))
        assertFalse(ClockGapClaim.misstatedIn("2시 30분에 제안하고 5분 뒤에 다시 물었어요."))
    }
}
