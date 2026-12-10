package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapResult
import com.santacut.presentation.ranking.response.ScoreFormulaResponse
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

data class DefinitionsResponse(
    @field:ArraySchema(
        arraySchema = Schema(
            description = "점수와 지표 기준(서버 순서). 가중치·컷이 산타컷이 정한 값이라는 것, 총점 공식과 바꾼 전후, 메시지 수·입버릇 횟수·물음표 비율을 세는 법, " +
                "연타·나를 뺀 평균·이 방 순위·산타컷 순위의 정의와 모집단, " +
                "비교 기준, 배송 시뮬레이션 안내입니다. 방 집계가 없으면 room_average·room_rank가, 순위 계산 전이면 service_rank가 빠집니다.",
        ),
        schema = Schema(implementation = DefinitionResponse::class),
    )
    val items: DefinitionResponses,
    @field:JsonProperty("score_formula")
    @field:Schema(description = "총점 공식과 바꾼 전후 값. GET /v1/me/result의 score_formula와 같습니다.")
    val scoreFormula: ScoreFormulaResponse,
) {
    companion object {
        fun from(result: RecapResult): DefinitionsResponse =
            DefinitionsResponse(DefinitionResponses.from(result.definitions), ScoreFormulaResponse.from(result.scoreFormula))
    }
}
