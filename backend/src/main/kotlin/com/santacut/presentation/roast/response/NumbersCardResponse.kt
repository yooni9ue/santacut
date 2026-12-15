package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapNumbersCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(
    description = "숫자 카드(NUMBERS). 덱 맨 앞, 판정 카드보다 먼저 옵니다. 첫 박자 teaser 다음에 big_value를 크게 터뜨리고, comparison, streak_line, santa_aside를 차례로 보입니다. " +
        "값은 모두 서버가 조서 집계로 만든 것이고 AI 문장이 아닙니다. 조서 집계가 없는 결과에는 이 카드가 없습니다. 방 집계(room_*)는 개수만이고 이름·남의 말은 없습니다.",
)
data class NumbersCardResponse(
    @field:Schema(description = "카드 순서(0부터). 있으면 늘 0입니다.", example = "0")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["NUMBERS"])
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
    @field:Schema(description = "첫 박자 문구. 둘이 나눈 대화면 단톡방 대신 갠톡이라 씁니다.", example = "올해 단톡방에 보낸 말풍선은…")
    val teaser: String,
    @field:JsonProperty("message_count")
    @field:Schema(description = "올해 보낸 말풍선 수(사진·이모티콘 포함). 숫자가 올라가는 연출에만 쓰고 글은 big_value를 찍습니다.", example = "3412")
    val messageCount: Int,
    @field:JsonProperty("big_value")
    @field:Schema(description = "큰 숫자 표시(천 단위 쉼표와 단위)", example = "3,412개")
    val bigValue: String,
    @field:Schema(
        description = "비교 한 줄. 방 집계가 있으면 같은 방과 견줍니다: 단톡은 '방 평균의 2.4배 · 이 방 5명 중 1위', 방 평균 이상이면 '단톡 지분 41% · 이 방 6명 중 2위', 방 평균보다 적으면 '이 방 6명 중 5위 · 말은 아껴 씀'(방 순위는 늘 붙이고, 16차부터 상단 바 참가자 순위와 헷갈리지 않게 '이 방'을 붙입니다), " +
            "1:1은 '대화의 58%가 내 말'. 방 집계가 없는 옛 결과는 기준 분포와 견줘 '보통 사람의 N배'·'상위 N%급'이고, 보통보다 적게 보냈거나 견줄 수 없으면 null입니다.",
        nullable = true,
        example = "방 평균의 2.4배 · 이 방 5명 중 1위",
    )
    val comparison: String?,
    @field:JsonProperty("longest_streak_days")
    @field:Schema(description = "하루도 빠짐없이 말풍선을 보낸 가장 긴 연속 일수(하루 경계 새벽 5시). 이 값을 세기 전에 만든 결과면 null입니다.", nullable = true, example = "23")
    val longestStreakDays: Int?,
    @field:JsonProperty("streak_line")
    @field:Schema(description = "최장 연속 한 줄(20자 이하). longest_streak_days가 null이면 null입니다.", nullable = true, example = "최장 23일 연속 단톡 출근")
    val streakLine: String?,
    @field:JsonProperty("santa_aside")
    @field:Schema(
        description = "말풍선 수 구간별 산타 혼잣말(22자 이하). 방 집계가 있으면 방 안 자리로 구간을 정해(방 1위는 늘 많은 쪽) 서버 후보 가운데 참가자마다 하나를 고릅니다. " +
            "2026-12-02(16차)부터 말풍선 수·방 순위·지분·최장 연속 가운데 이 덱의 값을 하나 이상 짚어 숫자가 들 수 있습니다.",
        example = "3,412개, 조용할 틈을 안 줌",
    )
    val santaAside: String,
    @field:JsonProperty("room_member_count")
    @field:Schema(description = "방에서 한 번이라도 말한 사람 수(본인 포함, 2면 1:1). 방 집계가 없는 옛 결과면 null입니다.", nullable = true, example = "5")
    val roomMemberCount: Int?,
    @field:JsonProperty("room_rank")
    @field:Schema(description = "말풍선 수로 본 방 안 본인 순위(1부터, 같으면 같은 순위). 방 집계가 없으면 null입니다.", nullable = true, example = "1")
    val roomRank: Int?,
    @field:JsonProperty("room_share_percent")
    @field:Schema(description = "방 전체 말풍선 가운데 본인 몫(%, 반올림 0~100). 방 집계가 없으면 null입니다.", nullable = true, example = "41")
    val roomSharePercent: Int?,
    @field:Schema(
        description = "(2026-12-02 16차 추가) 보조 사실 줄. 0~3줄(2026-12-15부터 많아야 2줄)이고 줄마다 18자 이하이며 '이름 값' 꼴입니다(예: 이 방 5명 중 1위). 한 사실은 덱에서 두 장을 넘지 않습니다. 비었으면 빈 배열입니다.",
        example = "[\"이 방 5명 중 1위\", \"사진·이모티콘 42개\"]",
    )
    val details: List<String>,
    @field:Schema(
        description = "(2026-12-15 추가) 입버릇 TOP 5 순위 줄. 많이 친 순서이고 서버가 센 횟수입니다. 덱 도입부를 한 장으로 합치며 옛 HABIT 기록 카드의 ranking을 옮겼습니다. 입버릇이 세 개 미만이면 가장 많이 친 입버릇 한 줄이고, 입버릇 기록이 없으면 빈 배열입니다.",
        example = "[\"'ㄱㄱ' 24번\", \"'ㅇㅋ' 17번\", \"'ㅋㅋ' 12번\"]",
    )
    val ranking: List<String>,
    @field:JsonProperty("peak_line")
    @field:Schema(
        description = "(2026-12-15 추가) 가장 많이 보낸 시간대 한 줄(시간대 큰 값과 설명, ' · '로 잇습니다). 옛 TIME 기록 카드의 big_value와 caption입니다. 시간대 기록이 없으면 null입니다.",
        nullable = true,
        example = "새벽 2시 · 남들 잘 때 제일 말 많았음",
    )
    val peakLine: String?,
    @field:Schema(description = "(2026-12-15 추가) 시간대 막대 그래프(bar24). 시간대 기록이 없거나 옛 집계면 null입니다.", nullable = true)
    val chart: StatChartResponse?,
) : RecapCardResponse {
    companion object {
        private const val KIND = "NUMBERS"

        fun from(card: RecapNumbersCard, top: RecapTopResult, scoreText: String): NumbersCardResponse = NumbersCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, top.topPercent, top.total,
            top.cardLabel(), card.teaser, card.messageCount, card.bigValue, card.comparison, card.longestStreakDays, card.streakLine, card.santaAside,
            card.roomMemberCount, card.roomRank, card.roomSharePercent, card.details, card.ranking, card.peakLine,
            card.chart?.let(StatChartResponse::from),
        )
    }
}
