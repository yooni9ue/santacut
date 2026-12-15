package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents

/**
 * 저장하는 팩폭 결과(roasts.content_json). 리캡 덱의 판정 한 줄, 근거 카드, 결론 카드 문장과 출처를 담는다.
 * 원문은 담지 않고, 근거로 고른 본인 줄만 이름을 가리고 20자 안으로 자른 말풍선 표시로 담는다. 상대 말은 담지 않는다.
 *
 * 작가 프롬프트 1~4판으로 저장한 옛 결과도 읽는다. 그때 필드(title, verdict_mild, letter, story 등)는 모르는 필드로 넘기고,
 * 짝([legacyPairs])의 칩만 [forDeck]이 통계 카드로 옮긴다. 옛 결과에는 [conclusion]이 없다.
 *
 * @property verdict 쓸 때의 판정 key(gift, coal)
 * @property verdictLine 판정 카드의 한 줄
 * @property evidence 근거 카드. 옛 결과면 비어 있다.
 * @property conclusion 결론 카드 문장. 옛 결과면 null이다.
 * @property legacyPairs 옛 결과의 짝. 새 결과는 null이라 저장하지 않는다.
 * @property shortReplier 짧은 답이나 'ㅇㅇ'이 넉넉히 많다는 근거가 있으면 true다([RoastBrief.shortReplier]). 'ㅇㅇ만 치는 애' 유형은 이 근거가 있을 때만 붙인다.
 * 근거가 없거나 이 필드 전에 저장한 결과면 null이라 저장하지 않는다.
 * @property groupChat 여럿이 나눈 대화면 true, 둘이 나눈 대화(1:1)면 false다. 결론 카드 친구 소환 문구를 대화 종류에 맞춘다. 모르거나 이 필드 전에 저장한 결과면 null이다.
 * @property cutDropped 선물 덱에서 말풍선 없는 항목 점수 깎인 말을 바꿀 버릇 칩이 없어 일부러 뺐으면 true다(12차, [RoastBrief.finishedDeck]). 조회 때 깎인 말을 다시 채우지 않는다.
 * 그 밖에는 null이라 저장하지 않는다.
 * @property spares 착한 짓·나쁜 짓 한쪽이 덱에서 비면 채울 서버 카드 후보([RoastBrief.sideSpares], 2026-12-15). 저장할 때 본인 말풍선까지 붙여 두고,
 * 이 필드 전에 저장한 결과면 null이라 조회 때 조서 집계로 다시 만든다([withSpares]). 저장 JSON 키는 spare_evidence다.
 * @property phraseFirsts 입버릇마다 처음 쓴 본인 말풍선 표시(이슈 #232, 근거 카드와 같은 가림·자르기). 없거나 이 필드 전에 저장한 결과면 null이라 저장하지 않는다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class RoastContent(
    val verdict: String,
    @JsonProperty("verdict_line") val verdictLine: RoastText,
    val evidence: RoastEvidences = RoastEvidences.EMPTY,
    val conclusion: RoastConclusion? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("pairs") val legacyPairs: RoastPairs? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("short_replier") val shortReplier: Boolean? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("group_chat") val groupChat: Boolean? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("cut_dropped") val cutDropped: Boolean? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("phrase_firsts") val phraseFirsts: PhraseFirstQuotes? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("spare_evidence") val spares: RoastEvidences? = null,
) {
    /** 'ㅇㅇ만 치는 애' 유형의 근거가 있는지. */
    fun isShortReplier(): Boolean = shortReplier == true

    /** 지금 덱 형식(작가 프롬프트 5판 이후)으로 쓴 결과인지. */
    fun isCurrent(): Boolean = conclusion != null

    /** 지금 형식이고 작가가 쓴 문장이 하나라도 있는지. 모두 대체 문장이거나 옛 결과면 거짓이다. */
    fun hasAiText(): Boolean = isCurrent() && fallbackCount() < 1 + evidence.size() + (conclusion?.textCount() ?: 0)

    /** 대체 문장으로 채운 문장 수. 로그에는 이 수와 필드 이름만 남긴다. */
    fun fallbackCount(): Int = verdictLine.fallbackCount() + evidence.fallbackCount() + (conclusion?.fallbackCount() ?: 0)

    /** 근거 카드 칩에 비교 문구가 없으면 사실 후보 [facts]로 채운 내용([RoastEvidences.withChipNotes]). */
    fun withChipNotes(facts: RoastFacts): RoastContent = copy(evidence = evidence.withChipNotes(facts))

    /**
     * 칩 쪽 규칙을 지금 사실 후보 [facts]의 방향으로 다시 건 내용([RoastEvidences.withinPolarity]). 저장 뒤 방향을 바꾼 칩('물음표 살포율'을 2026-12-15에 나쁜 쪽으로 옮겼다)이
     * 옛 결과의 착한 짓 카드에 남아 있으면 근거 카드와 서버 카드 후보에서 뺀다.
     */
    fun withinPolarity(facts: RoastFacts): RoastContent = copy(evidence = evidence.withinPolarity(facts), spares = spares?.withinPolarity(facts))

    /** 서버 카드 후보가 없으면(이 필드 전에 저장한 결과) [build]로 만든 후보를 채운 내용. 이미 있으면 그대로다. */
    fun withSpares(build: (RoastEvidences) -> RoastEvidences): RoastContent = if (spares != null) this else copy(spares = build(evidence))

    /**
     * 덱에 실을 내용. 옛 결과면 짝의 칩으로 통계 카드를 만들고 구간별 대체 결론을 붙인다.
     * 어느 쪽이든 판정 [gift]의 종류별 상한으로 자르고 항목 점수 [dimensions] 통계 카드로 최소 장수를 채운다.
     * 산타의 한마디가 없는 결론(이 필드 전에 저장한 결과)은 대표 칩의 버릇으로 만든 대체 한마디([RoastFallback.memoOf])로 채운다.
     */
    fun forDeck(gift: GiftVerdict, dimensions: ScoreComponents, fallback: RoastFallback): RoastContent {
        val current = if (isCurrent()) this else upgraded(gift, fallback)
        val conclusion = current.conclusion?.let { found ->
            found.withMemo { RoastText(fallback.memoOf(found.heroChipKey, found.heroChip, MEMO_SEED, listOfNotNull(found.heroChip?.label)), RoastSource.FALLBACK) }
        }
        val evidence = current.evidence.completedFor(gift.passed, dimensions, fallback, requireGiftCut = cutDropped != true)
        return current.copy(evidence = evidence, conclusion = conclusion, legacyPairs = null)
    }

    private fun upgraded(gift: GiftVerdict, fallback: RoastFallback): RoastContent {
        val chips = legacyPairs?.chipFacts() ?: RoastChipFacts.EMPTY
        val evidence = chips.fallbackEvidence(if (gift.passed) LEGACY_GIFT_SLOTS else LEGACY_COAL_SLOTS, fallback)
        return RoastContent(verdict, verdictLine, evidence, fallback.conclusionOf(gift.grade(), evidence.hero(), plain = false))
    }

    companion object {
        /** 저장한 결과에 산타의 한마디를 채울 때 쓰는 시드. 조회마다 같은 문장이 나오게 고정한다. */
        private const val MEMO_SEED = 0
        private val LEGACY_GIFT_SLOTS = RoastSlots(3, 0, 0)
        private val LEGACY_COAL_SLOTS = RoastSlots(0, 3, 1)

        /** 저장한 JSON을 읽을 수 없을 때 쓰는 구간별 대체 내용. 리캡 조회가 옛 데이터로 실패하지 않게 한다. */
        fun fallbackOf(gift: GiftVerdict, fallback: RoastFallback): RoastContent {
            val band = fallback.bandOf(gift.grade())
            return RoastContent(gift.key(), RoastText(band.verdictLine(plain = false), RoastSource.FALLBACK), RoastEvidences.EMPTY,
                fallback.conclusionOf(gift.grade(), null, plain = false))
        }
    }
}
