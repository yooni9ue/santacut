package com.santacut.domain.roast.model

/**
 * 리캡 장문 보고서(recap-report 프롬프트)의 절. 순서가 곧 보고서 순서다. 제목은 서버가 붙이고 작가는 [key]로 절을 고른다.
 * 6판부터 보고서는 산타의 착한 짓·나쁜 짓 장부다(판결 → 착한 짓 → 나쁜 짓 → 증거 → 채점 → 내년 선물 받는 법).
 * 5판까지 저장한 보고서(overview, habits, role, verdict 같은 옛 key)는 절 key와 제목을 저장한 그대로 내보내므로 이 목록과 맞지 않아도 된다.
 *
 * @property key 작가 응답과 API의 절 key
 * @property heading 서버가 붙이는 절 제목(번호 포함)
 * @property needsEvidence 문단에 숫자나 인용이 하나도 없으면 빈 말로 보고 떨어뜨리는지. 내년 선물 받는 법 절은 앞 절을 받는 제언이라 따지지 않는다.
 */
enum class ReportSectionKind(val key: String, val heading: String, val needsEvidence: Boolean = true) {
    RULING("ruling", "1. 산타의 판결"),
    NICE("nice", "2. 착한 짓 장부"),
    NAUGHTY("naughty", "3. 나쁜 짓 장부"),
    SCENES("scenes", "4. 결정적 증거"),
    SCORES("scores", "5. 항목별 채점"),
    ADVICE("advice", "6. 내년 선물 받는 법", needsEvidence = false),
    ;

    companion object {
        fun ofKey(key: String): ReportSectionKind? = entries.find { kind -> kind.key == key }

        /** 응답이 따라야 하는 절 key 순서. */
        fun keys(): List<String> = entries.map(ReportSectionKind::key)
    }
}
