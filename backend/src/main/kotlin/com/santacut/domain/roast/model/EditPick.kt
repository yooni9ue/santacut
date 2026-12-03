package com.santacut.domain.roast.model

/**
 * 편집 응답의 필드 하나(작가 프롬프트 17판): 고른 후보 번호 [index]와, 한 번 다듬은 문장 [rewrite](없으면 빈 문자열),
 * 장면 사실 확인 [check](21판, [EditCheck]). 확인 값이 없거나 모르는 값이면 [EditCheck.KEEP]이다.
 *
 * @property field 필드 이름
 */
data class EditPick(val field: String, val index: Int?, val rewrite: String, val check: EditCheck = EditCheck.KEEP)
