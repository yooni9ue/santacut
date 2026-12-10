package com.santacut.presentation.roast.response

import io.swagger.v3.oas.annotations.media.Schema

data class DefinitionResponse(
    @field:Schema(
        description = "정의 key",
        allowableValues = ["weights", "score_formula", "cut_line", "message_count", "phrase_count", "question_ratio", "burst", "room_average", "room_rank", "service_rank", "comparison", "delivery"],
    )
    val key: String,
    @field:Schema(description = "정의 제목", example = "총점 공식")
    val title: String,
    @field:Schema(description = "정의 본문(서버가 만든 글, 그대로 찍습니다)", example = "근거 부족으로 총점에서 뺀 항목: 존중. ...")
    val text: String,
)
