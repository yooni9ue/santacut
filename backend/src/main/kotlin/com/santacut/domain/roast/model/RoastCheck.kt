package com.santacut.domain.roast.model

/**
 * 작가 응답 필드 하나의 검증 결과. [field]는 verdict_line, evidence(근거 개수), evidence[0]~, conclusion, deck(덱 전체 유행어 수),
 * json(읽을 수 없는 응답) 중 하나다. [reasons]에는 떨어뜨리는 사유와 벌점 사유([RoastSeverity])가 함께 든다.
 * 떨어뜨리는 사유가 없으면 통과다([passed]). 벌점 사유는 [penalty]로만 센다.
 */
data class RoastCheck(val field: String, val reasons: List<String>) {
    val passed: Boolean = reasons.none(RoastSeverity::isHard)

    /** 떨어뜨리는 사유. */
    fun hardReasons(): List<String> = RoastSeverity.hardOf(reasons)

    /** 벌점(벌점 사유 수). */
    fun penalty(): Int = RoastSeverity.penaltyOf(reasons)
}
