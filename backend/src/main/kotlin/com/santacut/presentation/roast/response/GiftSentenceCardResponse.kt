package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapGiftSentenceCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 9번 선고 카드. 착한 아이면 규칙으로 정한 선물과 도착 시각, 나쁜 아이면 석탄입니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class GiftSentenceCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["GIFT_SENTENCE"])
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
    @field:JsonProperty("gift_name")
    @field:Schema(description = "받을 선물 이름, 나쁜 아이면 석탄", example = "반짝이는 모임장 전용 메가폰")
    val giftName: String,
    @field:JsonProperty("delivery_label")
    @field:Schema(description = "선물 도착 표시(한국 시각, 분 단위). 석탄이거나 순위 계산 전이면 없습니다.", nullable = true, example = "12월 25일 새벽 2:24")
    val deliveryLabel: String?,
    @field:JsonProperty("sentence_line")
    @field:Schema(description = "선고 한 줄. 기본(매운맛)과 같습니다.")
    val sentenceLine: String,
    @field:JsonProperty("sentence_line_mild")
    @field:Schema(description = "선고 한 줄. 순한맛.")
    val sentenceLineMild: String,
    @field:JsonProperty("sentence_line_spicy")
    @field:Schema(description = "선고 한 줄. 매운맛.")
    val sentenceLineSpicy: String,
) : RecapCardResponse {
    companion object {
        private const val KIND = "GIFT_SENTENCE"

        fun from(card: RecapGiftSentenceCard, top: RecapTopResult, scoreText: String): GiftSentenceCardResponse = GiftSentenceCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.giftEligible, card.giftName, card.deliveryLabel, card.sentenceLine.spicy, card.sentenceLine.mild, card.sentenceLine.spicy,
        )
    }
}
