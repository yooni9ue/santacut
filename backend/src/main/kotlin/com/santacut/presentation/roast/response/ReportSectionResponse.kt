package com.santacut.presentation.roast.response

import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "리캡 보고서 절 하나. 제목 → 한 줄 판정(headline) → 근거 칩(facts) → 문단 → 인용 순으로 보여 줍니다.")
data class ReportSectionResponse(
    @field:Schema(
        description = "절 key. 6판부터 ruling(산타의 판결), nice(착한 짓 장부), naughty(나쁜 짓 장부), scenes(결정적 증거), scores(항목별 채점), advice(내년 선물 받는 법)입니다. " +
            "5판까지 저장한 보고서는 overview(기본 현황), habits(말버릇 분석), role(방 안의 포지션), verdict(최종 판정)도 옵니다.",
        allowableValues = ["ruling", "nice", "naughty", "scenes", "scores", "advice", "overview", "habits", "role", "verdict"],
    )
    val key: String,
    @field:Schema(description = "절 제목(서버 상수, 번호 포함). 예전에 저장한 보고서는 그때 제목(예: 1. 기본 현황)이 그대로 옵니다.", example = "1. 산타의 판결")
    val heading: String,
    @field:Schema(
        description = "절의 한 줄 판정(36자 이하, 분석관의 결론). 예전(4판 전) 보고서거나 서버 검증에서 뺐으면 null입니다.",
        nullable = true,
        example = "밤 11시마다 방을 깨운 야간 소집범입니다",
    )
    val headline: String?,
    @field:ArraySchema(
        arraySchema = Schema(description = "숫자를 담은 짧은 근거 칩(각 30자 이하, 많아야 4개). 숫자는 모두 서버가 센 값입니다. 없으면(예전 보고서 포함) 빈 배열입니다."),
        schema = Schema(implementation = String::class, example = "밤 11시 말풍선 349개"),
    )
    val facts: List<String>,
    @field:ArraySchema(
        arraySchema = Schema(description = "문단 목록(절마다 2~4개, scenes는 인용 수만큼). 보고서 전체에서 같은 문장은 한 번만 나옵니다."),
        schema = Schema(implementation = String::class, example = "올해 이 방에 남긴 말풍선은 3,412개로 방 평균의 2.4배입니다. ..."),
    )
    val paragraphs: List<String>,
    @field:ArraySchema(
        arraySchema = Schema(description = "인용 블록(본인 말풍선). scenes는 quotes[i]가 paragraphs[i]의 장면이라 문단 앞에 짝지어 보여 줍니다(늘 2~4개). 다른 절은 문단 뒤에 이 순서대로 두고, 없으면 빈 배열입니다."),
        schema = Schema(implementation = ReportQuoteResponse::class),
    )
    val quotes: ReportQuoteResponses,
)
