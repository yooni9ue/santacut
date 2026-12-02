package com.santacut.domain.roast.model

/**
 * 검증 사유 하나의 무게. [HARD]는 문장을 떨어뜨리고, [SOFT]는 떨어뜨리지 않고 벌점([penaltyOf])만 쌓는다.
 *
 * 리캡 11차(작가 프롬프트 15판)에서 나눴다. 9차 실측에서 작가가 다시 쓸 때마다 새 규칙을 어겨 웃긴 문장까지 대체 문장으로 바뀌었다.
 * 지어낸 숫자·이름·없는 인용·말풍선 베끼기·외모·성별·인격 단정·칩에 없는 시간·잦음·1:1 단톡 말·다른 구간 밈·본인 말투·글자 수·JSON 꼴·칩과 맞지 않는 줄은
 * 그대로 떨어뜨리고(사실과 안전), 말투·박자·되풀이·칭호 다듬기·일반론 같은 맛 규칙은 벌점으로 바꿔 후보 가운데 덜 걸린 문장을 고르는 데만 쓴다([RoastCandidates]).
 * 사유 글은 그대로 두고 틀 머리([templateOf]: 첫 괄호·따옴표 앞, 작가 문장이나 대화에서 온 값이 끼기 전)의 표지 낱말([SOFT_MARKS])로 무게를 가른다.
 * 사유의 값은 늘 괄호나 따옴표 안에 끼우므로('말풍선 베낌(…)'), 값에 '일반론' 같은 표지가 들어 있어도 떨어뜨리는 사유가 벌점으로 바뀌지 않는다.
 * 표지에 없는 사유는 늘 [HARD]다(새 규칙이 실수로 무르게 들어가지 않게 한다).
 */
enum class RoastSeverity {
    HARD,
    SOFT,
    ;

    companion object {
        /**
         * 벌점 사유의 표지 낱말. 사유 글에 하나라도 들면 [SOFT]다. 칭찬을 뒤집는 '말풍선'(칩과 맞지 않는 줄)은 표지가 달라 [HARD]로 남는다.
         * 칭호 글자 수는 상한을 조금 넘긴 것('칭호가 조금 길다')만 벌점이고, 그보다 길면 글자 수 사유라 떨어진다.
         */
        val SOFT_MARKS = listOf(
            "끝이 밋밋하다", "한 박자 묘사다", "두 박자를 쉼표로", "문장 끝 표시가 없다", "버릇 묘사로 끝난다", "칭찬 평가",
            "첫 박자가", "칩·말풍선을 되읽는다", "칩 이름을 그대로 옮겼다", "틀 끝말만", "일반론", "구간·판정만 되읽는다", "판정 자리가 비었거나",
            "판정 틀보다 박자가 많다", "고마워 칩으로 이끌지", "칭호가 서술형", "칭호가 추상 명사", "칭호 끝말 금지", "칭호 안에 금지 끝말", "칭호가 곳·추상",
            "구간 이름을 되풀이한 칭호", "칭호 금지어", "칭호가 이 사람의 버릇", "칭호가 조금 길다", "라벨이 말풍선을 그대로 옮겼다", "라벨이 같은 뜻 말을",
            "앞 카드 라벨과 첫머리", "판정 한 줄을 그대로 옮긴 라벨", "같은 줄기를 되풀이", "앞 카드와 같은 낱말", "같은 밈 틀", "칭찬 카드가 모두",
            "방·단톡·분위기·공기로 열었다", "앞 카드와 같은 이야기", "예시 상투 문구", "어색한 말 짝", "같은 펀치", "칭찬 뒤집기 말", "유행어는 필드마다 하나까지",
            "대표 사실 칩", "다른 말풍선의 일을", "닳은 판결 끝말", "첫 문장이 말풍선을 다시 말한다", "지어낸 장면 낱말",
            "부인 꼬리표를 또", "밋밋한 인사말", "닳은 결론 끝말", "대표 버릇 낱말이 빠졌다", ConclusionDraft.RESTATED_STAT, ConclusionDraft.PERSONA_RESTATED,
            EvidenceDraft.MISSED_FLIP, TextProblems.TRANSLATIONESE_SOFT, "둘째 박자가 서술만", TextProblems.STALE_FRAME, TextProblems.PERSONA_NUMBERS,
            "둘째 박자가 장면 밖", ConclusionDraft.SCENE_REPEAT,
        )

        /**
         * 벌점이 무거운 사유의 표지 낱말과 그 무게. 12차(작가 프롬프트 16판)에서 더했다. 근거 카드 둘째 박자의 칭찬 평가·버릇 묘사, 마지막 한 줄의 닳은 판결 끝말('자루행')은
         * 펀치·결론의 대화에 없는 낱말('새벽 자취 요리', '회비 장부째로')도 비유일 수 있어 떨어뜨리지 않지만 무겁게 민다. 이런 사유는
         * 다른 맛 사유가 몇 개 겹친 후보보다도 뒤로 밀려야 한다(10차 실측 사유 카드 둘째 박자 '따뜻함 폭발함', 마지막 한 줄 여섯 개 모두 '자루행').
         */
        private val HEAVY_MARKS = listOf(
            "둘째 박자가 칭찬 평가로 끝난다", "둘째 박자가 버릇 묘사로 끝난다", "닳은 판결 끝말", "지어낸 장면 낱말", "닳은 결론 끝말", "대표 버릇 낱말이 빠졌다",
            ConclusionDraft.RESTATED_STAT, "둘째 박자가 서술만", TextProblems.STALE_FRAME, TextProblems.PERSONA_NUMBERS, "둘째 박자가 장면 밖", ConclusionDraft.SCENE_REPEAT,
        )
        private const val HEAVY_PENALTY = 5
        private const val PENALTY = 1

        /** 사유 틀 머리를 끊는 자리: 값을 감싸는 괄호와 따옴표·낫표의 여는 글자. */
        private val VALUE_START = Regex("[('\"‘“「『]")

        /** [reason]의 무게. 틀 머리([templateOf])만 본다. */
        fun of(reason: String): RoastSeverity {
            val template = templateOf(reason)
            return if (SOFT_MARKS.any(template::contains)) SOFT else HARD
        }

        /** [reason]에서 값이 끼기 전 틀 머리. 첫 괄호·따옴표 앞까지다. 값이 없으면 사유 전체다. */
        fun templateOf(reason: String): String = VALUE_START.find(reason)?.let { start -> reason.substring(0, start.range.first) } ?: reason

        fun isHard(reason: String): Boolean = of(reason) == HARD

        /** [reasons] 가운데 떨어뜨리는 사유. */
        fun hardOf(reasons: List<String>): List<String> = reasons.filter(::isHard)

        /** [reasons]의 벌점. 벌점 사유 하나에 1점, 무거운 사유([HEAVY_MARKS])는 [HEAVY_PENALTY]점이다. 후보 고르기에서 덜 걸린 문장을 앞세운다. */
        fun penaltyOf(reasons: List<String>): Int = reasons.filter { reason -> of(reason) == SOFT }.sumOf { reason ->
            if (HEAVY_MARKS.any(templateOf(reason)::contains)) HEAVY_PENALTY else PENALTY
        }
    }
}
