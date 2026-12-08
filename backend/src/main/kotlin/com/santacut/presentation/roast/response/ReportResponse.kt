package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapReport
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

@Schema(
    description = "리캡 장문 보고서. 산타가 올해 얼마나 착했고 얼마나 나빴는지 따지는 착한 짓·나쁜 짓 장부 형식으로, 절마다 한 줄 판정 → 근거 칩 → 관찰·근거·교차 확인·해석 문단 순으로 씁니다. " +
        "숫자와 인용은 모두 서버가 센 값과 본인 말풍선(이름 가림)이고, 서버가 검증한 뒤에만 싣습니다.",
)
data class ReportResponse(
    @field:Schema(description = "보고서 제목(40자 이하)", example = "'고마워' 장인의 밤 11시 소집 판결문")
    val title: String,
    @field:Schema(description = "요약 단락(한 단락). summary_points가 있으면 그 줄을 이어 붙인 글이라, 요약은 summary_points로 보여 주고 비었을 때만 이 글을 씁니다.", example = "총점 73.90점으로 선물 컷을 넘겼습니다. ...")
    val lead: String,
    @field:ArraySchema(
        arraySchema = Schema(description = "절 목록. 6판부터는 늘 여섯 절이 이 순서로 옵니다: ruling, nice, naughty, scenes, scores, advice. 5판까지 저장한 보고서는 그때의 일곱 절(overview, habits, role, scenes, scores, verdict, advice)이 그대로 옵니다."),
        schema = Schema(implementation = ReportSectionResponse::class),
    )
    val sections: ReportSectionResponses,
    @field:JsonProperty("summary_points")
    @field:ArraySchema(
        arraySchema = Schema(description = "분석 요약 줄(보통 3줄, 각 80자 이하). 제목 아래 짧은 목록으로 보여 줍니다. 예전(4판 전) 보고서는 빈 배열이라 lead를 씁니다."),
        schema = Schema(implementation = String::class, example = "총점 73.90점, 선물 컷을 8.90점 차로 넘겼습니다."),
    )
    val summaryPoints: List<String>,
) {
    companion object {
        fun from(report: RecapReport): ReportResponse =
            ReportResponse(report.title, report.lead, ReportSectionResponses.from(report.sections), report.summaryPoints)
    }
}
