package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.PhraseTallies
import com.santacut.domain.dossier.model.PhraseTally
import com.santacut.domain.dossier.model.Slots

/**
 * 입버릇 기록 카드(HABIT). 허용 어휘로 센 입버릇에서만 고르므로 원문이 새지 않고, 화나거나 남을 깎아내리는 말('짜증', '노답', recap/stats.json의 habit_unheadlined)은 큰 값에도 순위 줄에도 내세우지 않는다.
 * 실제 입버릇 1위만 "제일 많이 친 입버릇"이라 부른다. 1위가 보통 사람보다 [SIGNATURE_MULTIPLE]배 넘게 쓴 말이 아니거나 내세우지 않는 말이면,
 * 특이도 상위 입버릇(조서의 phrases_distinct, 최소 횟수 max(5, 말풍선 수/200)과 0.5를 더한 특이도로 고른 것) 가운데 그만큼 튀는 말을 "시그니처 멘트"로 먼저 쓴다.
 * 1위와 2위가 같으면 공동 1위, 1.2배 안이면 박빙, 2배 안이면 무난한 1위, 그 이상이면 격차가 큰 1위 문구다.
 * 입버릇이 없거나, ㅋ·ㅎ가 백분위 [LAUGH_FIRST_PERCENTILE] 이상인데 1위가 [STRONG_PHRASE_MULTIPLE]배에 못 미치면 ㅋ·ㅎ 카드가 먼저이고, 그것도 없으면 최애 이모지 카드다.
 * 앞 후보의 문구를 채울 수 없으면(큰 값이 너무 김 등) 다음 후보로 넘어간다. 비교는 카드에 찍는 횟수 그대로 계산한다.
 * 카드에 찍는 말과 횟수는 본인이 실제로 가장 많이 친 꼴과 그 꼴의 횟수다([PhraseTally.shownPhrase]). 13차 판정: '고마워' 55번·'땡큐' 15번을 묶어 '고마워' 70번으로,
 * 한 번도 안 친 '아냐'를 '아님' 횟수로 찍었다. 순위도 그 횟수로 다시 매긴다([PhraseTallies.byShownCount]). '오늘'·'내일'·'또' 같은 누구나 쓰는 말은
 * habit_unheadlined에 두어 큰 값에 내세우지 않는다(점수에는 그대로 든다).
 */
object RecapHabitRule {
    const val SIGNATURE_MULTIPLE = 2.0
    private const val STRONG_PHRASE_MULTIPLE = 3.0
    private const val LAUGH_FIRST_PERCENTILE = 90.0

    /** ㅋ·ㅎ 백분위가 이 이하면 아껴 쓰는 쪽, [LAUGH_HIGH_PERCENTILE] 아래면 무난한 쪽 문구를 쓴다. */
    private const val LAUGH_LOW_PERCENTILE = 30.0
    private const val LAUGH_HIGH_PERCENTILE = 70.0

    /** 1위가 2위의 이 배수에 못 미치면 박빙이다. */
    private const val CLOSE_RATIO = 1.2

    /** 1위가 2위의 이 배수 이상이면 격차가 큰 1위다. */
    private const val GAP_RATIO = 2.0

    /** 최애 이모지는 이만큼은 써야 카드로 만든다. */
    private const val MIN_EMOJI_USES = 10
    private const val PIECES = "개"
    private const val FIRST = 1
    private const val SECOND = 2
    private const val THIRD = 3
    private const val SECOND_EMOJI = 1

    fun draftsOf(context: RecapStatContext): RecapStatDrafts {
        val phrases = phraseDrafts(context)
        val laugh = RecapStatDrafts.of(laughDraft(context))
        val emoji = RecapStatDrafts.of(emojiDraft(context))
        if (phrases.isEmpty() || prefersLaugh(context)) return laugh + phrases + emoji
        return phrases + laugh + emoji
    }

    /**
     * 1위 카드와 시그니처 카드. 1위가 넉넉히 튀면 1위가 먼저, 아니면 시그니처가 먼저다.
     * 실제 1위가 내세우지 않는 말('오늘', '노답')이고 튀는 시그니처도 없으면, 그다음 내세울 수 있는 입버릇을 1위라 부르지 않는 시그니처 문구로 쓴다(13차).
     */
    private fun phraseDrafts(context: RecapStatContext): RecapStatDrafts {
        val frequent = context.stats.words.phrasesFrequent.byShownCount()
        val actualTop = frequent.at(FIRST)
        val top = actualTop?.takeIf(context::canHeadline)
        val signature = context.stats.words.phrasesDistinct.firstMatching { tally -> isSignature(context, tally, actualTop) }
            ?: frequent.firstMatching { tally -> tally.key != actualTop?.key && context.canHeadline(tally) }.takeIf { top == null }
        val ranked = rankedOf(context, frequent)
        val topDraft = top?.let { found -> phraseDraftOf(context, found, topVariant(found, frequent.at(SECOND)), rankSlots(ranked), ranked) }
        val signatureDraft = signature?.let { found ->
            val alt = altOf(context, frequent, found)
            phraseDraftOf(context, found, RecapStatKeys.HABIT_SIGNATURE, topSlots(top) + altSlots(alt), listOfNotNull(top, alt))
        }
        val topStrong = (top?.let(context::phraseMultiple) ?: 0.0) >= SIGNATURE_MULTIPLE
        return if (topStrong) RecapStatDrafts.of(topDraft, signatureDraft) else RecapStatDrafts.of(signatureDraft, topDraft)
    }

    private fun isSignature(context: RecapStatContext, tally: PhraseTally, actualTop: PhraseTally?): Boolean =
        tally.key != actualTop?.key && context.canHeadline(tally) && (context.phraseMultiple(tally) ?: 0.0) >= SIGNATURE_MULTIPLE

    /** 입버릇 [tally] 카드. 덧붙는 사실 줄에 적을 수 있는 다른 입버릇 [alsoShown]도 이 카드가 보여 준 사실로 친다([RecapStatDraft.alsoShows], 15차 리뷰). */
    private fun phraseDraftOf(context: RecapStatContext, tally: PhraseTally, templateKey: String, extra: Slots, alsoShown: List<PhraseTally>): RecapStatDraft =
        RecapStatDraft(
            RecapStatKind.HABIT, templateKey, PhraseFactSpec.KEY_PREFIX + tally.key,
            Slots.of(
                RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.PHRASE to tally.shownPhrase(),
                RecapSlot.COUNT to DossierFormat.times(tally.shownCount()),
            ) + extra,
            context.phraseComparisonOf(tally), null, alsoShows = alsoShown.map { found -> PhraseFactSpec.KEY_PREFIX + found.key }.toSet(),
        )

    private fun topVariant(top: PhraseTally, second: PhraseTally?): String = when {
        second == null -> RecapStatKeys.HABIT_TOP_SOLO
        top.shownCount() <= second.shownCount() -> RecapStatKeys.HABIT_TOP_TIE
        top.shownCount() < second.shownCount() * CLOSE_RATIO -> RecapStatKeys.HABIT_TOP_CLOSE
        top.shownCount() < second.shownCount() * GAP_RATIO -> RecapStatKeys.HABIT_TOP_LEAD
        else -> RecapStatKeys.HABIT_TOP_GAP
    }

    /** 순위 줄에 적을 2위·3위. 내세우지 않는 말이면 그 자리부터 비운다(3위만 적으면 2위가 빈 줄이 되어서다). */
    private fun rankedOf(context: RecapStatContext, phrases: PhraseTallies): List<PhraseTally> {
        val second = phrases.at(SECOND)?.takeIf(context::canHeadline) ?: return emptyList()
        return listOfNotNull(second, phrases.at(THIRD)?.takeIf(context::canHeadline))
    }

    /** 2위·3위 슬롯([rankedOf]). */
    private fun rankSlots(ranked: List<PhraseTally>): Slots {
        val second = ranked.getOrNull(0)
        val third = ranked.getOrNull(1)
        return Slots.of(
            RecapSlot.PHRASE2 to second?.shownPhrase(), RecapSlot.COUNT2 to second?.shownCount()?.let(DossierFormat::times),
            RecapSlot.PHRASE3 to third?.shownPhrase(), RecapSlot.COUNT3 to third?.shownCount()?.let(DossierFormat::times),
        )
    }

    /** 시그니처 카드에 적을 실제 1위. 1위가 내세우지 않는 말이면 비워 덧붙는 사실에도 쓰지 않는다. */
    private fun topSlots(top: PhraseTally?): Slots =
        Slots.of(RecapSlot.TOP_PHRASE to top?.shownPhrase(), RecapSlot.TOP_COUNT to top?.shownCount()?.let(DossierFormat::times))

    /**
     * 시그니처 카드의 실제 1위가 내세우지 않는 말이라 비었을 때 덧붙는 사실에 쓸 다른 입버릇: 시그니처 [signature]가 아니고 내세울 수 있는 가장 많이 친 말.
     * 15차: 1위가 '내일'이라 비운 시그니처 카드가 비교도 덧붙는 사실도 없이 나갔다('아니' 7번이 있었다).
     */
    private fun altOf(context: RecapStatContext, phrases: PhraseTallies, signature: PhraseTally): PhraseTally? =
        phrases.firstMatching { tally -> tally.key != signature.key && context.canHeadline(tally) }

    private fun altSlots(alt: PhraseTally?): Slots =
        Slots.of(RecapSlot.ALT_PHRASE to alt?.shownPhrase(), RecapSlot.ALT_COUNT to alt?.shownCount()?.let(DossierFormat::times))

    private fun prefersLaugh(context: RecapStatContext): Boolean {
        val laughStrong = (context.reading(DossierMetric.LAUGH_DENSITY)?.percentileRank() ?: 0.0) >= LAUGH_FIRST_PERCENTILE
        val topMultiple = context.stats.words.phrasesFrequent.byShownCount().at(FIRST)?.let(context::phraseMultiple) ?: 0.0
        return laughStrong && topMultiple < STRONG_PHRASE_MULTIPLE
    }

    /** ㅋ·ㅎ 카드. 기준 분포로 읽을 수 없으면(말풍선이 모자람) 많은지 적은지 말할 수 없어 만들지 않는다. 무난한 쪽은 비교를 싣지 않는다. */
    private fun laughDraft(context: RecapStatContext): RecapStatDraft? {
        val laugh = context.stats.laugh
        val reading = context.reading(DossierMetric.LAUGH_DENSITY)?.takeIf { laugh.laughCount > 0 } ?: return null
        val percentile = reading.percentileRank()
        val run = laugh.laughMaxRun
        val slots = Slots.of(
            RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.LAUGH to DossierFormat.amount(laugh.laughCount.toDouble(), PIECES),
            RecapSlot.RUN to run?.length?.toString(), RecapSlot.RUN_MONTH to run?.month?.let(DossierFormat::month),
            RecapSlot.RUN_HOUR to run?.hour?.let(RecapTimeRule::hourLabel),
        )
        val comparison = when {
            percentile <= LAUGH_LOW_PERCENTILE -> context.comparisonOf(reading)
            percentile < LAUGH_HIGH_PERCENTILE -> null
            else -> context.highComparisonOf(reading)
        }
        return RecapStatDraft(RecapStatKind.HABIT, laughKeyOf(percentile), DossierMetric.LAUGH_DENSITY.key, slots, comparison, null)
    }

    private fun laughKeyOf(percentile: Double): String = when {
        percentile <= LAUGH_LOW_PERCENTILE -> RecapStatKeys.HABIT_LAUGH_LOW
        percentile < LAUGH_HIGH_PERCENTILE -> RecapStatKeys.HABIT_LAUGH_MID
        else -> RecapStatKeys.HABIT_LAUGH
    }

    /** 최애 이모지 카드. 이모지 밀도는 이 이모지 하나의 횟수가 아니라서 비교를 싣지 않는다. */
    private fun emojiDraft(context: RecapStatContext): RecapStatDraft? {
        val emojis = context.stats.emoji.top
        val top = emojis.top()?.takeIf { tally -> tally.count >= MIN_EMOJI_USES } ?: return null
        val second = emojis.at(SECOND_EMOJI)
        val slots = Slots.of(
            RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.EMOJI to top.emoji,
            RecapSlot.EMOJI_COUNT to DossierFormat.times(top.count), RecapSlot.EMOJI2 to second?.emoji,
            RecapSlot.EMOJI2_COUNT to second?.count?.let(DossierFormat::times),
        )
        return RecapStatDraft(RecapStatKind.HABIT, RecapStatKeys.HABIT_EMOJI, DossierMetric.EMOJI_DENSITY.key, slots, null, null)
    }
}
