package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapSideTopCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "심판 덱 2·3번 착한 짓(NICE_TOP)·나쁜 짓(NAUGHTY_TOP) 대표 카드. 인용문은 파일에 실제로 있는 본인 말풍선이고 보낸 시각과 함께 옵니다.")
@JsonInclude(JsonInclude.Include.NON_NULL)
data class SideTopCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["NICE_TOP", "NAUGHTY_TOP"])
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
    @field:Schema(description = "상 이름", example = "감사장인상")
    val label: String,
    @field:Schema(description = "본인 말풍선(이름 가림). 보낸 시각을 모르면 없습니다.", nullable = true)
    val quote: String?,
    @field:JsonProperty("sent_at")
    @field:Schema(description = "말풍선을 보낸 한국 시각(yyyy-MM-dd HH:mm). quote가 있을 때만 있습니다.", nullable = true, example = "2026-03-14 21:07")
    val sentAt: String?,
    @field:Schema(description = "화자 표시(본인). quote가 있을 때만 있습니다.", nullable = true, example = "본인")
    val speaker: String?,
    @field:JsonProperty("chip_text")
    @field:Schema(description = "서버가 센 근거 횟수 칩. 없으면 없습니다.", nullable = true, example = "'고마워' 55번")
    val chipText: String?,
    @field:Schema(
        description = "이 말·기록이 왜 착한 짓(점수를 올림)·나쁜 짓(점수를 깎음)인지 쉬운 말로 쓴 이유(2026-12-18 추가). 늘 있고 비지 않습니다. " +
            "작가 관찰 문장과 칩이 가리키는 항목 점수로 만들고, 그 재료가 없으면 항목·쪽마다 정한 서버 틀입니다. 칩에 없는 숫자는 넣지 않습니다.",
        example = "고맙다는 말을 아끼지 않음. 이 행동이 공감 점수를 올렸어요.",
    )
    val reason: String,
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
        fun from(card: RecapSideTopCard, top: RecapTopResult, scoreText: String): SideTopCardResponse = SideTopCardResponse(
            card.index, card.kind.name, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, null, top.judgmentLabel(),
            card.label, card.quote, card.sentAt, card.speaker, card.chipText, card.reason, card.line.spicy, card.line.mild, card.line.spicy,
        )
    }
}
