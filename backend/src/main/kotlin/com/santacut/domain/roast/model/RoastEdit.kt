package com.santacut.domain.roast.model

import tools.jackson.core.JacksonException
import tools.jackson.databind.ObjectMapper

/**
 * 편집 호출의 응답(작가 프롬프트 17판). 필드마다 고른 후보 번호와 다듬은 문장, 장면 사실 확인(21판)이다([EditPick]).
 * 서버는 이것을 후보 고르기의 선호([RoastPreferences])로만 쓴다: 다듬은 문장은 모든 검증을 다시 거치고, 떨어지면 편집이 고른 후보, 그것도 떨어지면 원래 벌점 순서다.
 * 읽을 수 없는 응답이면 고른 것이 없다(첫 응답을 그대로 쓴다).
 */
class RoastEdit(private val picks: List<EditPick>) {
    /**
     * 편집 요청 [request]의 후보 번호를 문장으로 바꾼 선호. 맡기지 않은 필드나 없는 번호는 버린다. 다듬은 문장이 고른 후보와 같으면 다듬지 않은 것으로 본다.
     * 장면 사실 확인(21판, [EditCheck])이 [EditCheck.FIX]면 고른 원래 후보를, [EditCheck.DROP]이면 그 필드의 원래 후보 전부를 쓰지 못하게 막는다([RoastPreferences.vetoOf]).
     * 막은 필드는 다듬은 문장이 통과하면 그것을 쓰고, 아니면 남은 후보, 그것도 없으면 빈 필드로 남아 고쳐 쓰기 호출이 채운다.
     * [EditCheck.FIX]인데 다듬은 문장이 없거나 고른 후보와 같으면 막지 않는다(고칠 문장 없이 원래 후보만 잃는다).
     * 캐릭터 한 줄은 대체 문장 없이 비우면 안 되는 칸이라 막지 않는다: drop은 keep으로 보고, fix는 다듬은 문장을 앞세우되 그것이 떨어지면 원래 후보를 쓴다.
     */
    fun toPreferences(request: RoastEditRequest): RoastPreferences {
        val ordered = linkedMapOf<String, List<String>>()
        val rewrites = linkedMapOf<String, String>()
        val vetoed = linkedMapOf<String, Set<String>>()
        picks.forEach { pick ->
            val field = request.fieldNamed(pick.field) ?: return@forEach
            val chosen = field.textAt(pick.index)
            val rewrite = pick.rewrite.trim().takeIf { text -> text.isNotEmpty() && text != chosen && text.length <= MAX_REWRITE_LENGTH }
            val check = when {
                pick.field == ConclusionDraft.PERSONA_FIELD -> EditCheck.KEEP
                pick.check == EditCheck.FIX && rewrite == null -> EditCheck.KEEP
                else -> pick.check
            }
            when (check) {
                EditCheck.FIX -> chosen?.let { text -> vetoed[pick.field] = setOf(text) }
                EditCheck.DROP -> vetoed[pick.field] = field.options.map(EditOption::text).toSet()
                EditCheck.KEEP -> Unit
            }
            val texts = listOfNotNull(rewrite, chosen.takeIf { check == EditCheck.KEEP })
            if (texts.isEmpty()) return@forEach
            ordered[pick.field] = texts
            rewrite?.let { text -> rewrites[pick.field] = text }
        }
        return RoastPreferences(ordered, rewrites, vetoed)
    }

    /** 고른 필드 수. */
    fun size(): Int = picks.size

    companion object {
        val EMPTY = RoastEdit(emptyList())
        private const val PICKS = "picks"
        private const val FIELD = "field"
        private const val INDEX = "index"
        private const val REWRITE = "rewrite"
        private const val CHECK = "check"

        /** 다듬은 문장으로 받는 글자 수 상한(폭주 방어). 필드별 글자 수는 검증이 다시 본다. */
        private const val MAX_REWRITE_LENGTH = 120

        /** 이보다 긴 응답은 읽지 않는다(폭주 방어). */
        private const val MAX_RESPONSE_LENGTH = 20_000

        /** 편집 응답 본문 [rawJson]을 읽는다. 비었거나 너무 길거나 JSON 객체가 아니면 [EMPTY]다. */
        fun from(rawJson: String?, objectMapper: ObjectMapper): RoastEdit {
            if (rawJson.isNullOrBlank() || rawJson.length > MAX_RESPONSE_LENGTH) return EMPTY
            val node = try {
                objectMapper.readTree(rawJson)
            } catch (exception: JacksonException) {
                null
            }
            if (node == null || !node.isObject) return EMPTY
            return RoastEdit(
                node.path(PICKS).values().map { pick -> EditPick(
                        RoastJson.textOf(pick, FIELD), RoastJson.intOf(pick, INDEX), RoastJson.textOf(pick, REWRITE), EditCheck.of(RoastJson.textOf(pick, CHECK)),
                    ) },
            )
        }
    }
}
