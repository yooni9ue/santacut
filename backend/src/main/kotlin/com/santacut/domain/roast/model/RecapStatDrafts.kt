package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.TemplateSeed

/**
 * 한 종류 기록 카드의 후보 사실. 앞 후보부터 문구를 채워 보고 처음으로 채워지는 것을 카드로 쓴다(입버릇이 없으면 ㅋ, 그것도 없으면 이모지 등).
 */
class RecapStatDrafts(private val values: List<RecapStatDraft>) {
    /** [templates]로 문구를 채운 첫 후보. 템플릿 key마다 [seed]를 갈라 고르고, 한 줄·혼잣말은 [accepts]를 통과한 것만 쓴다. 채워지는 후보가 없으면 null이라 그 종류 카드를 뺀다. */
    fun firstRendered(templates: RecapStatTemplates, seed: TemplateSeed, accepts: (String) -> Boolean = { true }): RecapStat? =
        values.firstNotNullOfOrNull { draft -> templates.find(draft.templateKey)?.render(draft, seed.of(draft.templateKey), accepts) }

    fun isEmpty(): Boolean = values.isEmpty()

    /** 이 후보 뒤에 [other] 후보를 잇는다. */
    operator fun plus(other: RecapStatDrafts): RecapStatDrafts = RecapStatDrafts(values + other.values)

    companion object {
        val EMPTY = RecapStatDrafts(emptyList())

        /** null을 뺀 [drafts]를 이 순서대로 후보로 둔다. */
        fun of(vararg drafts: RecapStatDraft?): RecapStatDrafts = RecapStatDrafts(listOfNotNull(*drafts))
    }
}
