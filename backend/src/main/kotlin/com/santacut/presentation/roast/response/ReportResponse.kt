package com.santacut.presentation.roast.response

import com.santacut.application.roast.result.RecapReport
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

@Schema(
    description = "리캡 장문 보고서. 산타 감사팀이 쓴 보고서 형식으로, 절마다 관찰(숫자) → 근거(본인 말 인용·서버 수치) → 해석 → 비교 순으로 풀어 씁니다. " +
        "숫자와 인용은 모두 서버가 센 값과 본인 말풍선(이름 가림)이고, 서버가 검증한 뒤에만 싣습니다.",
)
data class ReportResponse(
    @field:Schema(description = "보고서 제목(40자 이하)", example = "밤 11시의 소집 담당자에 관한 연말 감사 보고서")
    val title: String,
    @field:Schema(description = "요약 단락(한 단락, 제목 아래에 둡니다)", example = "산타 감사팀은 올해 단톡방에 남긴 말풍선 3,412개를 모두 읽었다. ...")
    val lead: String,
    @field:ArraySchema(
        arraySchema = Schema(description = "절 목록. 늘 일곱 절이 이 순서로 옵니다: overview, habits, role, scenes, scores, verdict, advice."),
        schema = Schema(implementation = ReportSectionResponse::class),
    )
    val sections: ReportSectionResponses,
) {
    companion object {
        fun from(report: RecapReport): ReportResponse = ReportResponse(report.title, report.lead, ReportSectionResponses.from(report.sections))
    }
}
