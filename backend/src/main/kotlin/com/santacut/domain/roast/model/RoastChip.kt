package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude

/**
 * 근거 카드에 찍는 서버 숫자 칩. 숫자는 늘 서버가 센 값이다. 예: "'고마워'" / "0번".
 *
 * @property note 칩 아래에 붙는 남들과의 비교 문구([ChipNote], 예: "전국 상위 8%"). 견줄 근거가 없거나 이 필드 전에 저장한 결과면 null이라 저장하지 않는다.
 */
data class RoastChip(
    val label: String,
    val value: String,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val note: String? = null,
) {
    /** 카드에 찍는 칩 글자. 이름과 값을 한 칸 띄워 잇는다(예: `'고마워' 0번`). */
    fun text(): String = "$label $value"

    /** 칩 이름에 작은따옴표로 든 말(입버릇 칩 `'수고'`의 수고). 없으면 null이다. */
    fun quotedPhrase(): String? = QUOTED.find(label)?.groupValues?.get(PHRASE_GROUP)

    /** 칩 값 앞의 횟수('84번'의 84, 쉼표는 뗀다). 숫자로 시작하지 않으면 null이다. 입버릇 칩 가운데 가장 많이 친 것을 고를 때 쓴다. */
    fun count(): Int? = LEADING_NUMBER.find(value)?.value?.replace(COMMA, "")?.toIntOrNull()

    companion object {
        private val LEADING_NUMBER = Regex("^[0-9][0-9,]*")
        private const val COMMA = ","
        private val QUOTED = Regex("'([^']+)'")
        private const val PHRASE_GROUP = 1
    }
}
