package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 고쳐 쓰기 요청([RoastRepair])의 칩 후보 하나. 그 칩에 붙여도 되는 본인 줄 번호([lineIds], 칩 말풍선 조건에 맞고 받아 둔 카드가 쓰지 않은 줄)만 싣는다.
 * 줄 본문은 요청 맨 위 lines에 한 번만 싣는다. 말풍선 없이 쓰는 칩이면 [lineIds]가 비고 line_id는 null로 둔다.
 *
 * @property lowCount 횟수가 적은 칩이면 true다. 연발·남발·인플레 같은 잦음 말을 쓰지 않는다. 아니면 싣지 않는다.
 */
data class RepairChip(
    @JsonProperty("chip_key") val chipKey: String,
    val label: String,
    val kinds: List<String>,
    @JsonProperty("line_ids") val lineIds: List<Int>,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("low_count") val lowCount: Boolean? = null,
)
