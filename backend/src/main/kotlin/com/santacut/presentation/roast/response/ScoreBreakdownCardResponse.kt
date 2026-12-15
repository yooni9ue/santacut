package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapScoreBreakdownCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "심판 덱 4번 점수 내역 카드. items의 score × weight 합을 weight_sum으로 나누면 total과 소수 둘째 자리까지 같고, contribution의 합도 total과 같습니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ScoreBreakdownCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["SCORE_BREAKDOWN"])
    override val kind: String,
    @field:Schema(description = "카드 가로 픽셀", example = "1080")
    override val width: Int,
    @field:Schema(description = "카드 세로 픽셀", example = "1920")
    override val height: Int,
    @field:JsonProperty("score_text")
    @field:Schema(description = "총점 표시", example = "70.63")
    override val scoreText: String,
    @field:Schema(description = "참가자 순위. 순위 반영 전이면 없습니다.", nullable = true)
    override val rank: Int?,
    @field:JsonProperty("top_percent")
    @field:Schema(description = "심판 덱은 전역 비율을 쓰지 않아 늘 없습니다.", nullable = true)
    override val topPercent: Int?,
    @field:JsonProperty("rank_label")
    @field:Schema(description = "상단 바 순위 표시. 상위 비율 없이 '참가자 48,213명 중 3등', 순위 반영 전이면 '곧 나올 등수'입니다.", example = "참가자 48,213명 중 3등")
    override val rankLabel: String,
    @field:Schema(description = "계산에 넣은 항목(공식 순서)")
    val items: List<ScoreItemResponse>,
    @field:Schema(description = "근거가 모자라 뺀 항목. 없으면 빈 배열입니다.")
    val excluded: List<ScoreExcludedResponse>,
    @field:JsonProperty("weight_sum")
    @field:Schema(description = "넣은 항목 가중치의 합(나누는 수)", example = "100")
    val weightSum: Int,
    @field:Schema(description = "총점", example = "70.63")
    val total: BigDecimal,
    @field:Schema(description = "컷 점수", example = "65")
    val cut: Int,
    @field:JsonProperty("cut_distance")
    @field:Schema(description = "총점 - 컷", example = "5.63")
    val cutDistance: BigDecimal,
    @field:Schema(description = "계산식 표시", example = "(공감 82.00×30 + 응원 70.00×25 + 존중 61.50×25 + 협력 66.00×20) ÷ 100 = 70.63")
    val formula: String,
) : RecapCardResponse {
    companion object {
        private const val KIND = "SCORE_BREAKDOWN"

        fun from(card: RecapScoreBreakdownCard, top: RecapTopResult, scoreText: String): ScoreBreakdownCardResponse = ScoreBreakdownCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.items.map(ScoreItemResponse::from), card.excluded.map(ScoreExcludedResponse::from), card.weightSum, card.total, card.cut, card.cutDistance, card.formula,
        )
    }
}
