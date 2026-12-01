package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.dossier.model.DossierFormat
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 근거 카드 목록. 저장 순서가 덱 순서(선물 받는 이유, 점수 깎인 말, 살아남은 말)다. JSON에서는 배열 하나로 읽고 쓴다.
 */
class RoastEvidences @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: List<RoastEvidence>,
) {
    @JsonValue
    fun toList(): List<RoastEvidence> = values.toList()

    fun size(): Int = values.size

    fun countOf(kind: EvidenceKind): Int = values.count { evidence -> evidence.kind == kind }

    /** 쓴 칩 key. */
    fun chipKeys(): Set<String> = values.map(RoastEvidence::chipKey).toSet()

    /** 고른 본인 줄 번호(통계 카드는 뺀다). */
    fun lineIds(): Set<Int> = values.mapNotNull(RoastEvidence::lineId).toSet()

    /** 본인 말풍선을 붙인 입버릇 깎인 말 카드가 있는지([RoastEvidence.isQuotedPhraseCut]). */
    fun hasQuotedPhraseCut(): Boolean = values.any(RoastEvidence::isQuotedPhraseCut)

    /** [old] 카드를 [new]로 바꿔 덱 순서로 줄 세운 목록. [old]가 없으면 그대로다. */
    fun replaced(old: RoastEvidence, new: RoastEvidence): RoastEvidences =
        RoastEvidences(values.map { card -> if (card == old) new else card }).inDeckOrder()

    /** 이 카드들 앞에 [first]를 더한다. */
    fun withFirst(first: RoastEvidence): RoastEvidences = RoastEvidences(listOf(first) + values)

    /** 이 카드에 [other]의 앞 [limit]장을 더해 덱 순서로 줄 세운다. [limit]가 0 이하면 더하지 않는다. */
    fun plus(other: RoastEvidences, limit: Int): RoastEvidences =
        RoastEvidences(values + other.values.take(limit.coerceAtLeast(0))).inDeckOrder()

    /**
     * 칩 아래 비교 문구가 없는 카드에 사실 후보 [facts]에서 같은 chip_key 칩의 문구를 채운 목록. 이 필드 전에 저장한 결과도 조회할 때 문구를 보여 주게 한다.
     * 이미 문구가 있거나 칩이 없거나 후보에 없는 칩(항목 점수 칩 등)이면 그대로다.
     */
    fun withChipNotes(facts: RoastFacts): RoastEvidences = RoastEvidences(values.map { evidence -> evidence.withChipNote(facts.find(evidence.chipKey)?.chip?.note) })

    /** 대체 문장으로 채운 근거 카드 수. */
    fun fallbackCount(): Int = values.sumOf(RoastEvidence::fallbackCount)

    /**
     * 결론 카드의 대표 근거. 본인 말풍선이 있는 카드가 있으면 통계 카드를 대표로 띄우지 않는다. 말풍선 카드 가운데
     * 대표 본인 말 칩 [preferred]([RoastBrief.heroKey])를 쓴 카드, 입버릇 칩 카드(횟수 많은 순), 나머지 말풍선 카드 순이다.
     * 말풍선 카드가 없으면 고마워 칩이 아닌 첫 카드, 그다음 첫 카드다. 카드가 없으면 null이다.
     */
    fun hero(preferred: String? = null): RoastEvidence? {
        val quoted = values.filter { evidence -> evidence.quote != null }
        return quoted.firstOrNull { evidence -> evidence.chipKey == preferred }
            ?: quoted.filter { evidence -> evidence.chipKey.startsWith(PhraseFactSpec.KEY_PREFIX) }.maxByOrNull { evidence -> evidence.chip?.count() ?: 0 }
            ?: quoted.firstOrNull()
            ?: values.firstOrNull { evidence -> evidence.chipKey != ThanksFactSpec.KEY }
            ?: values.firstOrNull()
    }

    /**
     * 덱에 실을 근거 카드. 판정([passed])마다 종류별 상한으로 자르고, 덱이 다섯 장 아래로 내려가지 않게 항목 점수 통계 카드로 채운다.
     * 선물 덱은 이유와 깎인 말이 적어도 한 장씩(모든 항목이 컷 이상이어도 가장 낮은 항목으로 깎인 말을 채운다),
     * 석탄 덱은 깎인 말과 살아남은 말이 적어도 한 장씩이고, 근거 카드는 모두 [MIN_CARDS]장 이상이다.
     * 항목 점수 칩은 이유·살아남은 말이면 높은 항목부터, 깎인 말이면 낮은 항목부터 쓴다. 문구는 대체 문장([fallback])이고, [avoidRoom]이면 방 효과 문구를 빼고 고른다.
     * 문구 후보는 시드 [seed] 자리부터 골라 덱마다 같은 항목 문구('존중 점수가 꼴찌 자리임')가 찍히지 않게 한다.
     * [requireGiftCut]이 거짓이면 선물 덱에 깎인 말이 없어도 항목 점수 깎인 말을 채우지 않는다. 버릇 칩 깎인 말로 바꿀 수 없는 말풍선 없는 항목 점수 깎인 말을
     * 저장할 때 일부러 뺀 덱([RoastContent.cutDropped], 12차)을 조회 때 다시 채우지 않으려는 것이다.
     */
    fun completedFor(
        passed: Boolean,
        dimensions: ScoreComponents,
        fallback: RoastFallback,
        avoidRoom: Boolean = false,
        seed: Int = 0,
        requireGiftCut: Boolean = true,
    ): RoastEvidences {
        val capped = RoastEvidences(EvidenceKind.entries.flatMap { kind -> values.filter { it.kind == kind }.take(limitOf(kind, passed)) })
        val required = if (passed) listOfNotNull(EvidenceKind.REASON, EvidenceKind.CUT.takeIf { requireGiftCut }) else listOf(EvidenceKind.CUT, EvidenceKind.KEEP)
        val withRequired = required.fold(capped) { cards, kind ->
            if (cards.countOf(kind) == 0) cards.withDimension(kind, dimensions, fallback, avoidRoom, seed) else cards
        }
        return withRequired.filledTo(if (passed) EvidenceKind.REASON else EvidenceKind.CUT, dimensions, fallback, avoidRoom, seed).inDeckOrder()
    }

    /**
     * 리캡 덱(2판)에 싣는 근거 카드("산타 픽" 상 카드). [completedFor]로 채운 카드를 누구나 같은 모양으로 자른다.
     * 선물 덱은 이유 둘·깎인 말 하나, 컷 아래 덱은 깎인 말 둘·살아남은 말 하나로 많아야 [RECAP_CARDS]장이고 깎인 말이 셋인 덱은 없다.
     * 말수 적은 사람([quiet])은 [QUIET_RECAP_CARDS]장인데, 종류마다 한 장씩 먼저 남겨 이유(살아남은 말)와 깎인 말이 한 장씩이 된다.
     * 저장한 카드는 그대로 두고 조회할 때만 자르므로 옛 결과도 같은 모양이 된다.
     */
    fun forRecap(passed: Boolean, quiet: Boolean): RoastEvidences {
        val capped = EvidenceKind.entries.flatMap { kind -> values.filter { evidence -> evidence.kind == kind }.take(recapLimitOf(kind, passed)) }
        if (!quiet) return RoastEvidences(capped)
        val firstOfKind = capped.indices.filter { index -> capped.indexOfFirst { evidence -> evidence.kind == capped[index].kind } == index }
        val kept = (firstOfKind + capped.indices.filterNot(firstOfKind::contains)).take(QUIET_RECAP_CARDS).sorted()
        return RoastEvidences(kept.map(capped::get))
    }

    private tailrec fun filledTo(kind: EvidenceKind, dimensions: ScoreComponents, fallback: RoastFallback, avoidRoom: Boolean, seed: Int): RoastEvidences {
        if (values.size >= MIN_CARDS) return this
        val next = withDimension(kind, dimensions, fallback, avoidRoom, seed)
        if (next.size() == values.size) return this
        return next.filledTo(kind, dimensions, fallback, avoidRoom, seed)
    }

    /**
     * [kind] 통계 카드 한 장을 더한다. 쓸 항목이 남지 않았으면 그대로다.
     * 깎인 말인데 그 항목이 컷 이상이면(모든 항목이 컷 이상인 선물 덱) 순한 깎인 말 문구를 쓴다.
     */
    private fun withDimension(kind: EvidenceKind, dimensions: ScoreComponents, fallback: RoastFallback, avoidRoom: Boolean, seed: Int): RoastEvidences {
        val index = countOf(kind)
        val ranked = dimensions.rankedDimensions().let { order -> if (kind == EvidenceKind.CUT) order.reversed() else order }
        val dimension = ranked.getOrNull(index) ?: return this
        val mild = kind == EvidenceKind.CUT && dimensions.scoreOf(dimension) >= CUT_POINTS
        val card = fallback.evidenceOf(kind, index, dimensionFact(dimension, dimensions), mild, seed, values.map(RoastEvidence::line), avoidRoom)
        return RoastEvidences(values + card)
    }

    /** 덱 순서(이유, 깎인 말, 살아남은 말)로 줄 세운 카드. 같은 종류 안에서 고마워 칩('고마워' 0번)은 언제나 맨 뒤다. */
    fun inDeckOrder(): RoastEvidences =
        RoastEvidences(values.sortedWith(compareBy({ evidence -> evidence.kind.ordinal }, { evidence -> evidence.chipKey == ThanksFactSpec.KEY })))

    companion object {
        val EMPTY = RoastEvidences(emptyList())

        /** 덱이 다섯 장(판정, 컷 표, 결론 + 근거 두 장) 아래로 내려가지 않게 하는 근거 카드 최소 수. */
        const val MIN_CARDS = 2

        /** 리캡 덱(2판) 근거 카드 상한. */
        const val RECAP_CARDS = 3

        /** 말수 적은 사람의 리캡 덱 근거 카드 수. */
        const val QUIET_RECAP_CARDS = 2
        private const val RECAP_GIFT_REASONS = 2
        private const val RECAP_GIFT_CUTS = 1
        private const val RECAP_COAL_CUTS = 2
        private const val RECAP_COAL_KEEPS = 1

        /** 항목 점수 칩 key 머리말. */
        const val DIMENSION_KEY_PREFIX = "dimension_"
        private const val MAX_GIFT_REASONS = 3
        private const val MAX_GIFT_CUTS = 2
        private const val MAX_COAL_CUTS = 3
        private const val MAX_COAL_KEEPS = 1
        private const val DIMENSION_CHIP_SUFFIX = " 점수"
        private const val POINT_UNIT = "점"
        private val CUT_POINTS: BigDecimal = BigDecimal(GiftVerdict.CUT_POINTS)

        /** 모든 항목 점수 칩 key. */
        fun dimensionKeys(): List<String> = ScoreDimension.entries.map { dimension -> DIMENSION_KEY_PREFIX + dimension.key }

        /** 판정([passed])마다 [kind] 근거 카드 상한. 선물 덱은 이유 셋·깎인 말 둘, 석탄 덱은 깎인 말 셋·살아남은 말 하나다. */
        fun limitOf(kind: EvidenceKind, passed: Boolean): Int = when (kind) {
            EvidenceKind.REASON -> if (passed) MAX_GIFT_REASONS else 0
            EvidenceKind.CUT -> if (passed) MAX_GIFT_CUTS else MAX_COAL_CUTS
            EvidenceKind.KEEP -> if (passed) 0 else MAX_COAL_KEEPS
        }

        /** 리캡 덱(2판)의 [kind] 근거 카드 상한([forRecap]). */
        private fun recapLimitOf(kind: EvidenceKind, passed: Boolean): Int = when (kind) {
            EvidenceKind.REASON -> if (passed) RECAP_GIFT_REASONS else 0
            EvidenceKind.CUT -> if (passed) RECAP_GIFT_CUTS else RECAP_COAL_CUTS
            EvidenceKind.KEEP -> if (passed) 0 else RECAP_COAL_KEEPS
        }

        private fun dimensionFact(dimension: ScoreDimension, dimensions: ScoreComponents): RoastChipFact {
            val points = dimensions.scoreOf(dimension).setScale(0, RoundingMode.HALF_UP).toDouble()
            val chip = RoastChip(dimension.label + DIMENSION_CHIP_SUFFIX, DossierFormat.amount(points, POINT_UNIT))
            return RoastChipFact(DIMENSION_KEY_PREFIX + dimension.key, chip, dimension = dimension.key)
        }
    }
}
