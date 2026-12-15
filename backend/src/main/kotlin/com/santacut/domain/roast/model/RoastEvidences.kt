package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.dossier.model.DossierFormat
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime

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

    /**
     * 칩 방향이 카드 종류와 맞는 카드만 남긴 목록([ChipDirection.allows]). 착한 짓(이유·살아남은 말)은 좋은 쪽, 나쁜 짓(깎인 말)은 나쁜 쪽 칩만 남는다.
     * 사실 후보 [facts]에 없는 칩(항목 점수 칩, 집계가 바뀐 칩)은 견줄 방향이 없어 그대로 둔다.
     */
    fun withinPolarity(facts: RoastFacts): RoastEvidences =
        RoastEvidences(values.filter { evidence -> facts.find(evidence.chipKey)?.direction?.allows(evidence.kind) != false })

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
     * 리캡 덱에 싣는 근거 카드(착한 짓·나쁜 짓 카드) 많아야 [RECAP_CARDS]장. [completedFor]로 채운 카드를 조회할 때 같은 모양으로 고른다.
     * 종류마다 저장 상한([limitOf])까지 싣는다: 선물 덱은 이유 4·깎인 말 4, 컷 아래 덱은 살아남은 말 4·깎인 말 4다(2026-12-15 오너 요구 "착한 짓 나쁜 짓 항목 더"). 판정과 맞지 않는 종류는 싣지 않는다.
     * - 같은 종류 안에서는 작가 문장, 본인 말풍선이 있는 카드, 대표 버릇 칩([heroChipKey])이 아닌 카드, 저장 순서 순으로 고른다.
     *   대표 버릇은 결론·캐릭터 카드가 이미 보여 주므로 근거 카드는 새 사실을 하나 더 보탠다.
     * - 말풍선 없는 항목 점수 대체 카드(`dimension_`)는 작가가 쓴 말풍선 카드를 밀어내지 않는다. 다른 카드를 다 싣고도 [MIN_CARDS]장이 안 될 때만 싣는다.
     *   다만 컷 아래 덱의 살아남은 말이 그 카드뿐이면 깎인 말보다 먼저 싣는다. 칭찬으로 읽히는 한 장이 있어야
     *   깎인 말만 이어지는 덱이 되지 않는다(13차).
     * 덱 순서는 착한 짓(이유·살아남은 말) 다음 나쁜 짓(깎인 말)이다([inRecapOrder]). 저장한 카드는 그대로 두고 조회할 때만 고르므로 옛 결과도 같은 모양이 된다.
     */
    fun forRecap(passed: Boolean, heroChipKey: String? = null): RoastEvidences {
        val ranked = values.withIndex().filter { (_, evidence) -> limitOf(evidence.kind, passed) > 0 }.sortedWith(
            compareBy(
                { (_, evidence) -> evidence.source != RoastSource.AI },
                { (_, evidence) -> evidence.quote == null },
                { (_, evidence) -> heroChipKey != null && evidence.chipKey == heroChipKey },
                { (index, _) -> index },
            ),
        )
        val (fillers, strong) = ranked.partition { (_, evidence) -> evidence.isDimensionFiller() }
        val firstOfKind = strong.distinctBy { (_, evidence) -> evidence.kind }
        val keepFiller = fillers.firstOrNull { (_, evidence) -> !passed && evidence.kind == EvidenceKind.KEEP }
            ?.takeIf { firstOfKind.none { (_, evidence) -> evidence.kind == EvidenceKind.KEEP } }
        val preferred = firstOfKind + listOfNotNull(keepFiller) + (strong - firstOfKind.toSet())
        val padding = (fillers - setOfNotNull(keepFiller)).take((MIN_CARDS - preferred.size).coerceAtLeast(0))
        val capped = (preferred + padding).groupBy { (_, evidence) -> evidence.kind }
            .flatMap { (kind, cards) -> cards.take(limitOf(kind, passed)) }
        val picked = (preferred + padding).filter { card -> card in capped }.take(RECAP_CARDS)
        return RoastEvidences(picked.sortedBy { (index, _) -> index }.map { (_, evidence) -> evidence }).inDeckOrder().inRecapOrder()
    }

    /** 말풍선이 있는 카드마다 그 줄을 보낸 시각([RoastEvidence.withSentAt])을 채운 목록. 순서는 그대로다. */
    fun withSentAt(sentAtOf: (Int) -> LocalDateTime?): RoastEvidences = RoastEvidences(values.map { evidence -> evidence.withSentAt(sentAtOf) })

    /** 리캡 덱 순서: 착한 짓([EvidenceKind.isNice]: 이유·살아남은 말) 다음 나쁜 짓(깎인 말). 같은 쪽 안에서는 지금 순서를 지킨다. */
    private fun inRecapOrder(): RoastEvidences = RoastEvidences(values.sortedBy { evidence -> if (evidence.kind.isNice()) 0 else 1 })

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

        /** 저장·조회할 때 채우는 근거 카드 최소 수. 리캡 덱은 말풍선 없는 항목 점수 카드를 이 수까지만 채워 싣는다([forRecap]). */
        const val MIN_CARDS = 2

        /** 쪽(착한 짓·나쁜 짓)마다 근거 카드 상한. 선물 덱은 이유·깎인 말, 컷 아래 덱은 살아남은 말·깎인 말이 각각 이 수까지다. */
        const val MAX_PER_SIDE = 4

        /** 리캡 덱 근거 카드(착한 짓·나쁜 짓) 상한. 쪽마다 [MAX_PER_SIDE]장, 모두 여덟 장까지 실린다. */
        const val RECAP_CARDS = MAX_PER_SIDE * 2

        /** 항목 점수 칩 key 머리말. */
        const val DIMENSION_KEY_PREFIX = "dimension_"
        private const val MAX_GIFT_REASONS = MAX_PER_SIDE
        private const val MAX_GIFT_CUTS = MAX_PER_SIDE
        private const val MAX_COAL_CUTS = MAX_PER_SIDE
        private const val MAX_COAL_KEEPS = MAX_PER_SIDE
        private const val DIMENSION_CHIP_SUFFIX = " 점수"
        private const val POINT_UNIT = "점"
        private val CUT_POINTS: BigDecimal = BigDecimal(GiftVerdict.CUT_POINTS)

        /** 모든 항목 점수 칩 key. */
        fun dimensionKeys(): List<String> = ScoreDimension.entries.map { dimension -> DIMENSION_KEY_PREFIX + dimension.key }

        /** 판정([passed])마다 [kind] 근거 카드 상한. 선물 덱은 이유·깎인 말, 석탄 덱은 깎인 말·살아남은 말이 각각 [MAX_PER_SIDE]장이고 판정과 맞지 않는 종류는 0이다. */
        fun limitOf(kind: EvidenceKind, passed: Boolean): Int = when (kind) {
            EvidenceKind.REASON -> if (passed) MAX_GIFT_REASONS else 0
            EvidenceKind.CUT -> if (passed) MAX_GIFT_CUTS else MAX_COAL_CUTS
            EvidenceKind.KEEP -> if (passed) 0 else MAX_COAL_KEEPS
        }

        private fun dimensionFact(dimension: ScoreDimension, dimensions: ScoreComponents): RoastChipFact {
            val points = dimensions.scoreOf(dimension).setScale(0, RoundingMode.HALF_UP).toDouble()
            val chip = RoastChip(dimension.label + DIMENSION_CHIP_SUFFIX, DossierFormat.amount(points, POINT_UNIT))
            return RoastChipFact(DIMENSION_KEY_PREFIX + dimension.key, chip, dimension = dimension.key)
        }
    }
}
