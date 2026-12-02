package com.santacut.domain.dossier.model

/**
 * 템플릿 슬롯 이름과 서버가 포맷한 값. `{slot}`은 값으로 바꾸고, `{slot:을}`은 그 값의 끝소리에 맞는 조사만 쓴다.
 * 그래서 템플릿은 `'{phrase}'{phrase:을}`처럼 값 슬롯 바로 뒤에 조사 슬롯을 붙여 쓴다.
 */
class Slots(private val values: Map<String, String>) {
    /**
     * [template]의 모든 슬롯에 값이 있는지. 조사 슬롯은 그 값의 끝소리를 알 수 있어야 한다. 'ㄹㅇ'처럼 자모로 끝나는 값이면
     * 조사를 붙인 템플릿은 고르지 않고 조사 없는 템플릿을 고르게 한다.
     */
    fun canFill(template: String): Boolean = SLOT.findAll(template).all { match -> canFill(match) }

    /**
     * 슬롯을 값이나 조사로 바꾼 글. 값이 없는 슬롯이 있으면 [canFill]로 먼저 걸러야 한다.
     * 조사 슬롯 없이 값 슬롯 바로 뒤에 조사를 적은 꼴(`{kind}로`, `{longest}이면`)도 값의 끝소리에 맞춰 고친다(17차: '4번로', '37자이면').
     * 끝소리를 알 수 없는 값(자모로 끝남)이면 적힌 조사를 그대로 둔다. 빈 값(여럿 표시 슬롯)은 조사를 붙일 낱말이 없어 뒤 글을 그대로 둔다
     * (18차: '{crowd}이 말 들리면'의 '이'를 빈 값의 조사로 보고 '가'로 바꿔 '가 말 들리면'이 찍혔다).
     */
    fun fill(template: String): String = filled(template, keepUnknown = false)

    /** [fill]과 같되 값이 없는 슬롯은 그대로 둔다. 일부 슬롯만 채우고 나머지는 뒤에서 채우는 틀(마지막 한 줄 꼴의 {rank})에 쓴다. */
    fun fillKnown(template: String): String = filled(template, keepUnknown = true)

    private fun filled(template: String, keepUnknown: Boolean): String {
        val builder = StringBuilder()
        var cursor = 0
        for (match in SLOT.findAll(template)) {
            builder.append(template, cursor, match.range.first)
            val replaced = if (keepUnknown && match.groupValues[NAME_GROUP] !in values) match.value else replacementOf(match)
            builder.append(replaced)
            cursor = match.range.last + 1
            if (match.groupValues[JOSA_GROUP].isNotEmpty() || match.groupValues[NAME_GROUP] !in values || replaced.isEmpty()) continue
            val trailing = TRAILING_PARTICLE.find(template.substring(cursor)) ?: continue
            val josa = Josa.of(trailing.groupValues[PARTICLE_GROUP]) ?: continue
            if (FinalSound.of(replaced) == FinalSound.UNKNOWN) continue
            builder.append(trailing.groupValues[QUOTE_GROUP]).append(josa.after(replaced))
            cursor += trailing.value.length
        }
        return builder.append(template, cursor, template.length).toString()
    }

    /** 모든 슬롯을 채울 수 있으면 채운 글, 아니면 null이다. */
    fun fillOrNull(template: String): String? = if (canFill(template)) fill(template) else null

    /** 두 슬롯 묶음을 합친다. 같은 이름이면 [other] 값이 이긴다. */
    operator fun plus(other: Slots): Slots = Slots(values + other.values)

    private fun canFill(match: MatchResult): Boolean {
        val value = values[match.groupValues[NAME_GROUP]] ?: return false
        return match.groupValues[JOSA_GROUP].isEmpty() || FinalSound.of(value) != FinalSound.UNKNOWN
    }

    private fun replacementOf(match: MatchResult): String {
        val value = values[match.groupValues[NAME_GROUP]].orEmpty()
        val josa = Josa.of(match.groupValues[JOSA_GROUP]) ?: return value
        return josa.after(value)
    }

    companion object {
        val EMPTY = Slots(emptyMap())

        /** 값 슬롯 바로 뒤(닫는 따옴표 하나는 건너뜀)에 적은 조사. 뒤가 띄어쓰기·문장 부호·끝이어야 조사로 본다('{kind}가득'처럼 낱말이 이어지면 조사가 아니다). */
        private val TRAILING_PARTICLE = Regex("^(['’]?)(으로|이면|이야|이고|이랑|로|면|야|고|랑|을|를|이|가|은|는|과|와)(?=[\\s.,!?~…'\"’)]|$)")
        private const val NAME_GROUP = 1
        private const val JOSA_GROUP = 2
        private const val QUOTE_GROUP = 1
        private const val PARTICLE_GROUP = 2

        /** 슬롯 문법. 이름은 영소문자·숫자·밑줄, 조사는 을/를, 이/가, 은/는, 와/과, 으로/로 중 하나다. */
        val SLOT = Regex("\\{([a-z0-9_]+)(?::(을|를|이|가|은|는|와|과|으로|로))?\\}")

        /** 원문·이름·연락처나 놀리면 안 되는 수치로 이어지는 슬롯. copy.json에 등록했더라도 템플릿에 쓰면 앱을 띄우지 않는다. */
        val FORBIDDEN = setOf(
            "name", "nickname", "partner", "partner_name", "speaker", "quote", "text", "message", "raw",
            "url", "link", "phone", "email", "bleep_word", "heavy_word", "heavy_count", "cry_count", "cry_density", "region",
        )

        /** 이름이 null인 값은 뺀다. */
        fun of(vararg entries: Pair<String, String?>): Slots =
            Slots(entries.mapNotNull { (name, value) -> value?.let { name to it } }.toMap())

        /** [template]에 쓴 슬롯 이름. */
        fun namesIn(template: String): List<String> = SLOT.findAll(template).map { match -> match.groupValues[NAME_GROUP] }.toList()
    }
}
