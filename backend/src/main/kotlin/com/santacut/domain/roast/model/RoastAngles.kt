package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonValue

/**
 * 덱 하나의 필드별 후보 각도([AngleHint], 작가 프롬프트 17판). 판정 한 줄, 근거 카드 한 줄마다, 마지막 한 줄, 산타의 한마디에 세 각도를 정해 준다:
 * A는 관찰 + 대화 속 반전(훅 표시 줄의 다음 답), B는 덱 밈 틀 메뉴에서 장면에 맞는 틀 하나(맞지 않으면 틀 없이), C는 과장된 결과나 칩 숫자 반전이다(13차).
 * 밈 틀은 덱마다 지금 도는 틀 세 개를 시드 순서로 골라 맞는 자리 하나씩에 정해 준다(틀마다 덱에 한 번). 칭호는 각도 없이 쓴다.
 * 편집 호출([RoastEditRequest])도 이 각도를 보고 덱 안에서 틀이 겹치지 않는 후보를 고른다.
 */
class RoastAngles(private val values: List<AngleHint>) {
    @JsonValue
    fun toList(): List<AngleHint> = values.toList()

    /** [field]에 정해 준 밈 틀. 없으면 null이다. */
    fun frameOf(field: String): String? = values.firstOrNull { hint -> hint.field == field }?.frame

    /** [field]의 각도. 없으면 null이다. */
    fun of(field: String): AngleHint? = values.firstOrNull { hint -> hint.field == field }

    /**
     * 덱의 밈 틀 메뉴(13차). 자리마다 하나씩 정해 주던 틀을 메뉴로 보여 주고, 작가는 장면에 딱 맞는 틀만 쓰고 맞지 않으면 틀 없이 쓴다.
     * 12차 실측에서 정해 준 틀을 장면과 상관없이 끼워 넣어 웃음이 꺾였다.
     */
    fun frameMenu(): List<String> = values.mapNotNull(AngleHint::frame).distinct()

    companion object {
        /** 덱마다 정해 주는 밈 틀 수. */
        const val FRAMES_PER_DECK = 3
        private const val FINAL_LINE_FIELD = ConclusionDraft.FINAL_LINE_FIELD
        private const val MEMO_FIELD = ConclusionDraft.MEMO_FIELD
        private const val EVIDENCE_SLOT = "evidence"
        private const val FINAL_SLOT = "final_line"
        private const val MEMO_SLOT = "santa_memo"
        private const val OBSERVATION =
            "A: 관찰 + 대화 속 반전. 훅 표시 줄이면 다음 답·본인 다음 말을 둘째 문장으로 풀어 쓴다(다른 사람 말 8자 이상 그대로 금지). 표시가 없으면 장면 속 구체 낱말 하나를 뒤집는다"
        private const val MENU = "B: frame_menu에서 이 장면에 딱 맞는 밈 틀 하나만 쓴다. 맞는 틀이 없으면 틀 없이 관찰 + 반전으로 쓴다"
        private const val EXAGGERATION = "C: 과장된 결과나 칩 숫자 반전. 이 버릇이 낳을 터무니없는 다음 단계나, 칩 값이 본인 말을 배신하는 꼴로 맺는다"

        /**
         * 근거 카드 [cards]장 덱의 각도. 밈 틀은 [frames](시드로 돌린 지금 도는 틀) 앞에서부터 맞는 자리(근거 카드는 앞 카드부터, 마지막 한 줄, 산타의 한마디)가
         * 비어 있으면 정해 주고, [FRAMES_PER_DECK]개를 채우면 멈춘다.
         */
        fun of(frames: List<FrameHint>, cards: Int): RoastAngles {
            val evidence = (0 until cards).map { index -> "${EvidenceDrafts.FIELD}[$index]" }
            val assigned = assign(frames, evidence)
            val fields = listOf(RoastChecks.VERDICT_LINE_FIELD) + evidence + listOf(FINAL_LINE_FIELD, MEMO_FIELD)
            return RoastAngles(fields.map { field -> hintOf(field, assigned[field]) })
        }

        private fun assign(frames: List<FrameHint>, evidence: List<String>): Map<String, String> {
            val assigned = linkedMapOf<String, String>()
            frames.forEach { hint ->
                if (assigned.size >= FRAMES_PER_DECK) return@forEach
                val target = when (hint.slot) {
                    EVIDENCE_SLOT -> evidence.firstOrNull { field -> field !in assigned }
                    FINAL_SLOT -> FINAL_LINE_FIELD.takeIf { field -> field !in assigned }
                    MEMO_SLOT -> MEMO_FIELD.takeIf { field -> field !in assigned }
                    else -> null
                }
                if (target != null) assigned[target] = hint.frame
            }
            return assigned
        }

        private fun hintOf(field: String, frame: String?): AngleHint {
            val second = frame?.let { suggested -> "$MENU(이 자리 추천: '$suggested')" } ?: MENU
            return AngleHint(field, listOf(OBSERVATION, second, EXAGGERATION), frame)
        }
    }
}
