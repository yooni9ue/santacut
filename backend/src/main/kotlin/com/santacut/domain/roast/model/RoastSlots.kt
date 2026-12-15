package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoreDimension
import java.math.BigDecimal

/**
 * 서버가 정한 근거 카드 수. 작가 입력에 실어 그만큼만 쓰게 하고, 검증은 kind별 개수가 이 수와 같은지 본다.
 * 항목 점수로 정한 기본 수([of])는 착한 짓([reason]·[keep])과 나쁜 짓([cut])을 각각 두 장 이상, 쪽마다 최대 네 장으로 둔다.
 * 말풍선이 넉넉하면 [raisedTo]로 쪽(착한 짓·나쁜 짓)마다 [RoastEvidences.MAX_PER_SIDE]장까지 늘린다(2026-12-15 오너 요구 "착한 짓 나쁜 짓 항목 더").
 * 선물 덱도 놀림이 빠지지 않게 깎인 말을 기본 두 장 둔다. 근거 카드는 [MAX_CARDS]장을 넘지 않는다.
 * 작가에게 보내기 전에 본인 말 줄 수와 방향별 칩 수로 줄인다([limitedTo]). 방향이 맞는 칩이 없는 자리는 만들지 않는다.
 */
data class RoastSlots(val reason: Int, val cut: Int, val keep: Int) {
    fun countOf(kind: EvidenceKind): Int = when (kind) {
        EvidenceKind.REASON -> reason
        EvidenceKind.CUT -> cut
        EvidenceKind.KEEP -> keep
    }

    fun total(): Int = reason + cut + keep

    /**
     * 근거 카드를 [max]장까지로 줄인 수. 선물 덱은 이유부터 한 장까지 줄이고 그다음 깎인 말을, 석탄 덱은 깎인 말을 한 장까지 줄인다.
     * 판정마다 꼭 있어야 하는 종류(선물 덱 이유·깎인 말, 석탄 덱 깎인 말)는 있던 것이면 한 장은 남기고, 그래도 넘으면 살아남은 말을 줄여 [max]장을 넘지 않게 한다.
     */
    fun cappedAt(max: Int): RoastSlots {
        val over = total() - max
        if (over <= 0) return this
        if (reason > 0) {
            val reasons = (reason - over).coerceAtLeast(1)
            val cuts = (cut - (over - (reason - reasons))).coerceAtLeast(minOf(cut, 1))
            return RoastSlots(reasons, cuts, keep).cappedKeep(max)
        }
        return RoastSlots(0, (cut - over).coerceAtLeast(minOf(cut, 1)), keep).cappedKeep(max)
    }

    /**
     * 근거 카드가 [min]장보다 적으면 판정의 주 카드(선물 덱은 이유, 모자라면 깎인 말, 석탄 덱은 깎인 말, 모자라면 살아남은 말)를 늘려 [min]장으로 맞춘 수. 종류마다 [RoastEvidences.MAX_PER_SIDE]장은 넘지 않는다.
     * 늘린 자리는 [limitedTo]가 실제로 놓을 수 있는 칩·줄 수로 다시 줄이므로, 칩이 넉넉한 사람만 근거 카드가 [min]장이 된다(10차 실측 nightowl이 두 장으로 끝났다).
     */
    fun raisedTo(min: Int): RoastSlots {
        val gap = min - total()
        if (gap <= 0) return this
        if (reason > 0 && cut == 0) return copy(cut = 1).raisedTo(min)
        if (reason > 0) {
            val reasons = minOf(RoastEvidences.MAX_PER_SIDE, reason + gap)
            return copy(reason = reasons, cut = minOf(RoastEvidences.MAX_PER_SIDE, cut + (gap - (reasons - reason))))
        }
        val cuts = minOf(RoastEvidences.MAX_PER_SIDE, cut + gap)
        return copy(cut = cuts, keep = minOf(RoastEvidences.MAX_PER_SIDE, keep + (gap - (cuts - cut))))
    }

    /** 이유·깎인 말을 한 장까지 줄이고도 [max]장을 넘으면 살아남은 말을 줄인 수. */
    private fun cappedKeep(max: Int): RoastSlots = copy(keep = (keep - (total() - max)).coerceAtLeast(0).coerceAtMost(keep))

    /** 이미 채운 근거 [taken]을 kind별로 뺀 남은 수. 0 아래로 내려가지 않는다. */
    fun remainingAfter(taken: RoastEvidences): RoastSlots = RoastSlots(
        (reason - taken.countOf(EvidenceKind.REASON)).coerceAtLeast(0),
        (cut - taken.countOf(EvidenceKind.CUT)).coerceAtLeast(0),
        (keep - taken.countOf(EvidenceKind.KEEP)).coerceAtLeast(0),
    )

    /**
     * 쓸 수 있는 재료로 줄인 수. 선물 받는 이유와 살아남은 말은 본인 말 [lineCount]줄 안에서만 쓰고, 칩은 방향별 수 [supply] 안에서 나눈다.
     * 종류마다 방향이 맞는 칩(이유·살아남은 말은 좋은 쪽, 깎인 말은 나쁜 쪽)을 먼저 배정하고, 어느 쪽으로도 쓰는 칩은 모자란 자리에 나눠 준다.
     * 선물 덱은 이유에 적어도 한 자리를 남기고 깎인 말 두 자리를 먼저 채운다. 석탄 덱은 깎인 말 두 자리 뒤에 살아남은 말 두 자리를 채운다.
     * 방향이 맞는 칩이 모자란 자리는 어느 쪽으로도 쓸 수 있는 칩으로 채우고, 그래도 모자라면 줄인다.
     */
    fun limitedTo(lineCount: Int, supply: ChipSupply): RoastSlots =
        if (reason > 0) giftLimitedTo(minOf(reason, lineCount), supply) else coalLimitedTo(minOf(keep, lineCount), supply)

    private fun giftLimitedTo(reasonByLines: Int, supply: ChipSupply): RoastSlots {
        val reasons = minOf(reasonByLines, supply.good)
        val cuts = minOf(cut, supply.bad)
        val reservedForReason = if (reasons == 0 && reasonByLines > 0) 1 else 0
        val reserved = minOf(cut - cuts, (supply.either - reservedForReason).coerceAtLeast(0))
        val spare = supply.either - reserved
        val moreReasons = minOf(reasonByLines - reasons, spare)
        val moreCuts = minOf(cut - cuts - reserved, spare - moreReasons)
        return RoastSlots(reasons + moreReasons, cuts + reserved + moreCuts, 0)
    }

    private fun coalLimitedTo(keepByLines: Int, supply: ChipSupply): RoastSlots {
        val cuts = minOf(cut, supply.bad)
        val keeps = minOf(keepByLines, supply.good)
        val neededCuts = minOf(cut, 2) - cuts
        val firstCuts = minOf(neededCuts.coerceAtLeast(0), supply.either)
        val neededKeeps = minOf(keepByLines, 2) - keeps
        val firstKeeps = minOf(neededKeeps.coerceAtLeast(0), supply.either - firstCuts)
        val moreCuts = firstCuts + minOf(cut - cuts - firstCuts, supply.either - firstCuts - firstKeeps)
        val moreKeeps = firstKeeps + minOf(keepByLines - keeps - firstKeeps, supply.either - moreCuts - firstKeeps)
        return RoastSlots(0, cuts + moreCuts, keeps + moreKeeps)
    }

    companion object {
        val NONE = RoastSlots(0, 0, 0)

        /** 근거 카드 상한. 쪽마다 [RoastEvidences.MAX_PER_SIDE]장씩 여덟 장이다. */
        const val MAX_CARDS = RoastEvidences.RECAP_CARDS

        /** 항목 점수로 정한 기본 수([of])의 근거 카드 상한. 넉넉한 사람만 [raisedTo]로 [MAX_CARDS]장까지 늘린다. */
        private const val BASE_CARDS = 5
        private const val MIN_SIDE_CARDS = 2
        private const val MAX_GIFT_REASONS = 3
        private const val MIN_GIFT_CUTS = MIN_SIDE_CARDS
        private const val MAX_GIFT_CUTS = 2
        private const val MAX_COAL_CUTS = 3
        private const val COAL_KEEPS = MIN_SIDE_CARDS
        private val CUT_POINTS: BigDecimal = BigDecimal(GiftVerdict.CUT_POINTS)

        /**
         * 판정 [verdict]과 항목 점수 [dimensions]로 정한다. 컷(65점) 이상 항목 수가 선물 받는 이유 수, 컷 아래 항목 수가 점수 깎인 말 수다.
         * 선물 덱은 이유와 깎인 말을 각각 두 장 기본으로 둔다. 석탄 덱은 깎인 말과 살아남은 말을 각각 두 장 기본으로 둔다.
         * 실제 본인 말 줄과 방향이 맞는 칩이 모자라면 [limitedTo]에서 줄인다.
         */
        fun of(verdict: GiftVerdict, dimensions: ScoreComponents): RoastSlots {
            val strong = dimensions.countAtLeast(CUT_POINTS)
            val weak = ScoreDimension.entries.size - strong
            if (verdict.passed) {
                val cuts = weak.coerceIn(MIN_GIFT_CUTS, MAX_GIFT_CUTS)
                return RoastSlots(strong.coerceIn(MIN_SIDE_CARDS, minOf(MAX_GIFT_REASONS, BASE_CARDS - cuts)), cuts, 0)
            }
            return RoastSlots(0, weak.coerceIn(MIN_SIDE_CARDS, MAX_COAL_CUTS), COAL_KEEPS)
        }
    }
}
