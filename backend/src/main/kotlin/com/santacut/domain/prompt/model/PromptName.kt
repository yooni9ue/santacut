package com.santacut.domain.prompt.model

import com.santacut.domain.global.exception.ErrorCode
import com.santacut.domain.global.exception.SantaCutException

/**
 * 프롬프트 이름. 영문 소문자, 숫자, 하이픈으로 된 1~40자다.
 * 규칙을 어기면 [ErrorCode.INVALID_REQUEST]다.
 */
class PromptName private constructor(val value: String) {
    companion object {
        const val MIN_LENGTH = 1
        const val MAX_LENGTH = 40
        private val PATTERN = Regex("[a-z0-9-]{$MIN_LENGTH,$MAX_LENGTH}")

        /** 분석 작업자가 AI 채점에 쓰는 프롬프트 이름. 1판은 prompts.sql이 넣는다. */
        val SCORE: PromptName = from("score")

        /** 분석 작업자가 채점 뒤 「팩폭 산타」 문장을 쓸 때 쓰는 작가 프롬프트 이름. 1판은 prompts.sql이 넣는다. */
        val ROAST: PromptName = from("roast")

        /** 작가 첫 응답의 후보 가운데 가장 웃긴 것을 고르고 한 번 다듬는 편집 프롬프트 이름(작가 프롬프트 17판부터 함께, 2판은 18판, 3판은 19판과 함께). 판은 prompts.sql이 넣는다. */
        val ROAST_EDITOR: PromptName = from("roast-editor")

        /** 채점 뒤 작가와 나란히 리캡 장문 보고서를 쓸 때 쓰는 보고서 프롬프트 이름. 1판은 prompts.sql이 넣는다. */
        val RECAP_REPORT: PromptName = from("recap-report")

        /** 검증을 통과한 장문 보고서를 문장만 다듬는 윤문 프롬프트 이름(보고서 프롬프트 5판과 함께). 1판은 prompts.sql이 넣는다. */
        val RECAP_REPORT_POLISH: PromptName = from("recap-report-polish")

        fun from(raw: String): PromptName {
            if (!PATTERN.matches(raw)) throw SantaCutException(ErrorCode.INVALID_REQUEST)
            return PromptName(raw)
        }
    }
}
