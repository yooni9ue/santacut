package com.santacut.domain.roast.model

import tools.jackson.databind.JsonNode

/** 작가 응답 JSON을 느슨하게 읽는 도구. 빠졌거나 문자열이 아닌 값은 빈 문자열로 읽어 검증에서 떨어지게 한다. */
object RoastJson {
    /** 후보 배열 필드 이름의 꼬리(line → line_options). 작가 프롬프트 15판부터 문장 필드마다 후보 두세 개를 배열로 받는다. */
    private const val OPTIONS_SUFFIX = "_options"

    /** [field]의 첫 후보([textsOf]). 후보가 없으면 빈 문자열이다. 14판까지의 한 문자열 응답과 15판의 후보 배열 응답을 함께 읽는다. */
    fun textOf(node: JsonNode, field: String): String = textsOf(node, field).firstOrNull().orEmpty()

    /**
     * [field]의 문장 후보. `[field]_options` 배열의 문자열을 먼저, 다음에 [field] 자체(문자열이거나 문자열 배열)를 더한다.
     * 빈 문자열과 겹친 후보는 뺀다. 둘 다 없으면 빈 목록이다.
     */
    fun textsOf(node: JsonNode, field: String): List<String> =
        (stringsOf(node.path(field + OPTIONS_SUFFIX)) + stringsOf(node.path(field))).filter(String::isNotBlank).distinct()

    fun intOf(node: JsonNode, field: String): Int? {
        val value = node.path(field)
        return if (value.isInt) value.asInt() else null
    }

    private fun stringsOf(value: JsonNode): List<String> = when {
        value.isString -> listOf(value.asString())
        value.isArray -> value.values().filter(JsonNode::isString).map(JsonNode::asString)
        else -> emptyList()
    }
}
