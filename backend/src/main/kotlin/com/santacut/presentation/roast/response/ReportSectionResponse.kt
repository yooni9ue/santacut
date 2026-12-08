package com.santacut.presentation.roast.response

import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "리캡 보고서 절 하나")
data class ReportSectionResponse(
    @field:Schema(
        description = "절 key. overview(조사 개요), habits(대화 습관 분석), role(대화 속 역할), scenes(주요 장면), scores(항목별 평가), verdict(종합 판정), advice(산타의 권고)입니다.",
        allowableValues = ["overview", "habits", "role", "scenes", "scores", "verdict", "advice"],
    )
    val key: String,
    @field:Schema(description = "절 제목(서버 상수, 번호 포함)", example = "1. 조사 개요")
    val heading: String,
    @field:ArraySchema(
        arraySchema = Schema(description = "문단 목록(절마다 두 개 이상). 보고서 전체에서 같은 문장은 한 번만 나옵니다."),
        schema = Schema(implementation = String::class, example = "올해 이 방에 남긴 말풍선은 3,412개로, 방 평균의 2.4배다. ..."),
    )
    val paragraphs: List<String>,
    @field:ArraySchema(
        arraySchema = Schema(description = "인용 블록(본인 말풍선). scenes는 quotes[i]가 paragraphs[i]의 장면이라 문단 앞에 짝지어 보여 줍니다(늘 2~4개). 다른 절은 문단 뒤에 이 순서대로 두고, 없으면 빈 배열입니다."),
        schema = Schema(implementation = ReportQuoteResponse::class),
    )
    val quotes: ReportQuoteResponses,
)
