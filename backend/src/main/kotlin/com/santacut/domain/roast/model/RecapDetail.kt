package com.santacut.domain.roast.model

/**
 * 보조 사실 한 줄([RecapDetailFacts])과 어울리는 기록 카드 종류.
 *
 * @property fact 사실. 카드에는 [RecapFact.trait](예: 제일 바쁜 달 8월 · 40개)를 찍는다.
 * @property kind 어울리는 기록 카드 종류. 숫자 카드나 어느 카드에나 어울리면 null이다.
 */
data class RecapDetail(val fact: RecapFact, val kind: RecapStatKind?)
