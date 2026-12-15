package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapGroupTableCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 11번 단체 판정표. 방 사람마다 한 줄이고, 본인 줄만 실제 점수이며 다른 사람 줄은 서버 통계로 낸 규칙 기반 간이 판정입니다(basis).")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class GroupTableCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["GROUP_TABLE"])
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
    @field:Schema(description = "방 사람마다의 줄(말풍선 많은 순)")
    val rows: List<GroupRowResponse>,
    @field:Schema(description = "판정 근거 설명")
    val basis: String,
) : RecapCardResponse {
    companion object {
        private const val KIND = "GROUP_TABLE"

        fun from(card: RecapGroupTableCard, top: RecapTopResult, scoreText: String): GroupTableCardResponse = GroupTableCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.rows.map(GroupRowResponse::from), card.basis,
        )
    }
}
