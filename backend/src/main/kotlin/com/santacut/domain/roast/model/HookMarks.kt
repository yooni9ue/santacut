package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 훅 줄 표시([HookFlag])를 가르는 표지 낱말(roast/rules.json의 hook_marks, 리캡 13차). 형태소 분석 없이 표지 낱말로 어림한다.
 * 표시는 줄을 앞세우는 데만 쓰고 문장을 떨어뜨리지 않으므로 조금 넓게 잡아도 싸다.
 *
 * @property replyFlip 바로 다음 다른 사람 말이 이 말을 뒤집었다고 보는 표지(아니, 아닌데, 이미, 거짓 등). 물음표는 짧게 되묻는 답('진짜?', '엥?')에서만 본다.
 * @property selfFlip 본인 바로 앞뒤 말이 이 말과 어긋났다고 보는 표지(아 근데, 취소, 농담, 사실 등)
 * @property followThrough 본인 다음 말이 이 말을 곧바로 실행했다고 보는 표지(보냄, 시킴, 예약, 출발 등)
 * @property reaction 다른 사람 답이 크게 웃거나 놀랐다고 보는 표지(미쳤, 레전드, 개웃, 대박 등, 22판). 'ㅋ'는 따로 센다([reactionOf]).
 * @property stance 본인 말이 무엇을 안 하겠다·못 하겠다·싫다고 버티는 표지(' 안 ', ' 못 ', 양심상, 또 해야, 서운, 다이어트 등, 23판). [contradicts]가 본다.
 * 앞뒤 띄어쓰기를 붙인 표지는 낱말 하나로만 찾는다('미안 '의 '안 '은 버틴 말이 아니다). 말 첫머리도 띄어쓰기로 본다.
 * @property undo 본인 다음 말이 앞서 버틴 말을 스스로 무르는 표지(근데, 그래도, 결국, 됐고, 일단 등, 23판). 바로 실행한 말([followThrough])도 무른 것으로 본다.
 */
data class HookMarks(
    @JsonProperty("reply_flip") val replyFlip: List<String> = emptyList(),
    @JsonProperty("self_flip") val selfFlip: List<String> = emptyList(),
    @JsonProperty("follow_through") val followThrough: List<String> = emptyList(),
    val reaction: List<String> = emptyList(),
    val stance: List<String> = emptyList(),
    val undo: List<String> = emptyList(),
) {
    /**
     * 본인 말 [said]를 창 안의 본인 다음 말 [next]가 스스로 뒤집는지(23판, [HookFlag.SELF_CONTRADICTION]). [said]에 버티는 표지([stance])가 있고
     * [next]에 무르는 표지([undo])나 바로 실행한 표지([followThrough])가 있으면 참이다. 형태소 분석 없는 어림이라 뜻은 작가가 창으로 다시 확인한다.
     */
    fun contradicts(said: String, next: String): Boolean = stance.any(" $said"::contains) && (undo.any(next::contains) || followsThrough(next))

    /** 다른 사람 답 [reply]가 앞 말을 뒤집는지. 표지 낱말이 있거나, [SHORT_QUESTION]자 이하로 짧게 되물었으면 참이다. 긴 물음은 새 질문일 때가 많아 보지 않는다. */
    fun flipsReply(reply: String): Boolean = replyFlip.any(reply::contains) || (QUESTION in reply && reply.replace(" ", "").length <= SHORT_QUESTION)

    /** 본인 이웃 말 [neighbor]가 이 말과 어긋나는지. */
    fun flipsSelf(neighbor: String): Boolean = selfFlip.any(neighbor::contains)

    /** 본인 다음 말 [next]가 이 말을 실행했는지. */
    fun followsThrough(next: String): Boolean = followThrough.any(next::contains)

    /**
     * 다른 사람 답 [reply]의 반응 점수(22판): 'ㅋ' 수([MAX_LAUGHS]까지)에 반응 표지([reaction]) 하나마다 [REACTION_WEIGHT]점을 더한다.
     * 16차 심사에서 덱이 방이 가장 크게 웃은 장면('25분 걸려서 두글자')을 두고 밋밋한 줄을 골랐다. 이 점수로 꼭 쓸 재료 줄을 고른다.
     */
    fun reactionOf(reply: String): Int = minOf(reply.count { character -> character == LAUGH }, MAX_LAUGHS) + reaction.count(reply::contains) * REACTION_WEIGHT

    companion object {
        val EMPTY = HookMarks()
        private const val LAUGH = 'ㅋ'
        private const val MAX_LAUGHS = 6
        private const val REACTION_WEIGHT = 3
        private const val QUESTION = "?"
        private const val SHORT_QUESTION = 6
    }
}
