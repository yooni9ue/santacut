package com.santacut.domain.roast.model

import tools.jackson.databind.JsonNode

/**
 * 작가 응답의 문장 후보(작가 프롬프트 15판). 판정 한 줄, 근거 카드마다 라벨·한 줄, 칭호, 마지막 한 줄, 산타의 한마디, 캐릭터 한 줄(19판)을 두세 개씩 받는다.
 * 필드마다 후보는 [MAX_OPTIONS]개까지만 본다(검사 비용 상한). 14판처럼 한 문자열만 온 필드는 후보 하나다([RoastJson.textsOf]).
 */
class RoastOptions(
    val verdictLines: List<String>,
    val cards: List<EvidenceOptions>,
    val titles: List<String>,
    val finalLines: List<String>,
    val memos: List<String>,
    val personas: List<String> = emptyList(),
) {
    /** [index]번째 근거 카드의 후보. 없으면 빈 후보다. */
    fun cardAt(index: Int): EvidenceOptions = cards.getOrNull(index) ?: EvidenceOptions(emptyList(), emptyList())

    companion object {
        /** 필드마다 보는 후보 수 상한. */
        const val MAX_OPTIONS = 3
        val EMPTY = RoastOptions(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        private const val VERDICT_LINE = "verdict_line"
        private const val EVIDENCE = "evidence"
        private const val CONCLUSION = "conclusion"
        private const val LABEL = "label"
        private const val LINE = "line"
        private const val TITLE = "title"
        private const val FINAL_LINE = "final_line"
        private const val SANTA_MEMO = "santa_memo"
        private const val PERSONA_LINE = "persona_line"

        fun from(node: JsonNode): RoastOptions {
            val conclusion = node.path(CONCLUSION)
            return RoastOptions(
                texts(node, VERDICT_LINE),
                node.path(EVIDENCE).values().map { card -> EvidenceOptions(texts(card, LABEL), texts(card, LINE)) },
                texts(conclusion, TITLE),
                texts(conclusion, FINAL_LINE),
                texts(conclusion, SANTA_MEMO),
                texts(conclusion, PERSONA_LINE),
            )
        }

        private fun texts(node: JsonNode, field: String): List<String> = RoastJson.textsOf(node, field).take(MAX_OPTIONS)
    }
}
