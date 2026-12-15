package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapPersonaCard
import com.santacut.application.roast.result.RecapTopResult
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

@Schema(
    description = "캐릭터 카드(PERSONA, 올해의 단톡 캐릭터). 근거 카드 다음, 판정 앞에 한 장 들어갑니다. 칭호, 캐릭터 한 줄, 서버가 기록에서 뽑은 특징 세 줄, 산타 유형, 대표 말풍선을 싣습니다. " +
        "조서 집계가 없는 옛 결과처럼 특징도 한 줄도 없으면 이 카드는 빠집니다.",
)
data class PersonaCardResponse(
    @field:Schema(description = "카드 순서(0부터)", example = "6")
    override val index: Int,
    @field:Schema(description = "카드 종류", allowableValues = ["PERSONA"])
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
    @field:Schema(description = "키커(서버 상수). 둘이 나눈 대화면 '올해의 갠톡 캐릭터'입니다.", example = "올해의 단톡 캐릭터")
    val kicker: String,
    @field:Schema(description = "밈형 칭호(8자 이하, 결론 카드와 같은 값)", example = "레전드 자칭왕")
    val title: String,
    @field:JsonProperty("persona_line")
    @field:Schema(
        description = "캐릭터 한 줄(12~30자). 작가 프롬프트 19판부터 AI 문장으로 채우고, AI 문장이 없거나 검증에 떨어졌으면 2026-12-02(16차)부터 특징 traits를 엮은 서버 한 줄입니다(예: 'ㅋㅎ 639개에 최고 9연타까지, 숫자로 남긴 한 해.'). 실제로는 늘 있지만 옛 응답 호환으로 nullable입니다.",
        nullable = true,
        example = "설명은 길게 하고 답장은 '오키'로 닫는 사람.",
    )
    val personaLine: String?,
    @field:ArraySchema(
        arraySchema = Schema(description = "특징(서버가 기록·숫자 카드에서 뽑은 것, 0~3줄, 한 줄 12자 이하). 숫자가 들어 있습니다."),
        schema = Schema(implementation = String::class, example = "밤 11시 출몰"),
    )
    val traits: List<String>,
    @field:JsonProperty("archetype_code")
    @field:Schema(description = "산타 유형 코드(결론 카드와 같은 값)")
    val archetypeCode: String,
    @field:JsonProperty("archetype_name")
    @field:Schema(description = "산타 유형 이름(결론 카드와 같은 값)")
    val archetypeName: String,
    @field:JsonProperty("type_percent")
    @field:Schema(description = "같은 유형 참가자 비율(%, 결론 카드와 같은 값). 참가자가 모자라면 null입니다.", nullable = true)
    val typePercent: Int?,
    @field:JsonProperty("hero_quote")
    @field:Schema(description = "대표 본인 말풍선(이름 가림, 20자 이하). 없으면 null입니다.", nullable = true)
    val heroQuote: String?,
    @field:JsonProperty("hero_chip_text")
    @field:Schema(description = "대표 칩 글자. 없으면 null입니다.", nullable = true)
    val heroChipText: String?,
    @field:JsonProperty("rarity_line")
    @field:Schema(
        description = "희귀도 줄(서버 값). 순위 계산에 든 참가자 수와 같은 유형 비율(type_percent)이 모두 있을 때만 '참가자 1,204명 중 12%가 같은 유형'으로 오고, 아니면 null입니다. 지어낸 비율은 없습니다.",
        nullable = true,
        example = "참가자 1,204명 중 12%가 같은 유형",
    )
    val rarityLine: String?,
) : RecapCardResponse {
    companion object {
        private const val KIND = "PERSONA"

        fun from(card: RecapPersonaCard, top: RecapTopResult, scoreText: String): PersonaCardResponse = PersonaCardResponse(
            card.index, KIND, RecapCardResponse.WIDTH, RecapCardResponse.HEIGHT, scoreText, top.rank, top.topPercent, top.cardLabel(), card.kicker,
            card.title, card.personaLine, card.traits, card.archetypeCode, card.archetypeName, card.archetypeSharePercent, card.heroQuote, card.heroChipText,
            card.rarityLine,
        )
    }
}
