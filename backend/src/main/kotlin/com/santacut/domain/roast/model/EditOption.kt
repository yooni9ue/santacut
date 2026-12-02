package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude

/**
 * 편집 호출에 보이는 후보 하나(작가 프롬프트 17판의 편집 입력).
 *
 * @property index 편집이 고를 때 쓰는 번호(이 필드 안에서 0부터)
 * @property angle 작가가 이 후보를 쓴 각도 글자(A, B, C). 각도를 정해 주지 않은 필드면 싣지 않는다.
 * @property text 후보 문장
 * @property soft 이 후보가 걸린 벌점 사유의 틀 머리(값 없이). 없으면 싣지 않는다.
 * @property fix 이 후보를 떨어뜨린 대화에 없는 낱말. 있으면 이 낱말을 뺀 문장으로 다듬어야만 쓸 수 있다.
 * @property repair 이 후보를 떨어뜨린 기계적 사유([CandidateText.repairs], 21판: 글자 수, 말풍선 베낌, 번역투 등). 있으면 그 사유를 고친 문장으로 다듬어야만 쓸 수 있다.
 */
data class EditOption(
    val index: Int,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val angle: String?,
    val text: String,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val soft: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val fix: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val repair: List<String> = emptyList(),
)
