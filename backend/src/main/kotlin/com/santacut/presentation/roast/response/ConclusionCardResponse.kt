package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapConclusionCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

@Schema(
    description = "결론 카드(CONCLUSION). 덱의 마지막 장이자 공유 기본 카드입니다. 구간 이름(가장 큰 글자), 칭호·산타 유형, 대표 말풍선과 칩, 마지막 한 줄, " +
        "점수·컷 거리·상위 비율 칩과 미니 컷 표, 친구 소환 고정문과 해시태그를 싣습니다.",
)
data class ConclusionCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "7")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["CONCLUSION"])
    override val kind: String,
    @field:Schema(description = "카드 가로 픽셀", example = "1080")
    override val width: Int,
    @field:Schema(description = "카드 세로 픽셀", example = "1920")
    override val height: Int,
    @field:JsonProperty("score_text")
    @field:Schema(description = "총점 표시. 점수 칩에 씁니다.", example = "73.73")
    override val scoreText: String,
    @field:Schema(description = "상단 바의 전국 순위. 순위 반영 전이면 null입니다.", nullable = true)
    override val rank: Int?,
    @field:JsonProperty("top_percent")
    @field:Schema(description = "상단 바와 칩의 상위 비율(%). 순위가 없거나 참가자가 100명 아래면 null이고, 그때 상단 바는 순위(전국 N등)만 씁니다.", nullable = true)
    override val topPercent: Int?,
    @field:JsonProperty("rank_label")
    @field:Schema(
        description = "상단 바 순위 표시(서버가 만든 글, 모든 카드에 같은 값). 상위 비율이 있으면 '전국 3등 · 상위 12%', 100명 아래 모집단이면 '참가자 4명 중 2등', " +
            "참가자 수를 모르면 '전국 3등'이고, 순위 반영 전(ranking_pending)이면 '곧 나올 등수'입니다. 늘 있습니다.",
        example = "전국 3등 · 상위 12%",
    )
    override val rankLabel: String,
    @field:Schema(description = "판정 큰 글자(배지)", example = "착한 아이")
    val verdict: String,
    @field:Schema(description = "선물이면 true입니다. GIFT는 금색, COAL은 밤하늘(남색) 톤으로 그립니다.")
    val passed: Boolean,
    @field:JsonProperty("gift_eligible")
    @field:Schema(description = "올해 선물을 받는 착한 아이면 true, 받지 못하면 false입니다(응답 최상위 gift_eligible, passed와 같은 값). 화면의 착한 아이·나쁜 아이 표시를 이 값으로 고릅니다.")
    val giftEligible: Boolean,
    @field:JsonProperty("delivery_label")
    @field:Schema(
        description = "선물 도착 표시(한국 시각, 서버가 만든 글). 판정 카드(VERDICT)의 delivery_label과 같은 값이고 그대로 찍습니다. 컷 아래이거나 순위 계산 전이면 null입니다.",
        nullable = true,
        example = "12월 25일 새벽",
    )
    val deliveryLabel: String?,
    @field:Schema(description = "구간 이름. 덱에서 가장 큰 글자입니다.", example = "굴뚝에 걸쳐서 통과")
    val grade: String,
    @field:JsonProperty("grade_code")
    @field:Schema(description = "구간 코드", allowableValues = ["PREMIUM", "GIFT_DEPARTED", "SCRAPED_THROUGH", "ONE_STEP_SHORT", "OFF_LIST", "COAL"])
    val gradeCode: String,
    @field:JsonProperty("band_tag")
    @field:Schema(description = "해시태그 낱말. 화면은 '#산타컷 #' 뒤에 붙입니다.", example = "걸쳐서통과")
    val bandTag: String,
    @field:JsonProperty("band_position")
    @field:Schema(description = "미니 컷 표에서 내 칸의 자리(0부터, 0이 가장 높은 구간)", example = "2")
    val bandPosition: Int,
    @field:Schema(description = "밈형 칭호(8자 이하, AI 또는 구간별 대체 문장)", example = "턱걸이 장인")
    val title: String,
    @field:JsonProperty("archetype_code")
    @field:Schema(description = "산타 유형 코드")
    val archetypeCode: String,
    @field:JsonProperty("archetype_name")
    @field:Schema(description = "산타 유형 이름. 칭호 옆에 '칭호 · 유형'으로 씁니다.")
    val archetypeName: String,
    @field:JsonProperty("type_percent")
    @field:Schema(description = "같은 유형 참가자 비율(%). 참가자가 모자라면 null이고, 그때는 칩을 빼고 그립니다.", nullable = true)
    val typePercent: Int?,
    @field:JsonProperty("hero_quote")
    @field:Schema(description = "대표 본인 말풍선(이름 가림, 20자 이하). 근거 카드와 같아도 됩니다. 없으면 null입니다.", nullable = true)
    val heroQuote: String?,
    @field:JsonProperty("hero_chip_text")
    @field:Schema(description = "대표 칩 글자. 없으면 null입니다.", nullable = true)
    val heroChipText: String?,
    @field:JsonProperty("final_line")
    @field:Schema(description = "마지막 한 줄. 작가 글은 22자 이하이고, 순위 자리가 있으면 서버가 rank_label과 같은 순위(예: 참가자 4명 중 2등, 전국 3등)로 채워 30자 안팎까지 길어질 수 있습니다. 순위 반영 전에는 곧 나올 등수가 들어갑니다.")
    val finalLine: String,
    @field:JsonProperty("santa_memo")
    @field:Schema(
        description = "산타의 한마디(40자 이하, 숫자 없음). 대표 버릇을 받아 한 해를 묶는 장난스러운 맺음말입니다. AI 문장이거나 대표 버릇으로 만든 서버 대체 문장이고, " +
            "서버 대체 문장이었거나 덱 되풀이 상한이 뺐으면 null입니다(18차). 손글씨 메모처럼 그립니다.",
        nullable = true,
        example = "내년에도 물음표 살포 보이면 산타가 제일 먼저 답장한다.",
    )
    val santaMemo: String?,
    @field:JsonProperty("cut_distance")
    @field:Schema(description = "컷 거리 칩 표시", example = "+8.73")
    val cutDistance: String,
    @field:JsonProperty("friend_call")
    @field:Schema(description = "친구 소환 문구(서버 문구). 판정(선물·컷 아래)과 대화 종류(여럿·둘)마다 후보를 두고 참가자마다 하나를 고릅니다. 예: '우리 방에서 나보다 착한 애 나와', 둘이 나눈 대화면 '너도 해 보고 몇 등인지 알려 줘'.")
    val friendCall: String,
    @field:ArraySchema(
        arraySchema = Schema(
            description = "요약 칸(0~6칸, 서버 값, 2026-12-02 16차에 4칸에서 6칸으로 늘림). 말풍선 수, 기록 카드 큰 값(덱에 싣지 못한 기록 포함), 최장 연속 일수 순입니다. 2×2 격자로 그립니다. 조서 집계가 없는 결과면 빈 배열입니다.",
        ),
        schema = Schema(implementation = HighlightResponse::class),
    )
    val highlights: HighlightResponses,
    @field:JsonProperty("best_nice")
    @field:Schema(
        description = "올해의 착한 짓 칸. 덱의 첫 착한 짓 카드(REASON·KEEP)의 label·quote·chip_text입니다. 덱에 착한 짓 카드가 없으면 null이고, 화면은 '착한 짓 · 산타가 못 찾았어요'를 씁니다.",
        nullable = true,
    )
    val bestNice: SidePickResponse?,
    @field:JsonProperty("worst_naughty")
    @field:Schema(
        description = "올해의 나쁜 짓 칸. 덱의 첫 나쁜 짓 카드(CUT)의 label·quote·chip_text입니다. 덱에 나쁜 짓 카드가 없으면 null이고, 화면은 '나쁜 짓 · 산타가 못 찾았어요'를 씁니다.",
        nullable = true,
    )
    val worstNaughty: SidePickResponse?,
    @field:JsonProperty("top_nice")
    @field:ArraySchema(
        arraySchema = Schema(
            description = "착한 짓 요약 목록(0~3개, 2026-12-15 추가). 덱의 착한 짓 카드(REASON·KEEP)의 label·quote·chip_text를 덱 순서로 싣습니다. 보통 첫 값이 best_nice와 같습니다. 착한 짓 카드가 없으면 빈 배열입니다.",
        ),
        schema = Schema(implementation = SidePickResponse::class),
    )
    val topNice: List<SidePickResponse>,
    @field:JsonProperty("top_naughty")
    @field:ArraySchema(
        arraySchema = Schema(
            description = "나쁜 짓 요약 목록(0~3개, 2026-12-15 추가). 덱의 나쁜 짓 카드(CUT)의 label·quote·chip_text를 덱 순서로 싣습니다. 보통 첫 값이 worst_naughty와 같습니다. 나쁜 짓 카드가 없으면 빈 배열입니다.",
        ),
        schema = Schema(implementation = SidePickResponse::class),
    )
    val topNaughty: List<SidePickResponse>,
) : RecapCardResponse {
    companion object {
        private const val KIND = "CONCLUSION"

        fun from(card: RecapConclusionCard, top: RecapTopResult, scoreText: String): ConclusionCardResponse = ConclusionCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, top.topPercent, top.cardLabel(), card.verdict,
            card.passed, card.giftEligible, card.deliveryLabel, card.grade, card.gradeCode, card.bandTag, card.bandPosition, card.title, card.archetypeCode, card.archetypeName,
            card.archetypeSharePercent, card.heroQuote, card.heroChipText, card.finalLine, card.santaMemo, card.cutDistance,
            card.friendCall, HighlightResponses.from(card.highlights), card.bestNice?.let(SidePickResponse::from), card.worstNaughty?.let(SidePickResponse::from),
            card.topNice.map(SidePickResponse::from), card.topNaughty.map(SidePickResponse::from),
        )
    }
}
