package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapActivityCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 7번 활동 카드. 본인 말풍선의 달별·시간대별 수와 가장 바빴던 달입니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ActivityCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["ACTIVITY"])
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
    @field:JsonProperty("big_value")
    @field:Schema(description = "큰 값(가장 바빴던 달)", example = "3월")
    val bigValue: String,
    @field:JsonProperty("big_label")
    @field:Schema(description = "큰 값 설명", example = "가장 바빴던 달 · 132개")
    val bigLabel: String,
    @field:Schema(description = "1~12월 본인 말풍선 수")
    val months: List<MonthCountResponse>,
    @field:Schema(description = "0~23시 본인 말풍선 수")
    val hours: List<HourCountResponse>,
) : RecapCardResponse {
    companion object {
        private const val KIND = "ACTIVITY"

        fun from(card: RecapActivityCard, top: RecapTopResult, scoreText: String): ActivityCardResponse = ActivityCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.bigValue, card.bigLabel, card.months.map(MonthCountResponse::from), card.hours.map(HourCountResponse::from),
        )
    }
}
