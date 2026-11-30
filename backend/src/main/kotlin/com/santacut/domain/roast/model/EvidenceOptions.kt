package com.santacut.domain.roast.model

/**
 * 작가 응답 근거 카드 하나의 문장 후보(작가 프롬프트 15판의 label_options, line_options). 서버가 후보 가운데 떨어지지 않고 벌점이 가장 적은 짝을 고른다([RoastCandidates]).
 * 14판처럼 한 문자열만 왔으면 후보가 하나다.
 */
data class EvidenceOptions(val labels: List<String>, val lines: List<String>) {
    /** [draft]에 라벨과 한 줄 후보를 짝지어 끼운 모든 카드(라벨 순서, 다음 한 줄 순서). 한쪽 후보가 비면 [draft]의 값을 쓴다. */
    fun draftsFor(draft: EvidenceDraft): List<EvidenceDraft> {
        val labelOptions = labels.ifEmpty { listOf(draft.label) }
        val lineOptions = lines.ifEmpty { listOf(draft.line) }
        return labelOptions.flatMap { label -> lineOptions.map { line -> draft.copy(label = label, line = line) } }
    }
}
