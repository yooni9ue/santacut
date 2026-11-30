package com.santacut.domain.roast.model

/**
 * 편집 호출에 넘길 문장 후보 하나와 그 검증 사유(작가 프롬프트 17판).
 *
 * @property position 작가가 낸 후보 자리(0부터). 서버가 정해 준 각도([RoastAngles]) 순서와 같다.
 * @property text 후보 문장
 * @property reasons 이 후보의 검증 사유(떨어뜨리는 사유와 벌점 사유)
 */
data class CandidateText(val position: Int, val text: String, val reasons: List<String>) {
    /** 떨어뜨리는 사유가 없는지. */
    fun passes(): Boolean = reasons.none(RoastSeverity::isHard)

    /** 벌점([RoastSeverity.penaltyOf]). */
    fun penalty(): Int = RoastSeverity.penaltyOf(reasons)

    /**
     * 근거 한 줄·마지막 한 줄을 떨어뜨리는 사유가 대화에 없는 낱말([EvidenceDraft.INVENTED]) 하나뿐일 때 그 낱말. 이런 후보는 버리지 않고 편집에 그 낱말을 뺀 문장으로 다듬게 한다(작가 프롬프트 17판).
     * 11차 실측 1위 탈락 사유(열 번)였고, 낱말 하나 때문에 웃긴 카드가 통째로 대체 문장이 됐다. 아니면 null이다.
     */
    fun fixWord(): String? {
        val hard = RoastSeverity.hardOf(reasons).singleOrNull() ?: return null
        if (EvidenceDraft.INVENTED !in hard || FIXABLE_FIELDS.none(hard::startsWith)) return null
        return hard.substringAfter(VALUE_OPEN, "").substringBefore(VALUE_SEPARATOR).substringBefore(VALUE_CLOSE).trim().takeIf(String::isNotEmpty)
    }

    /** 편집에 보여 줄 벌점 사유의 틀 머리(값을 뗀 것, 많아야 [MAX_SOFT]개). 입력 토큰을 아끼고 대화 낱말을 되싣지 않는다. */
    fun softHeads(): List<String> = reasons.filterNot(RoastSeverity::isHard).map { reason -> RoastSeverity.templateOf(reason).trim().trimEnd(':') }
        .filter(String::isNotBlank).distinct().take(MAX_SOFT)

    /** 편집에 넘길 만한지: 떨어지지 않거나, 낱말 하나만 빼면 될 후보다. */
    fun isEditable(): Boolean = passes() || fixWord() != null

    companion object {
        private const val VALUE_OPEN = "("
        private const val VALUE_CLOSE = ")"
        private const val VALUE_SEPARATOR = ","
        private const val MAX_SOFT = 3

        /** 낱말을 빼고 다듬을 수 있는 사유의 필드 머리. 라벨은 첫 낱말이 바뀌면 상 이름이 무너져 넘기지 않는다. */
        private val FIXABLE_FIELDS = listOf("line: ", "final_line: ")
    }
}
