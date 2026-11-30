package com.santacut.domain.roast.model

/**
 * 문장 필드 하나의 후보 전부(작가 프롬프트 17판). 서버 후보 고르기([RoastCandidates.shortlist])가 잰 순서·문맥 그대로이고, 편집 호출([RoastEditRequest])이 이 가운데 고른다.
 *
 * @property field 필드 이름(verdict_line, evidence[0], conclusion.title, conclusion.final_line, santa_memo)
 * @property candidates 후보(겹치는 문장은 하나로)
 * @property chipKey 근거 카드면 그 카드 칩, 아니면 null
 * @property lineId 근거 카드면 그 카드 말풍선 줄 번호, 아니면 null
 */
data class FieldCandidates(val field: String, val candidates: List<CandidateText>, val chipKey: String? = null, val lineId: Int? = null) {
    /** 편집에 넘길 후보([CandidateText.isEditable]). */
    fun editable(): List<CandidateText> = candidates.filter(CandidateText::isEditable)

    companion object {
        /** 문장 후보 [scored]로 만든다. 같은 문장은 앞 것만 남긴다. */
        fun of(field: String, scored: List<CandidateText>): FieldCandidates = FieldCandidates(field, scored.distinctBy(CandidateText::text))

        /**
         * 근거 카드 [field]의 라벨·한 줄 짝 [scored]를 한 줄 후보로 모은다. 한 줄마다 가장 덜 걸린 라벨 짝의 사유를 쓰고, 한 줄 자리는 처음 나온 순서다.
         * 칩 [chipKey]와 줄 [lineId]는 편집이 장면을 보게 싣는다.
         */
        fun ofCards(field: String, chipKey: String, lineId: Int?, scored: List<CandidateText>): FieldCandidates {
            val lines = scored.map(CandidateText::text).distinct()
            val best = lines.mapIndexed { position, line ->
                scored.filter { candidate -> candidate.text == line }
                    .minWith(compareBy({ candidate -> !candidate.passes() }, CandidateText::penalty))
                    .copy(position = position)
            }
            return FieldCandidates(field, best, chipKey, lineId)
        }
    }
}
