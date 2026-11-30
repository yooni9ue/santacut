package com.santacut.domain.roast.model

/**
 * 근거로 고를 수 있는 본인 줄 앞뒤의 메시지 하나(가린 뒤). 작가가 말풍선 하나만 보고 장면을 지어내지 않게, 그 줄 앞뒤로 누가 무슨 말을 했는지 함께 보여 준다.
 *
 * @property self 본인 메시지면 참, 다른 참여자 메시지면 거짓이다. 다른 참여자는 모두 '[다른 사람]'으로만 적고 이름은 싣지 않는다.
 * @property offset 가운데 줄에서 몇 번째 앞(음수)·뒤(양수) 메시지인지. 사진·이모티콘 같은 자리표시는 세지 않는다.
 * @property minutes 가운데 줄을 보낸 때와 이 메시지를 보낸 때의 차이(분, 앞이면 음수)
 * @property text 가린 본문. [MAX_TEXT]자에서 자른다.
 */
data class ContextLine(val self: Boolean, val offset: Int, val minutes: Long, val text: String) {
    /**
     * 작가 입력 꼴 `[다른 사람] +26분|본문`. 한 시간이 넘으면 시간, 하루가 넘으면 일로 적는다.
     * 작가 프롬프트 17판(12차)에서 '상대'를 '[다른 사람]'으로 바꿨다. 작가가 '상대'를 카드 문장에 그대로 옮기고(두 덱), 남의 말을 본인 말처럼 썼다.
     */
    fun toInputLine(): String = "${if (self) SELF else PARTNER} ${gapText()}$SEPARATOR$text"

    private fun gapText(): String {
        val sign = if (minutes < 0) MINUS else PLUS
        val size = kotlin.math.abs(minutes)
        return when {
            size >= MINUTES_PER_DAY -> "$sign${size / MINUTES_PER_DAY}$DAY"
            size >= MINUTES_PER_HOUR -> "$sign${size / MINUTES_PER_HOUR}$HOUR"
            else -> "$sign$size$MINUTE"
        }
    }

    companion object {
        /** 앞뒤 메시지 본문 글자 수 상한(입력 토큰 상한). */
        const val MAX_TEXT = 40
        private const val SELF = "[본인]"
        private const val PARTNER = "[다른 사람]"
        private const val SEPARATOR = "|"
        private const val MINUS = "-"
        private const val PLUS = "+"
        private const val MINUTE = "분"
        private const val HOUR = "시간"
        private const val DAY = "일"
        private const val MINUTES_PER_HOUR = 60L
        private const val MINUTES_PER_DAY = 1_440L
        private const val ELLIPSIS = "…"

        /** [text]를 [MAX_TEXT]자에서 자른 본문. */
        fun clipped(text: String): String = if (text.length <= MAX_TEXT) text else text.take(MAX_TEXT).trimEnd() + ELLIPSIS
    }
}
