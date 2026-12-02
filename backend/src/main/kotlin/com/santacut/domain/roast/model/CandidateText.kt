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

    /**
     * 편집이 고쳐 써야 쓸 수 있는 떨어뜨린 사유(21판). 떨어뜨린 사유가 모두 문장만 고치면 풀리는 기계적 사유([MECHANICAL]: 글자 수, 말풍선 베낌, 대화에 없는 낱말,
     * 숫자 표현, 순위 자리 꼴, 번역투, 맞춤법, 채움말, 예시 옮김, 다른 장면 엮기, 판정 한 줄과 겹친 낱말, 금지어, 1:1 단톡 말, 칩에 없는 시간대, 수치 방향 말, 문장 속 지표 이름, 지표 이름을 붙인 칭호)일 때만 그 사유를 [MAX_REPAIRS]개까지 돌려준다. 라벨 사유나 칩·줄 자리 사유가 섞이면 빈 목록이다.
     * 15차 실측에서 대체 문장 18개 가운데 절반 넘게가 이런 사유였는데, 편집은 통과한 후보만 받아 고칠 기회가 없었다.
     */
    fun repairs(): List<String> {
        val hard = RoastSeverity.hardOf(reasons)
        if (hard.isEmpty() || hard.any { reason -> reason.startsWith(LABEL_PREFIX) || MECHANICAL.none(RoastSeverity.templateOf(reason)::contains) }) return emptyList()
        return hard.take(MAX_REPAIRS)
    }

    /** 편집에 넘길 만한지: 떨어지지 않거나, 낱말 하나만 빼면 되거나, 문장만 고치면 될(기계적 사유만 걸린) 후보다. */
    fun isEditable(): Boolean = passes() || fixWord() != null || repairs().isNotEmpty()

    companion object {
        private const val VALUE_OPEN = "("
        private const val VALUE_CLOSE = ")"
        private const val VALUE_SEPARATOR = ","
        private const val MAX_SOFT = 3
        private const val MAX_REPAIRS = 3
        private const val LABEL_PREFIX = "label:"

        /**
         * 편집이 문장만 고쳐 쓰면 풀리는 떨어뜨린 사유의 틀 머리 표지(21판). 칩·줄 자리, 안전(이름·외모·가린 낱말) 사유는 넣지 않는다.
         * 16차 덱 쪽 검사([DeckWordProblems])의 수치 방향 말, 문장 속 지표 이름, 지표 이름을 붙인 칭호도 문장만 고치면 풀려 넣는다.
     * 22판의 다른 사람 일을 본인 일로 쓴 줄과 음슴체 밖 끝말, 23판의 부풀린 잦음(적은 버릇에 '언제나', '달고 살아')도 문장만 고치면 풀려 넣는다.
         * 건강·돈 사정과 꼴찌 순위 말은 안전·축하 규칙이라 편집에 고쳐 쓰기를 맡기지 않고 그대로 떨어뜨린다.
         */
        private val MECHANICAL = listOf(
            "글자 수", "말풍선 베낌", EvidenceDraft.INVENTED, "숫자 표현", "순위 자리", TextProblems.TRANSLATIONESE, TextProblems.MISSPELLING,
            EvidenceDraft.FILLER, TextProblems.COPIED_RUN, ConclusionDraft.CROSS_DAY, EvidenceDraft.JOINED, "1인칭 시점", "금지 말투",
            ConclusionDraft.SHARED_WITH_VERDICT, "금지어", "둘이 나눈 대화라", "칩이 말하지 않는 시간대",
            DeckWordProblems.DIRECTION, DeckWordProblems.METRIC_NAME, DeckWordProblems.GLUED_TITLE, EvidenceDraft.PARTNER_ACT, TextProblems.NON_EUMSEUM,
            TextProblems.INFLATED_HABIT, "칩 횟수가 받쳐 주지 않는 잦음",
        )

        /** 낱말을 빼고 다듬을 수 있는 사유의 필드 머리. 라벨은 첫 낱말이 바뀌면 상 이름이 무너져 넘기지 않는다. */
        private val FIXABLE_FIELDS = listOf("line: ", "final_line: ")
    }
}
