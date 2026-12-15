package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapTopResult
import com.santacut.application.roast.result.RecapVerdictCard
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "판정 카드(VERDICT). 덱 뒤쪽(캐릭터 카드 다음, 결론 앞)에 들어갑니다. 첫 박자 teaser, 미니 컷 표(bands), 큰 글자(착한 아이·내년 유망주), 점수·컷 거리 칩, 선물 도착일 칩, AI 한 줄을 싣습니다.")
data class VerdictCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["VERDICT"])
    override val kind: String,
    @field:Schema(description = "카드 가로 픽셀", example = "1080")
    override val width: Int,
    @field:Schema(description = "카드 세로 픽셀", example = "1920")
    override val height: Int,
    @field:JsonProperty("score_text")
    @field:Schema(description = "총점 표시", example = "73.73")
    override val scoreText: String,
    @field:Schema(description = "상단 바의 전국 순위. 순위 계산이 끝나면 늘 있고, 최신 결과가 아직 순위에 반영되지 않았으면 null입니다.", nullable = true)
    override val rank: Int?,
    @field:JsonProperty("top_percent")
    @field:Schema(description = "상단 바의 상위 비율(%, 1~100). 순위가 없거나 참가자가 100명 아래면 null이고, 그때 상단 바는 순위(전국 N등)만 씁니다.", nullable = true, example = "38")
    override val topPercent: Int?,
    @field:Schema(description = "큰 글자. 선물이면 '착한 아이', 컷 아래면 '내년 유망주'입니다.", example = "착한 아이")
    val verdict: String,
    @field:Schema(description = "선물을 받으면(65점 이상) true입니다. 재심은 없습니다.")
    val passed: Boolean,
    @field:JsonProperty("gift_eligible")
    @field:Schema(description = "올해 선물을 받는 착한 아이면 true, 받지 못하면 false입니다(응답 최상위 gift_eligible, passed와 같은 값). 화면의 착한 아이·나쁜 아이 표시를 이 값으로 고릅니다.")
    val giftEligible: Boolean,
    @field:Schema(description = "총점(점, 소수 둘째 자리). 점수 칩에 씁니다.", example = "73.73")
    val score: BigDecimal,
    @field:Schema(description = "선물 컷(점)", example = "65")
    val cut: Int,
    @field:JsonProperty("cut_distance")
    @field:Schema(description = "컷 거리 칩 표시. 부호를 늘 붙이고 소수 둘째 자리까지입니다.", example = "+8.73")
    val cutDistance: String,
    @field:JsonProperty("cut_distance_value")
    @field:Schema(description = "컷 거리 숫자(점). 컷 아래면 음수입니다.", example = "8.73")
    val cutDistanceValue: BigDecimal,
    @field:Schema(description = "구간 이름(배지)", example = "굴뚝에 걸쳐서 통과")
    val grade: String,
    @field:JsonProperty("grade_code")
    @field:Schema(description = "구간 코드", allowableValues = ["PREMIUM", "GIFT_DEPARTED", "SCRAPED_THROUGH", "ONE_STEP_SHORT", "OFF_LIST", "COAL"])
    val gradeCode: String,
    @field:JsonProperty("verdict_line")
    @field:Schema(description = "AI 한 줄. 작가 프롬프트 20판부터 28자 이하(그 전에는 24자 이하)이고, 19판부터 올해를 축하하는 한 줄 평입니다. 옛 결과는 더 길 수 있습니다.")
    val verdictLine: String,
    @field:JsonProperty("delivery_eta")
    @field:Schema(description = "재미용으로 시뮬레이션한 선물 도착 예정 시각(UTC). 실제 선물은 배송되지 않습니다. 화면에는 분 단위로 찍지 말고 delivery_label을 씁니다. 컷 아래이거나 순위 계산 전이면 null입니다.", format = "date-time", nullable = true)
    val deliveryEta: String?,
    @field:JsonProperty("delivery_label")
    @field:Schema(
        description = "선물 도착 표시(한국 시각, 서버가 만든 글). 2026-12-15부터 날짜·때 이름(0시 밤, 1~5시 새벽, 6~11시 오전, 12시 낮, 13~17시 오후, 18~20시 저녁, 21~23시 밤)·12시간제 시분을 씁니다(예: 12월 25일 새벽 2:24). " +
            "도착 시각은 재미용 시뮬레이션이라 실제 배송 예정처럼 읽히지 않게 하려는 것입니다. 그대로 찍습니다. delivery_eta가 null이면 null입니다.",
        nullable = true,
        example = "12월 25일 새벽",
    )
    val deliveryLabel: String?,
    @field:JsonProperty("rank_label")
    @field:Schema(
        description = "순위 표시(서버가 만든 글, 모든 카드에 같은 값). 상위 비율이 있으면 '전국 3등 · 상위 12%', 상위 비율이 없는 작은 모집단(100명 아래)이면 '참가자 4명 중 2등', 참가자 수도 모르면 '전국 3등', " +
            "순위 반영 전(ranking_pending)이면 '곧 나올 등수'입니다. 늘 있습니다.",
        example = "전국 3등 · 상위 12%",
    )
    override val rankLabel: String,
    @field:Schema(description = "도장 문구. 구간마다 다른 서버 상수입니다.", example = "겨우 실었다")
    val stamp: String,
    @field:Schema(description = "첫 박자 문구(서버 상수). 이 글 다음에 큰 글자(verdict)를 드러냅니다.", example = "착한 짓과 나쁜 짓을 달아 봤어요")
    val teaser: String,
    @field:JsonProperty("band_position")
    @field:Schema(description = "미니 컷 표에서 내 칸의 자리(0부터, 0이 가장 높은 구간)", example = "2")
    val bandPosition: Int,
    @field:ArraySchema(
        arraySchema = Schema(description = "미니 컷 표 여섯 칸(높은 구간부터). 예전 CUTLINE 카드의 표를 이 카드에 작게 그립니다."),
        schema = Schema(implementation = BandResponse::class),
    )
    val bands: BandResponses,
    @field:JsonProperty("delivery_note")
    @field:Schema(description = "컷 아래 덱의 배송 한 줄(서버 상수). 선물 덱이면 null이고, 그때는 delivery_label을 씁니다.", nullable = true, example = "선물은 내년 크리스마스로 예약됨")
    val deliveryNote: String?,
) : RecapCardResponse {
    companion object {
        private const val KIND = "VERDICT"

        fun from(card: RecapVerdictCard, top: RecapTopResult, scoreText: String): VerdictCardResponse = VerdictCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, top.topPercent, card.verdict,
            card.passed, card.giftEligible, card.score, card.cut, card.cutDistance, card.cutDistanceValue, card.grade, card.gradeCode, card.verdictLine,
            card.deliveryEta?.toString(), card.deliveryLabel, top.cardLabel(), card.stamp, card.teaser, card.bandPosition, BandResponses.from(card.bands),
            card.deliveryNote,
        )
    }
}
