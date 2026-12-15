package com.santacut.domain.roast.model

/**
 * 근거 카드 칩 후보 목록. 앞자리일수록 세게 튀는 칩이다. 작가가 쓰지 못했거나 검증에 떨어졌을 때 통계 카드(말풍선 없이 칩만 크게)를 만든다.
 */
class RoastChipFacts(private val values: List<RoastChipFact>) {
    fun size(): Int = values.size

    /**
     * 슬롯 수 [slots]만큼 덱 순서(이유, 깎인 말, 살아남은 말)로 통계 카드를 만든다. 칩은 덱 안에서 한 번만 쓰고,
     * 그 종류에 쓸 수 있는 칩([RoastChipFact.fallsBackAs]: 살아남은 말은 좋은 쪽만)을 앞자리(더 튀는 칩)부터 쓴다. 중립 칩(달별 기복, 근무시간 비율 등)은 쓰지 않는다.
     * 깎인 말과 같은 버릇([RoastChipFact.topic])은 이유·살아남은 말로, 이유·살아남은 말과 같은 버릇은 깎인 말로 쓰지 않는다.
     * 고마워 칩은 다른 사실 뒤에 있어 나쁜 쪽 칩이 모자랄 때만 깎인 말 한 장을 채운다. 맞는 칩이 모자라면 있는 만큼만 만든다
     * (빈 종류는 덱에 실을 때 항목 점수 카드로 채운다, [RoastEvidences.completedFor]).
     * 이미 덱에 있는 근거 [taken]의 칩은 쓰지 않고, 대체 문구는 [taken]의 같은 종류 카드 다음 순번에 시드 [seed]를 더한 자리부터 돌려 쓴다.
     * 덱에 이미 나온 펀치(받아 둔 카드와 앞서 만든 통계 카드의 둘째 박자)는 다시 쓰지 않는다.
     * 다른 카드가 이미 말한 버릇(같은 [RoastChipFact.topic])은 어느 종류로도 다시 쓰지 않는다. 본인 말풍선을 붙일 수 있는 칩([quotable])이 있으면
     * 그 칩을 통계 칩보다 먼저 쓴다. [sameHabit]은 반대편 카드와 버릇이 겹치는지 더 보는 검사다(입버릇이 반대편 말풍선에 든 경우 등).
     * [avoidRoom]이면 방 효과를 말하는 대체 문구를 빼고 고른다([RoastFallback.evidenceOf]).
     */
    fun fallbackEvidence(
        slots: RoastSlots,
        fallback: RoastFallback,
        taken: RoastEvidences = RoastEvidences.EMPTY,
        seed: Int = 0,
        quotable: Set<String> = emptySet(),
        avoidRoom: Boolean = false,
        sameHabit: (RoastChipFact, RoastEvidence) -> Boolean = { _, _ -> false },
    ): RoastEvidences {
        val used = taken.chipKeys().toMutableSet()
        val cards = mutableListOf<RoastEvidence>()
        EvidenceKind.entries.forEach { kind ->
            (0 until slots.countOf(kind)).forEach { index ->
                val open = values.filter { fact ->
                    fact.key !in used && fact.fallsBackAs(kind) && !isUnfairCut(fact, kind) && !clashes(fact, kind, taken.toList() + cards, sameHabit)
                }
                (open.firstOrNull { fact -> fact.key in quotable } ?: open.firstOrNull())?.let { fact ->
                    used += fact.key
                    cards += fallback.evidenceOf(
                        kind, taken.countOf(kind) + index, fact, seed = seed, deckLines = (taken.toList() + cards).map(RoastEvidence::line), avoidRoom = avoidRoom,
                    )
                }
            }
        }
        return RoastEvidences(cards)
    }

    /**
     * 착한 짓·나쁜 짓 쪽마다 덱의 빈 자리(쪽마다 [RoastEvidences.MAX_PER_SIDE]장까지)를 채울 서버 카드 후보(2026-12-15 운영 피드백: 나쁜 짓 0장 덱, 오너 요구 "항목 더"). 판정([passed])의 착한 짓 종류(선물 덱 이유, 컷 아래 덱 살아남은 말)
     * [SPARES_PER_SIDE]장과 깎인 말 [SPARES_PER_SIDE]장을 만든다. 착한 짓은 좋은 쪽([ChipDirection.GOOD]), 나쁜 짓은 나쁜 쪽([ChipDirection.BAD]) 칩만 쓰고
     * 어느 쪽으로도 읽히는 칩은 쓰지 않는다. 0번 칩과 보통보다 적은 쪽 칩은 못 한 것을 짚는 칩이라 빼고, 칩 값은 서버가 센 그대로다(숫자를 만들지 않는다).
     * 라벨과 한 줄은 대체 문장([RoastFallback.evidenceOf])이다. 나머지 고르기 규칙은 [fallbackEvidence]와 같다.
     */
    fun sideSpares(
        passed: Boolean,
        fallback: RoastFallback,
        taken: RoastEvidences = RoastEvidences.EMPTY,
        seed: Int = 0,
        quotable: Set<String> = emptySet(),
        avoidRoom: Boolean = false,
        sameHabit: (RoastChipFact, RoastEvidence) -> Boolean = { _, _ -> false },
    ): RoastEvidences {
        val niceSlots = if (passed) RoastSlots(SPARES_PER_SIDE, 0, 0) else RoastSlots(0, 0, SPARES_PER_SIDE)
        val nice = only(ChipDirection.GOOD).fallbackEvidence(niceSlots, fallback, taken, seed, quotable, avoidRoom, sameHabit)
        val naughty = only(ChipDirection.BAD).fallbackEvidence(
            RoastSlots(0, SPARES_PER_SIDE, 0), fallback, RoastEvidences(taken.toList() + nice.toList()), seed, quotable, avoidRoom, sameHabit,
        )
        return RoastEvidences(nice.toList() + naughty.toList())
    }

    /** [direction] 쪽이면서 0번도 보통보다 적은 쪽도 아닌 칩만 남긴 후보. */
    private fun only(direction: ChipDirection): RoastChipFacts =
        RoastChipFacts(values.filter { fact -> fact.direction == direction && fact.chip.count() != 0 && !fact.chip.isLowSide() })

    /**
     * 횟수가 적은 칩([RoastChip.isFewTimes])을 깎인 말 대체 카드로 쓰려는지. 몇 번 안 친 말로 점수를 깎았다고 하면 억울한 놀림이라 대체 카드로는 쓰지 않는다
     * (빈 깎인 말 자리는 덱에 실을 때 항목 점수 카드로 채운다). 작가가 본인 말풍선과 함께 고른 카드는 그대로 받는다.
     */
    private fun isUnfairCut(fact: RoastChipFact, kind: EvidenceKind): Boolean = kind == EvidenceKind.CUT && fact.chip.isFewTimes()

    /** [key] 칩 후보. 없으면 null이다. */
    fun find(key: String): RoastChipFact? = values.find { fact -> fact.key == key }

    /**
     * [fact]를 [kind] 자리에 쓰면 덱 [cards]의 다른 카드와 같은 버릇을 말하는지. 같은 버릇 묶음은 어느 종류든 겹친 것이고,
     * 반대편 카드(깎인 말 ↔ 이유·살아남은 말)와는 [sameHabit]으로도 본다.
     */
    private fun clashes(fact: RoastChipFact, kind: EvidenceKind, cards: List<RoastEvidence>, sameHabit: (RoastChipFact, RoastEvidence) -> Boolean): Boolean =
        cards.any { card ->
            val opposite = (card.kind == EvidenceKind.CUT) != (kind == EvidenceKind.CUT)
            (find(card.chipKey)?.topic ?: card.chipKey) == fact.topic || (opposite && sameHabit(fact, card))
        }

    companion object {
        val EMPTY = RoastChipFacts(emptyList())

        /**
         * 쪽마다 만드는 서버 카드 후보 수. 덱의 빈 자리를 쪽마다 [RoastEvidences.MAX_PER_SIDE]장까지 채우고(2026-12-15), 후보가 덱의 대표 말과 겹치면 다음 후보를 쓰도록 한 장을 더 둔다.
         * 칩이 모자라면 이보다 적게 만든다(숫자를 지어내지 않는다).
         */
        const val SPARES_PER_SIDE = RoastEvidences.MAX_PER_SIDE + 1
    }
}
