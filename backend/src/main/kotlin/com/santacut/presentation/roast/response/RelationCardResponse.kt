package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapRelationCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 8번 관계 카드. 본인과 가장 많이 주고받은 상대(가린 라벨)와 그 횟수입니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class RelationCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["RELATION"])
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
    @field:Schema(description = "가린 화자 표시", example = "상대1")
    val partner: String,
    @field:JsonProperty("exchange_count")
    @field:Schema(description = "본인과 그 상대 사이에서 차례가 바뀐 횟수", example = "318")
    val exchangeCount: Int,
    @field:JsonProperty("median_reply_minutes")
    @field:Schema(description = "그 상대 말에 본인이 3시간 안에 답한 간격의 중앙값(분). 표본이 10개보다 적으면 없습니다.", nullable = true, example = "4")
    val medianReplyMinutes: Int?,
    @field:JsonProperty("line")
    @field:Schema(description = "한 줄. 기본(매운맛)과 같습니다.")
    val line: String,
    @field:JsonProperty("line_mild")
    @field:Schema(description = "한 줄. 순한맛.")
    val lineMild: String,
    @field:JsonProperty("line_spicy")
    @field:Schema(description = "한 줄. 매운맛.")
    val lineSpicy: String,
) : RecapCardResponse {
    companion object {
        private const val KIND = "RELATION"

        fun from(card: RecapRelationCard, top: RecapTopResult, scoreText: String): RelationCardResponse = RelationCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.partner, card.exchangeCount, card.medianReplyMinutes, card.line.spicy, card.line.mild, card.line.spicy,
        )
    }
}
