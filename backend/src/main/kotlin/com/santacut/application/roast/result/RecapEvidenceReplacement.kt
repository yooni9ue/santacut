package com.santacut.application.roast.result

/**
 * 근거 카드 한 종류의 서버 고정 라벨과 한 줄([RecapReplacements.evidence]). 작가 글이 민감한 말을 품었을 때 이 글로 바꾼다.
 *
 * @property kind 근거 카드 종류(REASON, CUT, KEEP)
 * @property label 고정 라벨
 * @property line 고정 한 줄
 */
data class RecapEvidenceReplacement(val kind: RecapCardKind, val label: String, val line: String)
