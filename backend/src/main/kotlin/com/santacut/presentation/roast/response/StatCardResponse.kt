package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapStatCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(
    description = "기록 카드(STAT). NUMBERS 뒤, 근거 카드 앞에 최대 5장 옵니다(덱이 11장, 말풍선 300개 아래면 9장을 넘지 않는 만큼만, STYLE은 지표가 다르면 두 장일 수 있음). stat마다 올해의 기록 하나를 같은 모양으로 담습니다. " +
        "첫 박자 teaser 다음에 big_value를 reveal 연출로 터뜨리고 caption, comparison, secondary_line, ranking(HABIT), details, santa_aside를 차례로 보입니다. " +
        "값은 모두 서버가 조서 집계로 만든 것이고 AI 문장이 아닙니다. 모르는 stat 값이 와도 같은 모양으로 그립니다.",
)
data class StatCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "1")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["STAT"])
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
    @field:Schema(description = "상단 바의 상위 비율(%, 1~100). 순위가 없거나 참가자가 100명 아래면 null입니다.", nullable = true, example = "38")
    override val topPercent: Int?,
    @field:Schema(description = "그 순위 계산의 참가자 수. 순위가 없으면 null입니다.", nullable = true)
    val total: Long?,
    @field:JsonProperty("rank_label")
    @field:Schema(description = "순위 표시(서버가 만든 글). 모든 카드에 같은 값이고, 순위 반영 전이면 '곧 나올 등수'입니다. 늘 있습니다.", example = "전국 3등 · 상위 12%")
    override val rankLabel: String,
    @field:Schema(
        description = "기록 종류. TIME(가장 많이 보낸 시), HABIT(입버릇·ㅋ·이모지), DAYS(가장 불탄 날이나 출석 일수), STYLE(가장 튀는 말투 지표). " +
            "앞으로 값이 늘 수 있으니 모르는 값도 같은 모양으로 그립니다.",
        example = "TIME",
    )
    val stat: String,
    @field:JsonProperty("metric_key")
    @field:Schema(description = "카드가 말하는 지표 key(분석·중복 확인용, 화면에 찍지 않음). 입버릇이면 phrase_로 시작합니다.", example = "peak_hour")
    val metricKey: String,
    @field:Schema(description = "첫 박자 문구(20자 이하, …로 끝남)", example = "올해 가장 자주 출몰한 시간은…")
    val teaser: String,
    @field:JsonProperty("big_value")
    @field:Schema(description = "큰 값(10자 이하, 단위까지 서버가 붙임)", example = "밤 11시")
    val bigValue: String,
    @field:Schema(description = "큰 값 아래 한 줄(22자 이하). 덱 값(시각·횟수·달)을 품은 한 줄이 없으면 null입니다(18차).", nullable = true, example = "3월의 어느 날이었음")
    val caption: String?,
    @field:Schema(
        description = "비교(14자 이하). 카드에 찍힌 숫자와 같은 수로 서버가 계산합니다(방 평균의 N배, 이 방에선 나만 씀, 상대의 N배, 상대는 0번, 보통 사람의 N배, 상위 N%급, 내 평소의 N배, 100명 중 N명꼴, 말풍선 N개 중 1개꼴). " +
            "방 집계가 있으면 같은 방과, 없으면 기준 분포와 견주고 기준 분포 비교는 늘 '보통 사람의'라 씁니다. 정직하게 말할 거리가 없으면 null입니다. TIME은 늘 null이고 비교는 secondary_line 안에 있습니다. 배수로 말할 수 있으면 늘 배수이고, 비율은 5%급보다 세게 말하지 않습니다.",
        nullable = true,
        example = "방 평균의 4.9배",
    )
    val comparison: String?,
    @field:JsonProperty("secondary_line")
    @field:Schema(description = "숫자가 든 사실 한 줄(24자 이하). 없으면 null입니다.", nullable = true, example = "새벽 비율 31% · 상위 4%급")
    val secondaryLine: String?,
    @field:JsonProperty("santa_aside")
    @field:Schema(
        description = "산타 혼잣말(22자 이하). 서버 후보 가운데 참가자마다 하나를 고르고, 한 덱 안에서 겹치지 않습니다. 2026-12-02(16차)부터 늘 이 덱의 값(시각, 입버릇, 횟수, 달 등)을 하나 이상 짚어 숫자가 들 수 있습니다.",
        example = "하루 정산은 늘 밤 11시에 함",
    )
    val santaAside: String,
    @field:Schema(description = "막대 그래프. TIME은 bar24, DAYS는 bar12이고 다른 종류나 옛 집계면 null입니다.", nullable = true)
    val chart: StatChartResponse?,
    @field:Schema(description = "big_value 연출 힌트. 모르는 값이면 연출 없이 그립니다.", allowableValues = ["COUNT_UP", "SLOT", "FLIP"], example = "SLOT")
    val reveal: String,
    @field:JsonProperty("secondary_metric_key")
    @field:Schema(description = "secondary_line이 말하는 다른 지표 key(분석·중복 확인용, 화면에 찍지 않음). TIME의 새벽·주말 비율 등이고 없으면 null입니다.", nullable = true, example = "night_ratio")
    val secondaryMetricKey: String?,
    @field:Schema(
        description = "(2026-12-02 16차 추가) 보조 사실 줄. 0~3줄이고 줄마다 18자 이하이며 '이름 값' 꼴입니다(예: 제일 바쁜 달 8월 · 40개). 한 사실은 덱에서 두 장을 넘지 않습니다. 비었으면 빈 배열입니다.",
        example = "[\"제일 바쁜 달 8월 · 40개\", \"주말 비율 41%\"]",
    )
    val details: List<String>,
    @field:Schema(
        description = "(2026-12-02 16차 추가) HABIT 입버릇 카드의 TOP 5 순위 줄. 많이 친 순서이고 첫 줄이 big_value의 입버릇입니다. 입버릇이 세 개 미만이거나 HABIT이 아니면 빈 배열입니다.",
        example = "[\"'빨리' 41번\", \"'ㄱㄱ' 23번\", \"'뭐임' 12번\"]",
    )
    val ranking: List<String>,
) : RecapCardResponse {
    companion object {
        private const val KIND = "STAT"

        fun from(card: RecapStatCard, top: RecapTopResult, scoreText: String): StatCardResponse = StatCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, top.topPercent, top.total, top.cardLabel(),
            card.stat, card.metricKey, card.teaser, card.bigValue, card.caption, card.comparison, card.secondaryLine, card.santaAside,
            card.chart?.let(StatChartResponse::from), card.reveal, card.secondaryMetricKey, card.details, card.ranking,
        )
    }
}
