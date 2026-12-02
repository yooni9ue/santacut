package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 편집 호출의 사용자 메시지 JSON(작가 프롬프트 17판, 편집 프롬프트 roast-editor). 첫 응답에서 떨어지지 않은 후보(와 낱말 하나만 빼면 되는 후보)를 필드마다 싣고,
 * 편집이 필드마다 가장 웃기면서 근거 있는 후보 번호와, 원하면 한 번 다듬은 문장을 고르게 한다([RoastEdit]). 대화 전문은 싣지 않는다(가린 말풍선과 그 앞뒤 창만).
 *
 * @property task 늘 [TASK]
 * @property verdict gift 또는 coal
 * @property verdictWords 판정 말(구간 이름, 구간 문구, 컷 거리 말, 선물 도착 말). 구간 이름·구간 문구는 판정 칸에 이미 찍혀 문장에 옮기면 떨어진다.
 * @property chatType 대화 종류("1:1", "group"). 모르면 싣지 않는다.
 * @property heroChip 결론 대표 칩 이름. 마지막 한 줄이 이 버릇 낱말을 품어야 한다. 모르면 싣지 않는다.
 * @property heroQuote 결론 대표 말풍선(가린 뒤). 없으면 싣지 않는다.
 * @property rankSlot 마지막 한 줄의 순위 자리 표기. 서버가 조회 때 `참가자 4명 중 2등`처럼 채운다.
 * @property finalShape 이 덱에 정해 준 마지막 한 줄 꼴(13차). 고른 마지막 한 줄이 밋밋하면 편집이 이 꼴로 다시 쓴다. 없으면 싣지 않는다.
 * @property fields 고를 필드
 * @property contradictions 이 덱의 자기모순 짝(23판, [RoastBrief.contradictions], 줄번호 → `지금 [본인]|본문 → 뒤2 [본인] +1분|본문`). 판정 한 줄·마지막 한 줄을 고쳐 쓸 때 근거 카드가 쓰지 않은 짝을 쓴다. 비면 싣지 않는다.
 */
data class RoastEditRequest(
    val task: String,
    val verdict: String,
    @JsonProperty("verdict_words") val verdictWords: VerdictWords,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("chat_type") val chatType: String?,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("hero_chip") val heroChip: String?,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("hero_quote") val heroQuote: String?,
    @JsonProperty("rank_slot") val rankSlot: String,
    val fields: List<EditField>,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("final_shape") val finalShape: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val contradictions: Map<String, String> = emptyMap(),
) {
    /** [name] 필드. 맡기지 않은 필드면 null이다. */
    fun fieldNamed(name: String): EditField? = fields.firstOrNull { field -> field.field == name }

    companion object {
        const val TASK = "edit"

        /** 각도 글자(후보 자리 0, 1, 2). */
        private val ANGLE_LETTERS = listOf("A", "B", "C")

        /** [position]번 후보 자리의 각도 글자. 각도를 정해 주지 않은 필드([angled] 거짓)나 넘친 자리면 null이다. */
        fun angleOf(position: Int, angled: Boolean): String? = ANGLE_LETTERS.getOrNull(position)?.takeIf { angled }
    }
}
