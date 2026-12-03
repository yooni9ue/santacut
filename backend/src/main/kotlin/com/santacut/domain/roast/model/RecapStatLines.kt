package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.Graphemes
import com.santacut.domain.dossier.model.Slots
import com.santacut.domain.dossier.model.TemplateSeed

/**
 * 기록 카드 한 자리의 문구 후보(recap/stats.json의 문자열 배열). 슬롯(`{phrase}`, `{room:이}`)을 서버 값으로 채워 쓰고, 채운 뒤 길이 상한을 넘는 후보는 쓰지 않는다.
 * 길이는 사람이 보는 글자 수([lengthOf], 자소 묶음)로 잰다.
 */
class RecapStatLines @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: List<String>,
) {
    @JsonValue
    fun toList(): List<String> = values.toList()

    fun size(): Int = values.size

    /** 앞에서부터 [slots]로 다 채울 수 있고 채운 글이 [maxLength]자 이하인 첫 후보. 없으면 null이다. 선호 순서가 있는 자리(큰 값, 덧붙는 사실)에 쓴다. */
    fun firstFilled(slots: Slots, maxLength: Int): String? = filledWithin(slots, maxLength).firstOrNull()

    /** [firstFilled]로 고른 후보가 첫 후보인지. 큰 값이 줄인 꼴(횟수 없이 입버릇만)로 내려갔는지 볼 때 쓴다. */
    fun isFirstFilled(slots: Slots, maxLength: Int): Boolean =
        values.firstOrNull()?.let(slots::fillOrNull)?.let { text -> lengthOf(text) <= maxLength } ?: false

    /** 채울 수 있고 [maxLength]자 이하인 후보 가운데 [seed]로 하나를 고른다. 없으면 null이다. */
    fun pick(seed: TemplateSeed, slots: Slots, maxLength: Int): String? = filledWithin(slots, maxLength).let(seed::pickFrom)

    /**
     * [pick]과 같되 [accepts]를 통과하는 후보만 고른다(16차: 덱 숫자와 거꾸로인 방향 말을 빼는 데 쓴다). 산타 혼잣말·한 줄에 쓴다.
     * 혼잣말은 늘 덱 값 슬롯을 품어([dataSlotViolations]) 숫자는 슬롯 값(시각, 달, 횟수)으로만 들어온다.
     */
    fun pickAccepted(seed: TemplateSeed, slots: Slots, maxLength: Int, accepts: (String) -> Boolean): String? =
        filledWithin(slots, maxLength).filter(accepts).let(seed::pickFrom)

    /**
     * [pickAccepted]와 같되 덱 값 슬롯(방 이름·여럿 표시 말고)을 가장 많이 품은 후보만 고른다(18차). 덱 값이 하나도 없는 후보뿐이면 null이다.
     * 18차 심사: '하루 마감은 단톡으로 치는 타입', '놀릴 게 없어서 산타가 당황함' 같은 값 없는 한 줄이 여러 덱에 똑같이 찍혔고,
     * 값 하나('{hour}')만 든 혼잣말도 피크 시각이 같은 두 덱에 똑같이 찍혔다. 값을 둘 품은 후보가 있으면 그것만 고른다.
     */
    fun pickWithData(seed: TemplateSeed, slots: Slots, maxLength: Int, accepts: (String) -> Boolean): String? {
        val candidates = values.mapNotNull { template ->
            slots.fillOrNull(template)?.takeIf { text -> lengthOf(text) <= maxLength && accepts(text) }?.let { text -> dataSlotCount(template) to text }
        }.filter { (count, _) -> count > 0 }
        val most = candidates.maxOfOrNull { (count, _) -> count } ?: return null
        return candidates.filter { (count, _) -> count == most }.map { (_, text) -> text }.let(seed::pickFrom)
    }

    /** 슬롯 이름이 [registered]에 없는 후보의 위반 설명. [path]는 위반 위치다. 순위 말(2위)처럼 숫자가 든 고정문은 한 줄·덧붙는 사실에 쓸 수 있다. */
    fun violations(path: String, registered: Set<String>): List<String> =
        values.flatMap(Slots::namesIn).filterNot(registered::contains).map { name -> "$path: 미등록 슬롯 {$name}" }

    /** 아라비아 숫자를 직접 쓴 후보의 위반 설명. 숫자는 슬롯 값으로만 들어와야 하는 자리(산타 혼잣말, 첫 박자)에 쓴다. 슬롯 이름(`{phrase2}`)의 숫자는 세지 않는다. */
    fun digitViolations(path: String): List<String> =
        values.filter { text -> DIGIT.containsMatchIn(Slots.SLOT.replace(text, "")) }.map { text -> "$path: 숫자를 쓸 수 없다: $text" }

    /**
     * 덱 값 슬롯(방 이름·여럿 표시 말고 시각·입버릇·횟수·달 같은 값)이 없는 후보의 위반 설명. 산타 혼잣말은 덱마다 다른 값을 짚어야 한다(16차: '씻고 누운 뒤가 본게임',
     * '주고받기 비율이 꽤 정직함' 같은 고정문이 여러 덱에 똑같이 찍혔다).
     */
    fun dataSlotViolations(path: String): List<String> =
        values.filter { text -> Slots.namesIn(text).none { name -> name !in PLAIN_SLOTS } }.map { text -> "$path: 덱 값 슬롯이 없다: $text" }

    /** 서로 다른 후보 문구. 덱 안에서 혼잣말이 겹치지 않는지 검사할 때 쓴다. */
    fun distinctTexts(): Set<String> = values.toSet()

    private fun dataSlotCount(template: String): Int = Slots.namesIn(template).filterNot(PLAIN_SLOTS::contains).distinct().size

    private fun filledWithin(slots: Slots, maxLength: Int): List<String> =
        values.mapNotNull(slots::fillOrNull).filter { text -> lengthOf(text) <= maxLength }

    companion object {
        private val DIGIT = Regex("[0-9]")

        /** 덱마다 달라지지 않는 표시 슬롯. 이것만 든 혼잣말은 고정문과 같다. */
        private val PLAIN_SLOTS = setOf(RecapSlot.ROOM, RecapSlot.CROWD)

        /** 사람이 보는 글자 수(자소 묶음 수). 이모지는 결합 이모지도 한 글자다. */
        fun lengthOf(text: String): Int = Graphemes.of(text).size()
    }
}
