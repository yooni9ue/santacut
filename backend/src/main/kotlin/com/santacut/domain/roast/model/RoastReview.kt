package com.santacut.domain.roast.model

import tools.jackson.core.JacksonException
import tools.jackson.databind.ObjectMapper

/**
 * 작가 응답 하나를 읽고 검증한 결과. JSON으로 읽을 수 없으면 [output]이 null이고 [checks]에 json 실패 하나만 있다.
 * [candidates]는 편집 호출([RoastEditRequest])에 넘길 필드별 후보다(작가 프롬프트 17판). 읽을 수 없는 응답이면 비었다.
 */
class RoastReview(val output: RoastOutput?, val checks: RoastChecks, val candidates: List<FieldCandidates> = emptyList()) {
    companion object {
        /** 이보다 긴 응답은 읽지 않는다(폭주 방어). */
        private const val MAX_RESPONSE_LENGTH = 100_000

        /**
         * 작가 응답 본문 [rawJson]을 입력 [brief] 기준으로 필드마다 검증한다. 테스트·실측 도구에서도 이 함수 하나로 검증을 돌린다.
         * 비었거나 너무 길거나 JSON 객체가 아니면 읽을 수 없는 응답이다. [kept], [keptConclusion], [keptVerdict]는 다시 쓰기 때 앞 응답에서 받아 둔 근거 카드, 결론 조각, 판정 한 줄이다.
         * 검증 전에 결론 대표 말을 맞는 줄로 바꿔 끼우고([RoastOutput.resolved]), 필드마다 받은 문장 후보 가운데 떨어지지 않고 벌점이 가장 적은 것을 고른다([RoastCandidates]).
         * 편집 호출 뒤에는 편집이 앞세운 문장 [preferences]를 먼저 고른다(다듬은 문장도 같은 검증을 거친다).
         */
        fun of(
            rawJson: String?,
            brief: RoastBrief,
            rules: RoastRules,
            objectMapper: ObjectMapper,
            kept: EvidenceDrafts = EvidenceDrafts.EMPTY,
            keptConclusion: ConclusionParts = ConclusionParts(),
            keptVerdict: String? = null,
            preferences: RoastPreferences = RoastPreferences.NONE,
        ): RoastReview {
            if (rawJson.isNullOrBlank() || rawJson.length > MAX_RESPONSE_LENGTH) return RoastReview(null, RoastChecks.unreadable())
            val node = try {
                objectMapper.readTree(rawJson)
            } catch (exception: JacksonException) {
                null
            }
            if (node == null || !node.isObject) return RoastReview(null, RoastChecks.unreadable())
            val parsed = RoastOutput.from(node).resolved(brief, kept)
            val pick = RoastCandidates.choose(parsed, RoastOptions.from(node), brief, rules, RoastCandidates.Kept(kept, keptConclusion, keptVerdict), preferences)
            val checks = RoastChecks.of(pick.output, brief, rules, kept, keptConclusion, keptVerdict)
            return RoastReview(pick.output, if (preferences.vetoedFields().isEmpty()) checks else vetoed(checks, pick.output, preferences), pick.fields)
        }

        /**
         * 편집이 장면을 잘못 읽었다고 막은 문장(21판, [RoastPreferences.vetoOf])이 고른 응답 [output]에 남은 필드에 그 사유를 더한 검증. 필드의 후보가 모두 막혀
         * 후보 고르기가 막힌 문장을 남겼을 때 그 필드를 떨어뜨려 고쳐 쓰기 호출이나 대체 문장으로 넘기게 한다.
         */
        private fun vetoed(checks: RoastChecks, output: RoastOutput, preferences: RoastPreferences): RoastChecks = RoastChecks(
            checks.toList().map { check ->
                val veto = textOf(output, check.field)?.let { text -> preferences.vetoOf(check.field, text) }.orEmpty()
                if (veto.isEmpty()) check else check.copy(reasons = check.reasons + veto)
            },
        )

        /** [output]에서 [field](verdict_line, evidence[0], conclusion.title …)의 문장. 문장 필드가 아니면 null이다. */
        private fun textOf(output: RoastOutput, field: String): String? = when (field) {
            RoastChecks.VERDICT_LINE_FIELD -> output.verdictLine
            ConclusionDraft.TITLE_FIELD -> output.conclusion.title
            ConclusionDraft.FINAL_LINE_FIELD -> output.conclusion.finalLine
            ConclusionDraft.MEMO_FIELD -> output.conclusion.santaMemo
            ConclusionDraft.PERSONA_FIELD -> output.conclusion.personaLine
            else -> output.evidence.toList().withIndex().firstOrNull { (index, _) -> EvidenceDrafts.fieldOf(index) == field }?.value?.line
        }
    }
}
