package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapJudgmentCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "심판 덱 1번 판정 카드(JUDGMENT). 착한 아이인지 나쁜 아이인지, 총점, 규칙으로 정한 판정 유형을 싣습니다. 이 카드의 rank_label은 참가자 순위 뒤에 방 안 말풍선 순위를 붙입니다(참가자 48,213명 중 3등 · 방 3명 중 말풍선 2등).")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class JudgmentCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["JUDGMENT"])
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
    @field:JsonProperty("gift_eligible")
    @field:Schema(description = "선물을 받는 착한 아이면 true")
    val giftEligible: Boolean,
    @field:JsonProperty("verdict_word")
    @field:Schema(description = "착한 아이 또는 나쁜 아이", example = "착한 아이")
    val verdictWord: String,
    @field:Schema(description = "총점(소수 둘째 자리)", example = "70.63")
    val score: BigDecimal,
    @field:Schema(description = "컷 점수", example = "65")
    val cut: Int,
    @field:JsonProperty("cut_distance")
    @field:Schema(description = "총점 - 컷(소수 둘째 자리, 음수면 컷 아래)", example = "5.63")
    val cutDistance: BigDecimal,
    @field:JsonProperty("cut_distance_text")
    @field:Schema(description = "컷 거리 표시", example = "+5.63")
    val cutDistanceText: String,
    @field:JsonProperty("type_title")
    @field:Schema(description = "규칙으로 정한 판정 유형. 같은 파일·같은 본인이면 늘 같습니다.", example = "총대 메는 애")
    val typeTitle: String,
    @field:JsonProperty("type_line")
    @field:Schema(description = "유형을 웃기게 포장한 한 줄. 기본(매운맛)과 같습니다.")
    val typeLine: String,
    @field:JsonProperty("type_line_mild")
    @field:Schema(description = "유형을 웃기게 포장한 한 줄. 순한맛.")
    val typeLineMild: String,
    @field:JsonProperty("type_line_spicy")
    @field:Schema(description = "유형을 웃기게 포장한 한 줄. 매운맛.")
    val typeLineSpicy: String,
) : RecapCardResponse {
    companion object {
        private const val KIND = "JUDGMENT"

        fun from(card: RecapJudgmentCard, top: RecapTopResult, scoreText: String): JudgmentCardResponse = JudgmentCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, card.rankLabel,
            card.giftEligible, card.verdictWord, card.score, card.cut, card.cutDistance, card.cutDistanceText, card.typeTitle, card.typeLine.spicy, card.typeLine.mild, card.typeLine.spicy,
        )
    }
}
