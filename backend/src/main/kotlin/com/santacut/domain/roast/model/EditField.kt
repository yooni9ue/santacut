package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude

/**
 * 편집 호출에 맡기는 문장 필드 하나(작가 프롬프트 17판의 편집 입력). 대화 전문은 싣지 않고, 근거 카드면 고른 말풍선과 그 앞뒤 창(가린 뒤)만 싣는다.
 *
 * @property field 필드 이름(verdict_line, evidence[0], conclusion.title, conclusion.final_line, santa_memo)
 * @property chip 근거 카드 칩 이름. 근거 카드가 아니면 싣지 않는다.
 * @property quote 근거 카드에 뜨는 말풍선(가린 뒤). 없으면 싣지 않는다.
 * @property contexts 그 말풍선의 앞뒤 창(`[다른 사람] +2분|본문`). 없으면 싣지 않는다.
 * @property frame 이 필드 B 각도에 정해 준 밈 틀. 없으면 싣지 않는다.
 * @property hooks 근거 카드 말풍선의 훅 표시([HookFlag], 13차). 둘째 문장이 다음 답·본인 다음 말을 짚을 수 있는지 편집이 본다. 없으면 싣지 않는다.
 * @property options 고를 후보
 * @property glosses 말풍선과 앞뒤 창의 헷갈리는 짧은 말 풀이(21판, [LineContexts.glossesOf]: '와'가 오라는 말, '마음만 받을게'가 사양). 장면 사실 확인에 쓴다. 없으면 싣지 않는다.
 * @property fill 작가가 이 필드를 비워 와서 편집이 새로 써야 하는지(21판, 캐릭터 한 줄). 그렇지 않으면 싣지 않는다.
 * @property flip 그 말풍선에서 반전을 낸 메시지의 가린 창 글(20판, [RoastBrief.flipOf]). 고른 후보가 이 반전을 쓰지 않았으면 편집이 둘째 문장을 이 반전으로 다시 쓴다. 없으면 싣지 않는다.
 */
data class EditField(
    val field: String,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val chip: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val quote: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val contexts: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val frame: String? = null,
    val options: List<EditOption>,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val hooks: List<HookFlag> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val flip: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val glosses: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val fill: Boolean? = null,
) {
    /** [index]번 후보 문장. 없으면 null이다. */
    fun textAt(index: Int?): String? = options.firstOrNull { option -> option.index == index }?.text
}
