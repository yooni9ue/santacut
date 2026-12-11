package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema

data class PhraseFactResponse(
    @field:Schema(description = "본인이 실제로 친 입버릇 꼴", example = "ㄱㄱ")
    val phrase: String,
    @field:Schema(
        description = "분석 기간 본인 말풍선 전부에서 그 말이 나온 자리 수. 한 말풍선에 두 번 나오면 2번이고, 'ㅇㅋㅇㅋ'는 'ㅇㅋ' 2번으로 세며 'ㅇㅋㅇㅋ'로도 따로 1번 셉니다.",
        example = "24",
    )
    val count: Int,
    @field:JsonProperty("first_at")
    @field:Schema(description = "분석 기간에 처음 쓴 때(한국 시각, MM-dd HH:mm). 이 값을 세기 전(2026-12-10 이전) 결과는 null입니다.", nullable = true, example = "03-16 13:56")
    val firstAt: String?,
    @field:JsonProperty("first_text")
    @field:Schema(
        description = "처음 쓴 때 보낸 본인 말풍선(근거 카드와 같이 이름을 ○○로 가리고 20자 안으로 자른 표시). 찾지 못했거나 2026-12-11 이전 결과는 null입니다.",
        nullable = true, example = "4월첫재쭈 ㄱㄱㅍ",
    )
    val firstText: String? = null,
)
