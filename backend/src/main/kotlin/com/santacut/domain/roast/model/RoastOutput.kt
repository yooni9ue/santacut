package com.santacut.domain.roast.model

import tools.jackson.databind.JsonNode

/**
 * 작가 응답 JSON(리캡 덱 스키마)을 읽은 값. 15판처럼 필드마다 후보 배열이 오면 첫 후보를 담고(후보 고르기는 [RoastCandidates]), 14판까지처럼 한 문자열이 오면 그 문자열을 담는다.
 * 빠진 필드는 빈 문자열·빈 목록이라 검증에서 떨어진다.
 */
class RoastOutput(
    val verdictLine: String,
    val evidence: EvidenceDrafts,
    val conclusion: ConclusionDraft,
) {
    /** 실릴 문장 전부(판정 한 줄, 근거 카드 한 줄, 칭호, 마지막 한 줄, 산타의 한마디, 캐릭터 한 줄). 편집이 다듬은 문장이 실렸는지 셀 때 쓴다. */
    fun texts(): List<String> = listOf(verdictLine) + evidence.lines() + listOf(conclusion.title, conclusion.finalLine, conclusion.santaMemo, conclusion.personaLine)

    /** 응답 전체에 쓴 허용 유행어 수. 덱 전체 상한을 넘었는지 볼 때 쓴다. */
    fun slangCount(rules: RoastRules): Int = rules.slangCountIn(verdictLine) + evidence.slangCount(rules) + conclusion.slangCount(rules)

    /** 결론 대표 말을 서버가 맞는 줄로 바꿔 끼운 응답([ConclusionDraft.resolved]). [kept]는 앞 응답에서 받아 둔 근거 카드다. */
    fun resolved(brief: RoastBrief, kept: EvidenceDrafts = EvidenceDrafts.EMPTY): RoastOutput =
        RoastOutput(verdictLine, evidence, conclusion.resolved(brief, evidence, kept))

    companion object {
        private const val VERDICT_LINE = "verdict_line"
        private const val EVIDENCE = "evidence"
        private const val CONCLUSION = "conclusion"

        fun from(node: JsonNode): RoastOutput = RoastOutput(
            RoastJson.textOf(node, VERDICT_LINE), EvidenceDrafts.from(node.path(EVIDENCE)), ConclusionDraft.from(node.path(CONCLUSION)),
        )
    }
}
