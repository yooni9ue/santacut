package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapEvidenceCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "나쁜 짓 카드 · 점수 깎인 말(CUT, side NAUGHTY). 착한 짓 카드 뒤에 선물 덱은 최대 두 장, 컷 아래 덱(COAL)은 최대 세 장 들어갑니다. 본인 말풍선(없으면 통계 카드), 서버 칩, 상 이름 라벨, 한 줄, 보낸 시각(sent_at)을 싣습니다. 말풍선도 칩도 없는 카드는 서버가 뺍니다.")
data class CutCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "2")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["CUT"])
    override val kind: String,
    @field:Schema(description = "카드 가로 픽셀", example = "1080")
    override val width: Int,
    @field:Schema(description = "카드 세로 픽셀", example = "1920")
    override val height: Int,
    @field:JsonProperty("score_text")
    @field:Schema(description = "총점 표시", example = "73.73")
    override val scoreText: String,
    @field:Schema(description = "상단 바의 전국 순위. 순위 반영 전이면 null입니다.", nullable = true)
    override val rank: Int?,
    @field:JsonProperty("top_percent")
    @field:Schema(description = "상단 바의 상위 비율(%). 순위가 없거나 참가자가 100명 아래면 null이고, 그때 상단 바는 순위(전국 N등)만 씁니다.", nullable = true)
    override val topPercent: Int?,
    @field:JsonProperty("rank_label")
    @field:Schema(
        description = "상단 바 순위 표시(서버가 만든 글, 모든 카드에 같은 값). 상위 비율이 있으면 '전국 3등 · 상위 12%', 100명 아래 모집단이면 '참가자 4명 중 2등', " +
            "참가자 수를 모르면 '전국 3등'이고, 순위 반영 전(ranking_pending)이면 '곧 나올 등수'입니다. 늘 있습니다.",
        example = "전국 3등 · 상위 12%",
    )
    override val rankLabel: String,
    @field:Schema(description = "같은 쪽(나쁜 짓) 안 순번(1부터). 키커 '나쁜 짓 {n}'의 n입니다.", example = "1")
    val ordinal: Int,
    @field:Schema(description = "본인 말풍선. 서버가 원문에서 이름을 ○○로 가리고 전화번호·링크를 지운 뒤 20자에서 자른 것입니다. null이면 말풍선 없이 칩을 크게 찍는 통계 카드입니다.", nullable = true)
    val quote: String?,
    @field:JsonProperty("quote_masked")
    @field:Schema(description = "말풍선에서 이름을 ○○로 가렸는지. 참이면 화면이 '이름은 가렸어요'를 붙일 수 있습니다. 말풍선이 없으면 false입니다.", example = "false")
    val quoteMasked: Boolean,
    @field:JsonProperty("chip_text")
    @field:Schema(description = "서버 칩 글자. 숫자는 서버가 센 값입니다.", example = "'고마워' 0번")
    val chipText: String,
    @field:JsonProperty("chip_note")
    @field:Schema(
        description = "칩 아래에 붙는 비교 문구(서버 값). 방 집계가 있으면 같은 방과 견주고('방 평균의 2.4배', '이 방에선 나만 씀', 1:1은 '상대의 2.4배'), 없으면 기준 분포와 견줍니다('상위 8%급', '보통 사람의 2.4배', '하위 5%급'). 예: " +
            "'내 최다 입버릇', '말풍선 10개 중 1개꼴'. 견줄 근거가 없으면 null이고, 그때는 칩만 그립니다.",
        nullable = true,
        example = "말풍선 1,204개 중 0번",
    )
    val chipNote: String?,
    @field:Schema(description = "상 이름 꼴 라벨(8자 이하)", example = "감사품절상")
    val label: String,
    @field:Schema(description = "한 줄(50자 이하, 숫자 없음). 관찰 한 문장과 펀치·결과 한 문장을 마침표로 끊은 두 문장입니다. 옛 결과는 32자 이하이거나 한 박자일 수 있습니다. 서버 고정 문장이었으면 null입니다(18차).", nullable = true)
    val line: String?,
    @field:JsonProperty("dim_tag")
    @field:Schema(description = "영역 태그. 점수 장부라 리캡 덱에는 싣지 않아 늘 null입니다(옛 클라이언트 호환으로 필드만 남깁니다).", nullable = true, example = "협력 +")
    val dimTag: String?,
    @field:Schema(description = "쪽 키커(서버 상수). 쪽에 카드가 둘 이상이면 '나쁜 짓 1', '나쁜 짓 2'처럼 순번이 붙고, 한 장뿐이면 '나쁜 짓'입니다. 카드 위에 그대로 찍습니다. 2026-12-15 전에는 '산타 픽 · … 부문'이었습니다.", example = "나쁜 짓 1")
    val kicker: String,
    @field:Schema(description = "착한 짓·나쁜 짓 쪽(서버 값). CUT 카드는 늘 NAUGHTY입니다. 색·딱지·표시를 이 값으로 가릅니다.", allowableValues = ["NICE", "NAUGHTY"], example = "NAUGHTY")
    val side: String,
    @field:JsonProperty("sent_at")
    @field:Schema(
        description = "말풍선 줄을 보낸 한국 시각(yyyy-MM-dd HH:mm). 화면은 '3월 16일'처럼 날짜만 씁니다. 말풍선 없는 통계 카드, 시각을 모르는 줄, 2026-12-15 전에 저장한 결과면 null이고 그때는 날짜 줄을 그리지 않습니다.",
        nullable = true,
        example = "2026-03-16 13:56",
    )
    val sentAt: String?,
) : RecapCardResponse {
    companion object {
        private const val KIND = "CUT"

        fun from(card: RecapEvidenceCard, top: RecapTopResult, scoreText: String): CutCardResponse = CutCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, top.topPercent, top.cardLabel(), card.ordinal,
            card.quote, card.quoteMasked(), card.chipText, card.chipNote, card.label, card.line, card.dimTag, card.kicker, card.side.name, card.sentAt,
        )
    }
}
