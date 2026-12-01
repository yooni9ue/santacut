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

    /** [pick]과 같되 채운 글에 아라비아 숫자가 든 후보(숫자가 든 입버릇 등)는 뺀다. 산타 혼잣말에 쓴다. */
    fun pickWithoutDigits(seed: TemplateSeed, slots: Slots, maxLength: Int): String? =
        filledWithin(slots, maxLength).filterNot(DIGIT::containsMatchIn).let(seed::pickFrom)

    /** 슬롯 이름이 [registered]에 없는 후보의 위반 설명. [path]는 위반 위치다. 순위 말(2위)처럼 숫자가 든 고정문은 한 줄·덧붙는 사실에 쓸 수 있다. */
    fun violations(path: String, registered: Set<String>): List<String> =
        values.flatMap(Slots::namesIn).filterNot(registered::contains).map { name -> "$path: 미등록 슬롯 {$name}" }

    /** 아라비아 숫자를 직접 쓴 후보의 위반 설명. 숫자가 없어야 하는 자리(산타 혼잣말)에 쓴다. */
    fun digitViolations(path: String): List<String> =
        values.filter(DIGIT::containsMatchIn).map { text -> "$path: 숫자를 쓸 수 없다: $text" }

    /** 서로 다른 후보 문구. 덱 안에서 혼잣말이 겹치지 않는지 검사할 때 쓴다. */
    fun distinctTexts(): Set<String> = values.toSet()

    private fun filledWithin(slots: Slots, maxLength: Int): List<String> =
        values.mapNotNull(slots::fillOrNull).filter { text -> lengthOf(text) <= maxLength }

    companion object {
        private val DIGIT = Regex("[0-9]")

        /** 사람이 보는 글자 수(자소 묶음 수). 이모지는 결합 이모지도 한 글자다. */
        fun lengthOf(text: String): Int = Graphemes.of(text).size()
    }
}
