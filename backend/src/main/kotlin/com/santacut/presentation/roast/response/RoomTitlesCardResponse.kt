package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapRoomTitlesCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 5번 방 칭호 카드. 방 사람들끼리만 견준 본인 칭호 순위입니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class RoomTitlesCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["ROOM_TITLES"])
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
    @field:Schema(description = "본인 칭호 순위(순위 높은 순)")
    val titles: List<RoomTitleResponse>,
    @field:Schema(description = "가장 높은 칭호", example = "방 3명 중 1위 수다왕")
    val headline: String,
) : RecapCardResponse {
    companion object {
        private const val KIND = "ROOM_TITLES"

        fun from(card: RecapRoomTitlesCard, top: RecapTopResult, scoreText: String): RoomTitlesCardResponse = RoomTitlesCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.titles.map(RoomTitleResponse::from), card.headline,
        )
    }
}
