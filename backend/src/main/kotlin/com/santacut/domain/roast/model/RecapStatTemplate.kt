package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.dossier.model.TemplateSeed

/**
 * 기록 카드 한 변형의 문구 후보(recap/stats.json의 templates 값 하나).
 * 첫 박자·큰 값·덧붙는 사실은 앞 후보부터 맞는 것을 쓰고, 한 줄과 산타 혼잣말은 참가자 시드로 고른다.
 * 큰 값이 첫 후보로 상한에 들지 않아 줄인 꼴(예: 횟수 없이 `'메리크리스마스'`)로 내려가면, 빠진 값을 싣는 [shortSecondaries]를 덧붙는 사실로 먼저 쓴다.
 *
 * @property label 요약 칸 이름(결론 카드 highlights의 label, 예: 출몰, 입버릇)
 * @property traits 캐릭터 카드 특징 후보(예: `{hour} 출몰`). 채운 글이 [RecapStat.MAX_TRAIT_LENGTH]자를 넘으면 다음 후보, 다 넘으면 큰 값을 쓴다.
 * @property highlights 요약 칸 값 후보(숫자가 든 값). 없으면 큰 값을 쓴다. 큰 값에 횟수가 없는 변형(예: 입버릇만 크게 찍는 변형)이 횟수가 든 값을 요약 칸에 싣게 한다.
 * @property shortSecondaries 큰 값이 줄인 꼴일 때의 덧붙는 사실 후보(예: `올해 {count} 침`). 없으면 비운다.
 */
data class RecapStatTemplate(
    val label: String,
    val traits: RecapStatLines,
    val teaser: RecapStatLines,
    val big: RecapStatLines,
    val captions: RecapStatLines,
    @JsonProperty("secondary") val secondaries: RecapStatLines,
    val asides: RecapStatLines,
    val highlights: RecapStatLines = RecapStatLines(emptyList()),
    @JsonProperty("secondary_short") val shortSecondaries: RecapStatLines = RecapStatLines(emptyList()),
) {
    /**
     * [draft]의 슬롯으로 문구를 채워 카드 값을 만든다. 상한 안에 채울 수 있는 첫 박자·큰 값·한 줄·혼잣말이 없으면 null이라 카드를 뺀다.
     * 한 줄과 혼잣말은 [accepts](덱 숫자와 거꾸로인 방향 말이 없는지, [DirectionWord])를 통과한 후보에서 고른다.
     * 한 줄은 덱 값 슬롯을 품은 후보만 쓰고 없으면 null이라 싣지 않는다. 혼잣말은 덱 값 슬롯을 가장 많이 품은 후보에서 고른다(18차, [RecapStatLines.pickWithData]).
     */
    fun render(draft: RecapStatDraft, seed: TemplateSeed, accepts: (String) -> Boolean = { true }): RecapStat? {
        val slots = draft.slots
        val teaserText = teaser.firstFilled(slots, RecapStat.MAX_TEASER_LENGTH) ?: return null
        val bigValue = big.firstFilled(slots, RecapStat.MAX_BIG_VALUE_LENGTH) ?: return null
        val caption = captions.pickWithData(seed.of(CAPTION_PURPOSE), slots, RecapStat.MAX_CAPTION_LENGTH, accepts)
        val aside = asides.pickWithData(seed.of(ASIDE_PURPOSE), slots, RecapStat.MAX_ASIDE_LENGTH, accepts) ?: return null
        val comparison = draft.comparison?.takeIf { text -> RecapStatLines.lengthOf(text) <= RecapStat.MAX_COMPARISON_LENGTH }
        val shortened = !big.isFirstFilled(slots, RecapStat.MAX_BIG_VALUE_LENGTH)
        val secondary = (if (shortened) shortSecondaries.firstFilled(slots, RecapStat.MAX_SECONDARY_LENGTH) else null)
            ?: secondaries.firstFilled(slots, RecapStat.MAX_SECONDARY_LENGTH)
        val trait = traits.firstFilled(slots, RecapStat.MAX_TRAIT_LENGTH) ?: bigValue
        val value = highlights.firstFilled(slots, RecapStat.MAX_BIG_VALUE_LENGTH) ?: bigValue
        return RecapStat(
            draft.kind, draft.metricKey, teaserText, bigValue, caption, comparison, secondary, aside, draft.chart, label, trait, value, draft.secondaryMetricKey,
            draft.alsoShows,
        )
    }

    /** 후보 수와 슬롯·숫자 위반. 한 줄은 [MIN_CAPTIONS]개, 혼잣말은 [MIN_ASIDES]개 이상이어야 덱마다 다르게 고를 수 있다. */
    fun violations(path: String): List<String> =
        listOfNotNull(
            "$path: label이 없다".takeIf { label.isBlank() },
            "$path: label은 ${RecapStat.MAX_LABEL_LENGTH}자 이하다".takeIf { label.length > RecapStat.MAX_LABEL_LENGTH },
            "$path: traits가 없다".takeIf { traits.size() == 0 },
            "$path: teaser가 없다".takeIf { teaser.size() == 0 },
            "$path: big이 없다".takeIf { big.size() == 0 },
            "$path: captions는 ${MIN_CAPTIONS}개 이상이다".takeIf { captions.size() < MIN_CAPTIONS },
            "$path: asides는 ${MIN_ASIDES}개 이상이다".takeIf { asides.size() < MIN_ASIDES },
        ) + slotViolations(path) + asides.digitViolations("$path.asides") + asides.dataSlotViolations("$path.asides") + teaser.digitViolations("$path.teaser")

    private fun slotViolations(path: String): List<String> =
        teaser.violations("$path.teaser", RecapSlot.ALL) + big.violations("$path.big", RecapSlot.ALL) + captions.violations("$path.captions", RecapSlot.ALL) +
            secondaries.violations("$path.secondary", RecapSlot.ALL) + shortSecondaries.violations("$path.secondary_short", RecapSlot.ALL) +
            asides.violations("$path.asides", RecapSlot.ALL) + traits.violations("$path.traits", RecapSlot.ALL) +
            highlights.violations("$path.highlights", RecapSlot.ALL)

    companion object {
        const val MIN_CAPTIONS = 3
        const val MIN_ASIDES = 6
        private const val CAPTION_PURPOSE = "caption"
        private const val ASIDE_PURPOSE = "aside"
    }
}
