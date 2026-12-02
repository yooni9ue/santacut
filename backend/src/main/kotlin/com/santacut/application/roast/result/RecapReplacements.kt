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
 */
data class RecapReplacements(
    val memo: String?,
    val finalLine: String?,
    val verdictLine: String?,
    val title: String?,
    val evidence: List<RecapEvidenceReplacement> = emptyList(),
) {
    /** [kind] 근거 카드의 대체 라벨. 없으면 null이다. */
    fun evidenceLabelOf(kind: RecapCardKind): String? = evidence.firstOrNull { item -> item.kind == kind }?.label

    /** [kind] 근거 카드의 대체 한 줄. 없으면 null이다. */
    fun evidenceLineOf(kind: RecapCardKind): String? = evidence.firstOrNull { item -> item.kind == kind }?.line

    companion object {
        val NONE = RecapReplacements(null, null, null, null)
    }
}
