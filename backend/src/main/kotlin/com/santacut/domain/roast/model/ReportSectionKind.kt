package com.santacut.domain.roast.model

/**
 * 리캡 장문 보고서(recap-report 프롬프트)의 절. 순서가 곧 보고서 순서다. 제목은 서버가 붙이고 작가는 [key]로 절을 고른다.
 *
 * @property key 작가 응답과 API의 절 key
 * @property heading 서버가 붙이는 절 제목(번호 포함)
 * @property needsEvidence 문단에 숫자나 인용이 하나도 없으면 빈 말로 보고 떨어뜨리는지. 권고 절은 앞 절을 받는 제언이라 따지지 않는다.
 */
enum class ReportSectionKind(val key: String, val heading: String, val needsEvidence: Boolean = true) {
    OVERVIEW("overview", "1. 기본 현황"),
    HABITS("habits", "2. 말버릇 분석"),
    ROLE("role", "3. 방 안의 포지션"),
    SCENES("scenes", "4. 결정적 장면"),
    SCORES("scores", "5. 항목별 점수"),
    VERDICT("verdict", "6. 최종 판정"),
    ADVICE("advice", "7. 분석관 권고", needsEvidence = false),
    ;

    companion object {
        fun ofKey(key: String): ReportSectionKind? = entries.find { kind -> kind.key == key }

        /** 응답이 따라야 하는 절 key 순서. */
        fun keys(): List<String> = entries.map(ReportSectionKind::key)
    }
}
