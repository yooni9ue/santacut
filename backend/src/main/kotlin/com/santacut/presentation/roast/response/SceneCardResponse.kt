package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapSceneCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 6번 올해의 장면 카드. 방 말풍선이 가장 많았던 날과 그날 실제로 이어진 대화 3~5줄(이름 가림)입니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class SceneCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["SCENE_OF_YEAR"])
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
    @field:Schema(description = "그날(yyyy-MM-dd, 하루 경계 05:00)", example = "2026-03-14")
    val date: String,
    @field:JsonProperty("message_count")
    @field:Schema(description = "그날 방 말풍선 수", example = "212")
    val messageCount: Int,
    @field:Schema(description = "실제 대화 줄")
    val lines: List<SceneLineResponse>,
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
        private const val KIND = "SCENE_OF_YEAR"

        fun from(card: RecapSceneCard, top: RecapTopResult, scoreText: String): SceneCardResponse = SceneCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.date, card.messageCount, card.lines.map(SceneLineResponse::from), card.line.spicy, card.line.mild, card.line.spicy,
        )
    }
}
