package com.santacut.domain.roast.model

/**
 * 작가 호출을 거듭하며 받아 둔 결론 조각. 칭호, 대표(대표 말·대표 칩), 마지막 한 줄, 산타의 한마디, 캐릭터 한 줄(19판)을 따로 받는다.
 * 한 조각이 검증에 떨어져도 나머지는 작가 것을 지키고, 빈 조각만 다음 응답에서 채우거나 대체 문장으로 메운다.
 *
 * @property title 받아 둔 칭호. 아직 없으면 null이다.
 * @property hero 대표를 받아 온 응답의 결론. 대표 말·대표 칩만 쓴다. 아직 없으면 null이다.
 * @property finalLine 받아 둔 마지막 한 줄. 아직 없으면 null이다.
 * @property memo 받아 둔 산타의 한마디. 아직 없으면 null이다.
 * @property persona 받아 둔 캐릭터 한 줄. 아직 없으면 null이고, 끝내 없으면 대체 문장 없이 비운다.
 */
data class ConclusionParts(
    val title: String? = null,
    val hero: ConclusionDraft? = null,
    val finalLine: String? = null,
    val memo: String? = null,
    val persona: String? = null,
) {
    /** [field](결론 조각 필드 이름)를 이미 받아 뒀는지. 모르는 필드면 참이다(받을 것이 없다). */
    fun has(field: String): Boolean = when (field) {
        ConclusionDraft.TITLE_FIELD -> title != null
        ConclusionDraft.HERO_FIELD -> hero != null
        ConclusionDraft.FINAL_LINE_FIELD -> finalLine != null
        ConclusionDraft.MEMO_FIELD -> memo != null
        ConclusionDraft.PERSONA_FIELD -> persona != null
        else -> true
    }

    /** 응답 결론 [draft]에서 [field] 조각을 받은 조각들. 모르는 필드면 그대로다. */
    fun with(field: String, draft: ConclusionDraft): ConclusionParts = when (field) {
        ConclusionDraft.TITLE_FIELD -> copy(title = draft.title)
        ConclusionDraft.HERO_FIELD -> copy(hero = draft)
        ConclusionDraft.FINAL_LINE_FIELD -> copy(finalLine = draft.finalLine)
        ConclusionDraft.MEMO_FIELD -> copy(memo = draft.santaMemo)
        ConclusionDraft.PERSONA_FIELD -> copy(persona = draft.personaLine)
        else -> this
    }

    /** 아직 받지 못한 결론 조각 필드(다시 쓰기 대상). 산타의 한마디와 캐릭터 한 줄은 다시 쓰기를 부르지 않아 빼고 본다. */
    fun missingFields(): List<String> = ConclusionDraft.PART_FIELDS.filterNot(::has)

    /**
     * 받아 둔 조각끼리 어긋난 사유. 칭호 틀((칭호))로 쓴 마지막 한 줄이 받아 둔 칭호를 품지 않거나(칭호가 아직 없어도), 산타의 한마디가 마지막 한 줄과 같은 펀치를 쓰면 그 사유다.
     * 다른 응답에서 온 조각이 섞여도 어긋난 짝이 실리지 않게 한다. 어긋나지 않으면 null이다.
     */
    fun pairProblem(brief: RoastBrief, rules: RoastRules): String? {
        val final = finalLine ?: return null
        if (brief.suggestedPunches.titleTemplateUsedIn(final, rules) && title?.let(final::contains) != true) return TITLE_PAIR
        return memo?.let { written -> rules.punchClashIn(final, written) }?.let { mark -> "$MEMO_CLASH($mark)" }
    }

    /** 받아 둔 칭호·마지막 한 줄·산타의 한마디·캐릭터 한 줄의 허용 유행어 수. */
    fun slangCount(rules: RoastRules): Int = listOfNotNull(title, finalLine, memo, persona).sumOf(rules::slangCountIn)

    /** 받아 둔 칭호·마지막 한 줄·산타의 한마디·캐릭터 한 줄. 한 덱에서 같은 밈 틀을 두 번 쓰는지 볼 때 쓴다. */
    fun texts(): List<String> = listOfNotNull(title, finalLine, memo, persona)

    companion object {
        /** 결론 조각 필드. 응답에서 이 순서로 받는다. */
        val FIELDS = ConclusionDraft.PART_FIELDS + ConclusionDraft.MEMO_FIELD + ConclusionDraft.PERSONA_FIELD
        private const val TITLE_PAIR = "칭호 틀 마지막 한 줄이 받아 둔 칭호를 품지 않아 받지 않았다"
        private const val MEMO_CLASH = "산타의 한마디가 받아 둔 마지막 한 줄과 같은 펀치를 써 받지 않았다"
    }
}
