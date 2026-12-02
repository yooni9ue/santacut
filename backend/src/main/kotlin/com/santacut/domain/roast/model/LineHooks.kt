package com.santacut.domain.roast.model

/**
 * 본인 줄 번호마다의 훅 표시([HookFlag], 리캡 13차). 앞뒤 창을 가리기 전 원문 메시지 순서로 만들고([LineContexts.hooksOf]), 표시와 반전 글의 창 자리만 쥔다(본문은 쥐지 않는다).
 * 작가 입력에서 칩마다 표시 붙은 줄을 앞세우고, 막별 본인 말풍선을 줄일 때도 표시 붙은 줄을 먼저 남긴다.
 *
 * @property triggers 줄 번호마다 반전을 낸 메시지(다른 사람 답, 본인 다음 말)의 뒤 창 자리(20판). 작가·편집 입력에 그 메시지를 가린 창 글로 싣는다([RoastBrief.flipOf]).
 */
class LineHooks(private val values: Map<Int, Set<HookFlag>>, private val triggers: Map<Int, Int> = emptyMap()) {
    /** [lineId]번 줄의 표시(무게 큰 것부터). 없으면 빈 목록이다. */
    fun flagsOf(lineId: Int?): List<HookFlag> = lineId?.let(values::get).orEmpty().sortedByDescending(HookFlag::weight)

    /** [lineId]번 줄에서 반전을 낸 메시지의 뒤 창 자리. 반전 표시가 없거나 뒤 창에 반전 글이 없으면 null이다. */
    fun triggerOf(lineId: Int?): Int? = lineId?.let(triggers::get)

    /** 표시가 하나라도 붙은 줄 번호. */
    fun flagged(): Set<Int> = values.keys.toSet()

    /** [lineIds]에 칩 숫자 표시([HookFlag.CHIP_NUMBER])를 더한 표시. */
    fun withChipNumbers(lineIds: Collection<Int>): LineHooks =
        LineHooks((values.keys + lineIds).associateWith { id -> values[id].orEmpty() + listOfNotNull(HookFlag.CHIP_NUMBER.takeIf { id in lineIds }) }, triggers)

    /** [lineId]번 줄을 앞세우는 무게(표시 무게의 합). 표시가 없으면 0이다. */
    fun weightOf(lineId: Int): Int = values[lineId].orEmpty().sumOf(HookFlag::weight)

    /**
     * 작가 입력에 싣는 표시. [lineIds] 가운데 표시가 있는 줄만 `줄번호 → 표시 목록`으로 싣는다. 대화 속 반전 표시(다음 답·본인 앞뒤 말)는 앞뒤 창을 함께 싣는 줄 [windowed]에만 싣고,
     * 창이 없는 줄에는 칩 숫자 표시만 싣는다(13차 리뷰: 작가가 볼 수 없는 답을 지어내지 않게 한다).
     */
    fun toInput(lineIds: Collection<Int>, windowed: Set<Int>): Map<String, List<HookFlag>> =
        lineIds.distinct().mapNotNull { id ->
            val flags = flagsOf(id).filter { flag -> id in windowed || flag == HookFlag.CHIP_NUMBER }
            flags.takeIf(List<HookFlag>::isNotEmpty)?.let { shown -> id.toString() to shown }
        }.toMap()

    companion object {
        val EMPTY = LineHooks(emptyMap())
    }
}
