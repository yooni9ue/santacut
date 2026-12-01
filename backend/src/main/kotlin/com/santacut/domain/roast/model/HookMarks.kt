package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 훅 줄 표시([HookFlag])를 가르는 표지 낱말(roast/rules.json의 hook_marks, 리캡 13차). 형태소 분석 없이 표지 낱말로 어림한다.
 * 표시는 줄을 앞세우는 데만 쓰고 문장을 떨어뜨리지 않으므로 조금 넓게 잡아도 싸다.
 *
 * @property replyFlip 바로 다음 다른 사람 말이 이 말을 뒤집었다고 보는 표지(아니, 아닌데, 이미, 거짓 등). 물음표는 짧게 되묻는 답('진짜?', '엥?')에서만 본다.
 * @property selfFlip 본인 바로 앞뒤 말이 이 말과 어긋났다고 보는 표지(아 근데, 취소, 농담, 사실 등)
 * @property followThrough 본인 다음 말이 이 말을 곧바로 실행했다고 보는 표지(보냄, 시킴, 예약, 출발 등)
 */
data class HookMarks(
    @JsonProperty("reply_flip") val replyFlip: List<String> = emptyList(),
    @JsonProperty("self_flip") val selfFlip: List<String> = emptyList(),
    @JsonProperty("follow_through") val followThrough: List<String> = emptyList(),
) {
    /** 다른 사람 답 [reply]가 앞 말을 뒤집는지. 표지 낱말이 있거나, [SHORT_QUESTION]자 이하로 짧게 되물었으면 참이다. 긴 물음은 새 질문일 때가 많아 보지 않는다. */
    fun flipsReply(reply: String): Boolean = replyFlip.any(reply::contains) || (QUESTION in reply && reply.replace(" ", "").length <= SHORT_QUESTION)

    /** 본인 이웃 말 [neighbor]가 이 말과 어긋나는지. */
    fun flipsSelf(neighbor: String): Boolean = selfFlip.any(neighbor::contains)

    /** 본인 다음 말 [next]가 이 말을 실행했는지. */
    fun followsThrough(next: String): Boolean = followThrough.any(next::contains)

    companion object {
        val EMPTY = HookMarks()
        private const val QUESTION = "?"
        private const val SHORT_QUESTION = 6
    }
}
