package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 저장한 결론 카드 문장. 칭호와 마지막 한 줄은 작가 문장이거나 구간별 대체 문장이고, 대표 말풍선과 칩은 서버가 채운다.
 * 대표 말풍선과 칩은 근거 카드에서 이미 쓴 것이어도 된다(덱 안 재사용 금지의 유일한 예외).
 *
 * @property title 밈형 칭호(8자 이하)
 * @property heroLineId 대표 본인 줄 번호. 본인 말이 없으면 null이다.
 * @property heroChipKey 대표 칩 key. 칩 후보가 없으면 null이다.
 * @property heroQuote 대표 말풍선(이름 가림, 20자 이하). 없으면 null이다.
 * @property heroChip 대표 칩 값. 없으면 null이다.
 * @property finalLine 마지막 한 줄(22자 이하, 숫자 없음)
 * @property santaMemo 산타의 한마디(40자 이하, 숫자 없음). 대표 버릇을 받아 한 해를 묶는 장난스러운 맺음말이다. 작가 문장이거나 대표 버릇으로 만든 대체 문장이고,
 * 이 필드 전에 저장한 결과면 null이다(덱에 실을 때 대체 문장으로 채운다, [RoastContent.forDeck]).
 * @property personaLine 캐릭터 카드 한 줄(올해의 단톡 캐릭터 설명). 이 필드를 쓰는 작가 프롬프트 전에 저장한 결과면 null이고, 그때 캐릭터 카드는 칭호와 특징만 싣는다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class RoastConclusion(
    val title: RoastText,
    @JsonProperty("hero_line_id") val heroLineId: Int?,
    @JsonProperty("hero_chip_key") val heroChipKey: String?,
    @JsonProperty("hero_quote") val heroQuote: String?,
    @JsonProperty("hero_chip") val heroChip: RoastChip?,
    @JsonProperty("final_line") val finalLine: RoastText,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("santa_memo") val santaMemo: RoastText? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("persona_line") val personaLine: RoastText? = null,
) {
    /** 대체 문장으로 채운 문장 수(칭호, 마지막 한 줄, 산타의 한마디, 캐릭터 한 줄). */
    fun fallbackCount(): Int = title.fallbackCount() + finalLine.fallbackCount() + (santaMemo?.fallbackCount() ?: 0) + (personaLine?.fallbackCount() ?: 0)

    /** 문장 수. 칭호와 마지막 한 줄에 산타의 한마디·캐릭터 한 줄이 있으면 하나씩 더한다. */
    fun textCount(): Int = BASE_TEXTS + listOfNotNull(santaMemo, personaLine).size

    /** 대표 말·대표 칩을 작가 결론 [draft]의 것으로 바꾼 결론. 말풍선 표시와 칩 값은 [brief]에서 서버가 채운다. */
    fun withHero(draft: ConclusionDraft, brief: RoastBrief): RoastConclusion = copy(
        heroLineId = draft.heroLineId, heroChipKey = draft.heroChipKey,
        heroQuote = draft.heroLineId?.let(brief::quoteOf), heroChip = draft.heroChipKey?.let(brief::chipOf),
    )

    /** 산타의 한마디가 없으면 [memo]로 채운 결론. 이미 있으면 그대로다. */
    fun withMemo(memo: () -> RoastText): RoastConclusion = if (santaMemo != null) this else copy(santaMemo = memo())

    companion object {
        /** 늘 있는 문장 수(칭호, 마지막 한 줄). */
        private const val BASE_TEXTS = 2
    }
}
