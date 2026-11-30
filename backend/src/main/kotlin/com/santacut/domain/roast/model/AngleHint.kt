package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude

/**
 * 문장 필드 하나에 서버가 정해 준 후보 각도(작가 프롬프트 17판). 후보 i번째는 [options]의 i번째 각도로 쓴다.
 * 생각 토큰이 0인 작가가 후보 셋을 거의 같은 문장으로 내던 11차 실측을 고친다: 각도가 다르면 문장도 달라진다.
 *
 * @property field 필드 이름(verdict_line, evidence[0], conclusion.final_line, santa_memo). 검증 필드 이름과 같다.
 * @property options 후보 자리별 각도 설명(A, B, C 순서)
 * @property frame 이 필드 B 후보에 정해 준 밈 틀. 없으면 싣지 않는다.
 */
data class AngleHint(
    val field: String,
    val options: List<String>,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val frame: String? = null,
)
