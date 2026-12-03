package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 고쳐 쓰기 요청([RoastRepair])의 빈 필드 하나와 그 필드만의 문맥.
 *
 * @property field 빈 필드 이름(verdict_line, evidence, conclusion.title, conclusion.hero, conclusion.final_line)
 * @property kind 근거 카드 빈자리의 종류(reason, cut, keep). 근거 카드가 아니면 싣지 않는다.
 * @property count 그 종류에 더 채울 카드 수. 근거 카드가 아니면 싣지 않는다.
 * @property failed 앞 응답에서 이 필드가 떨어진 사유
 * @property chipKeys 이 필드에 쓸 수 있는 칩 key. 칩과 맞는 줄은 요청 맨 위 chips·lines에 한 번만 싣고 여기서는 key로 가리킨다. 근거 카드·대표에만 싣는다.
 */
data class RepairField(
    val field: String,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val kind: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val count: Int? = null,
    val failed: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("chip_keys") val chipKeys: List<String> = emptyList(),
)
