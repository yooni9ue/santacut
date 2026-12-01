package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.PhraseTallies
import com.santacut.domain.dossier.model.PhraseTally
import com.santacut.domain.dossier.model.Slots

/**
 * 입버릇 기록 카드(HABIT). 허용 어휘로 센 입버릇에서만 고르므로 원문이 새지 않는다.
 * 입버릇 1위가 보통 사람보다 [SIGNATURE_MULTIPLE]배 이상 자주 쓴 말이면 "제일 많이 친 입버릇"으로 쓰고, 아니고 다른 말이 그만큼 튀면 그 말을 "시그니처 멘트"로 쓴다
 * (1위가 아닌 말을 제일 많이 친 말이라 부르지 않는다). 입버릇이 없거나, ㅋ·ㅎ가 백분위 [LAUGH_FIRST_PERCENTILE] 이상인데 입버릇 1위가 [STRONG_PHRASE_MULTIPLE]배에 못 미치면 ㅋ·ㅎ 카드,
 * 그것도 없으면 최애 이모지 카드다. 비교는 카드에 찍는 횟수 그대로 계산한다.
 */
object RecapHabitRule {
    const val SIGNATURE_MULTIPLE = 2.0
    private const val STRONG_PHRASE_MULTIPLE = 3.0
    private const val LAUGH_FIRST_PERCENTILE = 90.0

    /** ㅋ·ㅎ 백분위가 이 이하면 아껴 쓰는 쪽 문구를 쓴다. */
    private const val LAUGH_LOW_PERCENTILE = 30.0

    /** 1위가 2위의 이 배수에 못 미치면 박빙이다. */
    private const val CLOSE_RATIO = 1.2

    /** 최애 이모지는 이만큼은 써야 카드로 만든다. */
    private const val MIN_EMOJI_USES = 3
    private const val PREFIX = "HABIT."
    private const val PIECES = "개"
    private const val FIRST = 1
    private const val SECOND = 2
    private const val THIRD = 3
    private const val SECOND_EMOJI = 1

    fun draftsOf(context: RecapStatContext): RecapStatDrafts {
        val phrases = context.stats.words.phrasesFrequent
        val top = phrases.at(FIRST)
        val phrase = top?.let { found -> phraseDraft(context, phrases, found) }
        val laugh = laughDraft(context)
        val emoji = emojiDraft(context)
        val topMultiple = top?.let(context::phraseMultiple) ?: 0.0
        val laughFirst = phrase == null || (isLaughStrong(context) && topMultiple < STRONG_PHRASE_MULTIPLE)
        return if (laughFirst) RecapStatDrafts.of(laugh, phrase, emoji) else RecapStatDrafts.of(phrase, laugh, emoji)
    }

    private fun phraseDraft(context: RecapStatContext, phrases: PhraseTallies, top: PhraseTally): RecapStatDraft {
        val topMultiple = context.phraseMultiple(top) ?: 0.0
        val signature = phrases.signature(SIGNATURE_MULTIPLE, context::phraseMultiple).takeIf { topMultiple < SIGNATURE_MULTIPLE }
        if (signature != null) return phraseDraftOf(context, signature, "signature", topSlots(top))
        return phraseDraftOf(context, top, topVariant(top, phrases.at(SECOND)), rankSlots(phrases))
    }

    private fun phraseDraftOf(context: RecapStatContext, tally: PhraseTally, variant: String, extra: Slots): RecapStatDraft = RecapStatDraft(
        RecapStatKind.HABIT, PREFIX + variant, PhraseFactSpec.KEY_PREFIX + tally.key,
        Slots.of("room" to context.room(), "phrase" to tally.display, "count" to DossierFormat.times(tally.count)) + extra,
        context.phraseComparisonOf(tally), null,
    )

    private fun topVariant(top: PhraseTally, second: PhraseTally?): String = when {
        second == null -> "top_solo"
        top.count < second.count * CLOSE_RATIO -> "top_close"
        else -> "top_gap"
    }

    private fun rankSlots(phrases: PhraseTallies): Slots = Slots.of(
        "phrase2" to phrases.at(SECOND)?.display, "count2" to phrases.at(SECOND)?.count?.let(DossierFormat::times),
        "phrase3" to phrases.at(THIRD)?.display, "count3" to phrases.at(THIRD)?.count?.let(DossierFormat::times),
    )

    private fun topSlots(top: PhraseTally): Slots = Slots.of("top_phrase" to top.display, "top_count" to DossierFormat.times(top.count))

    private fun isLaughStrong(context: RecapStatContext): Boolean =
        (context.reading(DossierMetric.LAUGH_DENSITY)?.percentileRank() ?: 0.0) >= LAUGH_FIRST_PERCENTILE

    /** ㅋ·ㅎ 카드. 기준 분포로 읽을 수 없으면(말풍선이 모자람) 많은지 적은지 말할 수 없어 만들지 않는다. */
    private fun laughDraft(context: RecapStatContext): RecapStatDraft? {
        val laugh = context.stats.laugh
        val reading = context.reading(DossierMetric.LAUGH_DENSITY)?.takeIf { laugh.laughCount > 0 } ?: return null
        val low = reading.percentileRank() <= LAUGH_LOW_PERCENTILE
        val run = laugh.laughMaxRun
        val slots = Slots.of(
            "room" to context.room(), "laugh" to DossierFormat.amount(laugh.laughCount.toDouble(), PIECES), "run" to run?.length?.toString(),
            "run_month" to run?.month?.let(DossierFormat::month), "run_hour" to run?.hour?.let(RecapTimeRule::hourLabel),
        )
        val comparison = if (low) context.comparisonOf(reading) else context.highComparisonOf(reading)
        return RecapStatDraft(RecapStatKind.HABIT, PREFIX + (if (low) "laugh_low" else "laugh"), DossierMetric.LAUGH_DENSITY.key, slots, comparison, null)
    }

    private fun emojiDraft(context: RecapStatContext): RecapStatDraft? {
        val emojis = context.stats.emoji.top
        val top = emojis.top()?.takeIf { tally -> tally.count >= MIN_EMOJI_USES } ?: return null
        val second = emojis.at(SECOND_EMOJI)
        val slots = Slots.of(
            "room" to context.room(), "emoji" to top.emoji, "emoji_count" to DossierFormat.times(top.count),
            "emoji2" to second?.emoji, "emoji2_count" to second?.count?.let(DossierFormat::times),
        )
        val comparison = context.highComparisonOf(context.reading(DossierMetric.EMOJI_DENSITY))
        return RecapStatDraft(RecapStatKind.HABIT, PREFIX + "emoji", DossierMetric.EMOJI_DENSITY.key, slots, comparison, null)
    }
}
