package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapShareSummaryCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 10번 공유 요약 카드(9:16 PNG). 앞 카드의 값을 그대로 옮깁니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ShareSummaryCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["SHARE_SUMMARY"])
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
    @field:JsonProperty("verdict_word")
    @field:Schema(description = "착한 아이 또는 나쁜 아이", example = "착한 아이")
    val verdictWord: String,
    @field:JsonProperty("type_title")
    @field:Schema(description = "판정 유형", example = "총대 메는 애")
    val typeTitle: String,
    @field:JsonProperty("headline_title")
    @field:Schema(description = "방 칭호 카드의 가장 높은 칭호. 없으면 없습니다.", nullable = true, example = "방 3명 중 1위 수다왕")
    val headlineTitle: String?,
    @field:JsonProperty("nice_label")
    @field:Schema(description = "착한 짓 대표 상 이름. 없으면 없습니다.", nullable = true)
    val niceLabel: String?,
    @field:JsonProperty("naughty_label")
    @field:Schema(description = "나쁜 짓 대표 상 이름. 없으면 없습니다.", nullable = true)
    val naughtyLabel: String?,
    @field:JsonProperty("delivery_label")
    @field:Schema(description = "선물 도착 표시. 없으면 없습니다.", nullable = true)
    val deliveryLabel: String?,
) : RecapCardResponse {
    companion object {
        private const val KIND = "SHARE_SUMMARY"

        fun from(card: RecapShareSummaryCard, top: RecapTopResult, scoreText: String): ShareSummaryCardResponse = ShareSummaryCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.verdictWord, card.typeTitle, card.headlineTitle, card.niceLabel, card.naughtyLabel, card.deliveryLabel,
        )
    }
}
