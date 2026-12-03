package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude

/**
 * 근거 카드에 찍는 서버 숫자 칩. 숫자는 늘 서버가 센 값이다. 예: "'고마워'" / "0번".
 *
 * @property note 칩 아래에 붙는 남들과의 비교 문구([ChipNote], 예: "상위 8%급"). 견줄 근거가 없거나 이 필드 전에 저장한 결과면 null이라 저장하지 않는다.
 */
data class RoastChip(
    val label: String,
    val value: String,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val note: String? = null,
) {
    /** 카드에 찍는 칩 글자. 이름과 값을 한 칸 띄워 잇는다(예: `'고마워' 0번`). */
    fun text(): String = "$label $value"

    /** 칩 값이 보통보다 적은 쪽인지(비교 문구가 하위·N분의 1·드문 정도, [ChipNote.isLowSide]). 대체 칭호·버릇 이름을 적은 쪽 문구로 고를 때 쓴다. */
    fun isLowSide(): Boolean = ChipNote.isLowSide(note)

    /** 칩 이름에 작은따옴표로 든 말(입버릇 칩 `'수고'`의 수고). 없으면 null이다. */
    fun quotedPhrase(): String? = QUOTED.find(label)?.groupValues?.get(PHRASE_GROUP)

    /** 칩 값 앞의 횟수('84번'의 84, 쉼표는 뗀다). 숫자로 시작하지 않으면 null이다. 입버릇 칩 가운데 가장 많이 친 것을 고를 때 쓴다. */
    fun count(): Int? = LEADING_NUMBER.find(value)?.value?.replace(COMMA, "")?.toIntOrNull()

    /**
     * 횟수 칩인데 횟수가 [LOW_COUNT]번보다 적은지('헐' 3번). 이런 칩의 대체 문구는 방을 움직였다·귀가 닳았다처럼 잦음을 말하지 않는다([ChipCopy.lowReason]).
     * 'N번에 1번'이나 비율 칩, 숫자로 시작하지 않는 칩은 거짓이다.
     */
    fun isLowCount(): Boolean = !value.contains(EVERY) && count()?.let { found -> found < LOW_COUNT } == true

    /**
     * 몇 번 치긴 했지만 횟수가 적은 칩인지([isLowCount]이고 0번이 아니다). 이런 버릇으로 점수를 깎았다고 하면 억울한 놀림이라 깎인 말 대체 카드와 본인 말 깎인 말 칩으로 쓰지 않는다.
     * 한 번도 안 한 '고마워' 0번은 늘 그렇다는 뜻이라 빼지 않는다.
     */
    fun isFewTimes(): Boolean = isLowCount() && (count() ?: 0) > 0 && value.trim().endsWith(TIMES_UNIT)

    companion object {
        /** 횟수 칩이 이보다 적으면 적은 횟수 문구를 쓴다. */
        const val LOW_COUNT = 5
        private const val EVERY = "번에"

        /** 횟수 칩 값의 단위. 횟수 적은 칩([isFewTimes])은 이 단위로 센 칩('4번')만이다('3분', '2.1개'는 횟수가 아니다). */
        private const val TIMES_UNIT = "번"
        private val LEADING_NUMBER = Regex("^[0-9][0-9,]*")
        private const val COMMA = ","
        private val QUOTED = Regex("'([^']+)'")
        private const val PHRASE_GROUP = 1
    }
}
