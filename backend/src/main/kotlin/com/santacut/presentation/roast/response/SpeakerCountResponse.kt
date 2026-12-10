package com.santacut.presentation.roast.response

import io.swagger.v3.oas.annotations.media.Schema

data class SpeakerCountResponse(
    @field:Schema(
        description = "화자 표시. 본인은 '본인', 다른 참여자는 '상대'(한 명) 또는 파일에 처음 나온 순서의 '상대1', '상대2'입니다. 실제 이름은 담지 않습니다.",
        example = "상대1",
    )
    val speaker: String,
    @field:Schema(description = "분석 기간 안 그 사람의 메시지(말풍선) 수. 사진·이모티콘·삭제 안내 말풍선도 셉니다.", example = "452")
    val count: Int,
)
