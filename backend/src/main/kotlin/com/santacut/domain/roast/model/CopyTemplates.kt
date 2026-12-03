package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.Slots

/**
 * 대체 라벨이나 대체 한 줄 후보 목록(roast/fallback.json). [PHRASE]가 든 후보는 칩의 입버릇 표기를 넣어 쓰는 틀이고, 없는 후보는 그대로 쓰는 고정 문장이다.
 * 틀을 채울 수 있으면 틀을, 채울 수 없으면(입버릇이 없거나 넣고 나서 너무 길면) 고정 문장을 쓴다. JSON에서는 배열 하나로 읽고 쓴다.
 */
class CopyTemplates @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: List<String>,
) {
    @JsonValue
    fun toList(): List<String> = values.toList()

    fun isEmpty(): Boolean = values.isEmpty()

    /** 후보 수. */
    fun size(): Int = values.size

    /** 고정 문장이 하나도 없는지. 틀을 채우지 못할 때 쓸 문장이 있어야 한다. */
    fun lacksPlain(): Boolean = values.none { template -> PHRASE !in template }

    /** 입버릇 자리 없는 고정 문장. 작가가 베끼면 안 되는 예시 문장([ExampleLines])에 넣는다. */
    fun plainTexts(): List<String> = values.filterNot { template -> PHRASE in template }

    /**
     * [index]번째(0부터, 돌려 씀) 문장. 입버릇 [phrase]로 채운 틀이 [maxLength]자 안이면 그 틀들 가운데서, 아니면 고정 문장 가운데서 고른다.
     * 틀은 입버릇을 작은따옴표로 감싸 든다. 칩에 찍힌 표기를 그대로 옮긴 것이라 말투·인용 검사에서 문장 낱말로 치지 않는다.
     */
    fun pick(index: Int, phrase: String?, maxLength: Int): String {
        val pool = candidates(phrase, maxLength)
        return pool[index.mod(pool.size)]
    }

    /** [pick]이 고르는 후보: 입버릇 [phrase]로 채운 틀 가운데 [maxLength]자 안인 것, 없으면 고정 문장 전부. */
    fun candidates(phrase: String?, maxLength: Int): List<String> {
        val filled = phrase?.let { value ->
            values.filter { template -> PHRASE in template }.map { template -> filled(template, value) }
                .filter { text -> text.codePointCount(0, text.length) <= maxLength }
        }.orEmpty()
        return filled.ifEmpty { values.filterNot { template -> PHRASE in template } }
    }

    /** 입버릇 [phrase]로 채운 틀 전부(입버릇이 없으면 틀은 빼고)와 고정 문장 전부. 버릇 이름 후보를 모두 펼칠 때 쓴다. */
    fun allFilled(phrase: String?): List<String> =
        values.mapNotNull { template -> if (PHRASE in template) phrase?.let { value -> filled(template, value) } else template }

    /**
     * 틀의 [PHRASE] 자리를 채움말 [fillers]로 채워 [maxLength]자 안이고 [grounded]를 통과하는 첫 문장. 채움말은 앞에서부터, 틀은 [index] 자리부터 돌려 본다.
     * 근거와 겹치는 문장이 없으면 [maxLength]자 안에 드는 첫 채움말 문장이고, 그것도 없으면(채움말이 없으면) 고정 문장 가운데 [index]번째다.
     * 산타의 한마디를 대표 버릇 이름으로 채울 때 쓴다.
     */
    fun pickGrounded(index: Int, fillers: List<String>, maxLength: Int, grounded: (String) -> Boolean): String {
        val templates = rotated(values.filter { template -> PHRASE in template }, index)
        val filled = fillers.flatMap { filler -> templates.map { template -> filled(template, filler) } }
            .filter { text -> text.codePointCount(0, text.length) <= maxLength }
        val plain = plainTexts()
        return filled.firstOrNull(grounded) ?: filled.firstOrNull() ?: plain[index.mod(plain.size)]
    }

    private fun rotated(list: List<String>, index: Int): List<String> {
        if (list.isEmpty()) return list
        val start = index.mod(list.size)
        return list.drop(start) + list.take(start)
    }

    companion object {
        val EMPTY = CopyTemplates(emptyList())

        /** 입버릇 표기를 넣을 자리. */
        const val PHRASE = "{phrase}"

        /** 틀 [template]의 입버릇 자리를 [value]로 채운다. 자리 바로 뒤에 적은 조사는 값의 끝소리에 맞춰 고친다([Slots.fill], 17차 '4번로'). */
        private fun filled(template: String, value: String): String = Slots.of(PHRASE_SLOT to value).fill(template)

        private const val PHRASE_SLOT = "phrase"
    }
}
