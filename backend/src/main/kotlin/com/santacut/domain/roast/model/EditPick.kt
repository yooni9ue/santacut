package com.santacut.domain.roast.model

/**
 * 편집 응답의 필드 하나(작가 프롬프트 17판): 고른 후보 번호 [index]와, 한 번 다듬은 문장 [rewrite](없으면 빈 문자열).
 *
 * @property field 필드 이름
 */
data class EditPick(val field: String, val index: Int?, val rewrite: String)
