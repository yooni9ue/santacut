package com.santacut.application.roast.result

/**
 * 조회 때 덱 규칙([RecapRepeatBudget])이 작가 글을 바꿀 때 쓰는 서버 대체 글. 판정 구간의 고정 문장, 고정 산타의 한마디, 근거 종류별 고정 라벨·한 줄이다.
 * 대체 문장을 읽을 수 없으면(카탈로그 없이 만든 덱) null이고, 그 자리는 바꾸지 않는다.
 *
 * @property memo 산타의 한마디 대체 글(대표 버릇 없이 쓰는 고정 문장)
 * @property finalLine 마지막 한 줄 대체 글(유행어 없는 구간 문장)
 * @property verdictLine 판정 한 줄 대체 글(유행어 없는 구간 문장)
 * @property title 칭호 대체 글(구간 고정 칭호)
 * @property evidence 근거 종류(REASON, CUT, KEEP)별 고정 라벨과 한 줄. 민감한 근거 카드 글을 바꿀 때 쓴다.
 * @property genericTexts 덱 값 없이 어느 덱에나 같은 서버 고정 문장. [RecapPlainLines]가 덱 값을 품은 문장으로 바꾼다.
 * @property genericTemplates 입버릇 자리만 채우는 근거 한 줄 틀(`{phrase}`). 채운 글도 고정 문장처럼 본다.
 */
data class RecapReplacements(
    val memo: String?,
    val finalLine: String?,
    val verdictLine: String?,
    val title: String?,
    val evidence: List<RecapEvidenceReplacement> = emptyList(),
    val genericTexts: Set<String> = emptySet(),
    val genericTemplates: List<String> = emptyList(),
) {
    private val templatePatterns: List<Regex> = genericTemplates.map { template ->
        Regex(template.split(PHRASE_SLOT).joinToString(ANY_PHRASE, "^", "$") { part -> Regex.escape(part) })
    }

    /** [text]가 덱 값 없는 서버 고정 문장이거나 입버릇 자리만 채운 고정 틀인지. */
    fun isGeneric(text: String?): Boolean = text != null && (text in genericTexts || templatePatterns.any { pattern -> pattern.matches(text) })

    /** [kind] 근거 카드의 대체 라벨. 없으면 null이다. */
    fun evidenceLabelOf(kind: RecapCardKind): String? = evidence.firstOrNull { item -> item.kind == kind }?.label

    /** [kind] 근거 카드의 대체 한 줄. 없으면 null이다. */
    fun evidenceLineOf(kind: RecapCardKind): String? = evidence.firstOrNull { item -> item.kind == kind }?.line

    companion object {
        val NONE = RecapReplacements(null, null, null, null)
        private const val PHRASE_SLOT = "{phrase}"
        private const val ANY_PHRASE = ".{1,20}"
    }
}
