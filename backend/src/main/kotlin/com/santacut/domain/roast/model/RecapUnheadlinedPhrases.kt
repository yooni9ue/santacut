package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.PhraseEntries

/**
 * 입버릇 기록 카드의 큰 값에 내세우지 않는 입버릇 key(recap/stats.json의 habit_unheadlined). 화나거나 남을 깎아내리는 말('짜증', '노답')을
 * 올해의 대표 말로 축하하지 않으려는 목록이다. 점수 쪽 나쁜 버릇 목록(facts.json의 phrase.negative)과 따로 둔다: '빨리', '귀찮아'처럼
 * 놀려도 웃긴 입버릇은 기록 카드에 내세운다. '오늘'·'내일'·'또'·'지금'·'그리고' 같은 누구에게나 나오는 말도 여기 둔다(13차 판정: 입버릇 1위가 '오늘'이라 누구에게나 맞는 카드).
 * 큰 값에만 내세우지 않을 뿐 점수·특이도 계산에는 그대로 든다. JSON에서는 배열 하나로 읽는다.
 */
class RecapUnheadlinedPhrases @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: List<String>,
) {
    @JsonValue
    fun toList(): List<String> = values.toList()

    fun toSet(): Set<String> = values.toSet()

    /** 입버릇 사전 [phrases]에 없는 key. 사전에서 빠진 말을 목록에 남겨 두면 막는 줄 알았던 말이 새로 들어와도 모른다. */
    fun violations(phrases: PhraseEntries): List<String> =
        values.filter { key -> phrases.find(key) == null }.map { key -> "habit_unheadlined.$key: 입버릇 사전에 없는 key다" }
}
