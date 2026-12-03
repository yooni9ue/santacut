package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty

/** 고쳐 쓰기 요청([RoastRepair])에 싣는 본인 줄 하나. [text]는 이름을 가린 말풍선 표시다. */
data class RepairLine(@JsonProperty("line_id") val lineId: Int, val text: String)
