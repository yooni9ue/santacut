package com.santacut.domain.roast.model

/**
 * 편집 호출이 필드마다 앞세운 문장(작가 프롬프트 17판). 후보 고르기([RoastCandidates])는 떨어지지 않는 후보 가운데 이 순서를 벌점보다 먼저 본다.
 * 다듬은 문장도 다른 후보처럼 모든 검증을 거친다.
 *
 * @property values 필드 이름 → 앞세울 문장 순서(다듬은 문장, 고른 후보)
 * @property rewrites 필드 이름 → 편집이 다듬은 문장. 실제로 실렸는지 로그로 셀 때 쓴다.
 */
class RoastPreferences(private val values: Map<String, List<String>>, private val rewrites: Map<String, String> = emptyMap()) {
    /** [field]의 후보 [candidates] 앞에 앞세울 문장을 붙인 목록(겹침 없음). 앞세운 문장이 없으면 [candidates] 그대로다. */
    fun ordered(field: String, candidates: List<String>): List<String> = (values[field].orEmpty() + candidates).distinct()

    /** [field]에서 [text]의 앞세움 순위. 앞세운 문장은 그 자리(0부터), 나머지는 모두 그 뒤 같은 순위다. 앞세운 문장이 없는 필드는 모두 0이다. */
    fun rankOf(field: String, text: String): Int {
        val preferred = values[field] ?: return 0
        return preferred.indexOf(text).takeIf { index -> index >= 0 } ?: preferred.size
    }

    /** 앞세운 필드 수. */
    fun size(): Int = values.size

    /** 다듬은 문장 수. */
    fun rewriteCount(): Int = rewrites.size

    /** 다듬은 문장 가운데 [output]에 실제로 실린 수. 떨어진 다듬은 문장은 편집이 고른 후보로 돌아간다. */
    fun acceptedRewritesIn(output: RoastOutput): Int = rewrites.values.count { text -> text in output.texts() }

    companion object {
        val NONE = RoastPreferences(emptyMap())
    }
}
