package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 저장한 입버릇 TOP 목록. 순서가 순위다. JSON에서는 배열 하나로 읽고 쓴다.
 */
class PhraseTallies @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: List<PhraseTally>,
) {
    @JsonValue
    fun toList(): List<PhraseTally> = values.toList()

    fun isEmpty(): Boolean = values.isEmpty()

    /**
     * 지금 사전 [entries]로 다시 읽은 목록. 저장 뒤 사전에서 빠진 말은 빼고, 표기와 분류는 지금 사전 것을 쓴다.
     * 문제가 된 어휘를 사전에서 지우면 배포만으로 모든 조서에서 사라지게 하려는 것이다.
     */
    fun refreshedBy(entries: PhraseEntries): PhraseTallies =
        PhraseTallies(values.mapNotNull { tally -> entries.find(tally.key)?.tally(tally.count, tally.surface, tally.surfaceCount, tally.firstAt) })

    /**
     * 카드에 찍는 횟수([PhraseTally.shownCount], 본인이 가장 많이 친 꼴의 횟수) 순으로 다시 늘어놓은 목록. 같으면 원래 순서다.
     * '고마워' 묶음 70번이 1위여도 실제로 친 꼴은 55번이라, 60번 친 다른 말 위에 '1위'로 찍히지 않게 한다.
     */
    fun byShownCount(): PhraseTallies = PhraseTallies(values.sortedByDescending(PhraseTally::shownCount))

    /** [rank]위(1부터) 말. 없으면 null이다. */
    fun at(rank: Int): PhraseTally? = values.getOrNull(rank - 1)

    /** 순서대로 보아 [matches]를 만족하는 첫 말. 없으면 null이다. 리캡 입버릇 카드가 내세울 말을 고를 때 쓴다. */
    fun firstMatching(matches: (PhraseTally) -> Boolean): PhraseTally? = values.firstOrNull(matches)

    /** 장부 줄. '1위 진짜 2,104번'처럼 순위, 본인이 친 꼴, 그 꼴의 횟수만 적고 [limit]개까지다. 공유할 수 있다. */
    fun ledgerLines(limit: Int): List<LineDraft> = values.take(limit).mapIndexed { index, tally ->
        LineDraft(DossierFormat.rank(index + 1) + SPACE + tally.shownPhrase() + SPACE + DossierFormat.times(tally.shownCount()), true)
    }

    companion object {
        private const val SPACE = " "
    }
}
