package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.dossier.model.TemplateSeed

/**
 * 기록 카드 한 변형의 문구 후보(recap/stats.json의 templates 값 하나).
 * 첫 박자·큰 값·덧붙는 사실은 앞 후보부터 맞는 것을 쓰고, 한 줄과 산타 혼잣말은 참가자 시드로 고른다.
 */
data class RecapStatTemplate(
    val teaser: RecapStatLines,
    val big: RecapStatLines,
    val captions: RecapStatLines,
    @JsonProperty("secondary") val secondaries: RecapStatLines,
    val asides: RecapStatLines,
) {
    /** [draft]의 슬롯으로 문구를 채워 카드 값을 만든다. 상한 안에 채울 수 있는 첫 박자·큰 값·한 줄·혼잣말이 없으면 null이라 카드를 뺀다. */
    fun render(draft: RecapStatDraft, seed: TemplateSeed): RecapStat? {
        val slots = draft.slots
        val teaserText = teaser.firstFilled(slots, RecapStat.MAX_TEASER_LENGTH) ?: return null
        val bigValue = big.firstFilled(slots, RecapStat.MAX_BIG_VALUE_LENGTH) ?: return null
        val caption = captions.pick(seed.of(CAPTION_PURPOSE), slots, RecapStat.MAX_CAPTION_LENGTH) ?: return null
        val aside = asides.pickWithoutDigits(seed.of(ASIDE_PURPOSE), slots, RecapStat.MAX_ASIDE_LENGTH) ?: return null
        val comparison = draft.comparison?.takeIf { text -> text.length <= RecapStat.MAX_COMPARISON_LENGTH }
        val secondary = secondaries.firstFilled(slots, RecapStat.MAX_SECONDARY_LENGTH)
        return RecapStat(draft.kind, draft.metricKey, teaserText, bigValue, caption, comparison, secondary, aside, draft.chart)
    }

    /** 후보 수와 슬롯 위반. 한 줄은 [MIN_CAPTIONS]개, 혼잣말은 [MIN_ASIDES]개 이상이어야 덱마다 다르게 고를 수 있다. */
    fun violations(path: String): List<String> =
        listOfNotNull(
            "$path: teaser가 없다".takeIf { teaser.size() == 0 },
            "$path: big이 없다".takeIf { big.size() == 0 },
            "$path: captions는 ${MIN_CAPTIONS}개 이상이다".takeIf { captions.size() < MIN_CAPTIONS },
            "$path: asides는 ${MIN_ASIDES}개 이상이다".takeIf { asides.size() < MIN_ASIDES },
        ) + teaser.violations("$path.teaser", SLOTS) + big.violations("$path.big", SLOTS) + captions.violations("$path.captions", SLOTS) +
            secondaries.violations("$path.secondary", SLOTS) + asides.violations("$path.asides", SLOTS) + asides.digitViolations("$path.asides") +
            teaser.digitViolations("$path.teaser")

    companion object {
        const val MIN_CAPTIONS = 3
        const val MIN_ASIDES = 6
        private const val CAPTION_PURPOSE = "caption"
        private const val ASIDE_PURPOSE = "aside"

        /** 기록 카드 규칙이 채우는 슬롯 이름. 여기 없는 슬롯을 쓰면 앱을 띄우지 않는다. */
        val SLOTS = setOf(
            "room", "hour", "peak_count", "ratio_label", "ratio_value", "ratio_note", "phrase", "count", "phrase2", "count2", "phrase3", "count3",
            "top_phrase", "top_count", "laugh", "run", "run_month", "run_hour", "emoji", "emoji_count", "emoji2", "emoji2_count", "busiest",
            "month", "active", "weekday", "value", "chip", "burst", "burst_avg", "avg", "longest", "kind", "thanks",
        )
    }
}
