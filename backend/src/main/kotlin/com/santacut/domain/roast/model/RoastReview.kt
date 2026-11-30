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
            return RoastReview(pick.output, RoastChecks.of(pick.output, brief, rules, kept, keptConclusion, keptVerdict), pick.fields)
        }
    }
}
