package com.santacut.domain.roast.model

import tools.jackson.databind.ObjectMapper

/**
 * 검증을 통과해 저장하는 리캡 장문 보고서([com.santacut.domain.roast.model.Roast.reportJson]). 작가 프롬프트와 따로 도는 recap-report 호출이 쓴다.
 * 3판까지 저장한 보고서에는 [summaryPoints]와 절의 한 줄 판정·근거 칩이 없다(읽을 때 빈 값이다).
 *
 * @property title 보고서 제목
 * @property summary 요약 단락. 4판부터는 [summaryPoints]를 이어 붙인 글이다(예전 API의 lead를 그대로 채운다).
 * @property sections 절 목록([ReportSectionKind] 순서)
 * @property summaryPoints 분석 요약 줄(4판부터 세 줄). 3판까지는 비었다.
 */
data class RoastReport(val title: String, val summary: String, val sections: List<RoastReportSection>, val summaryPoints: List<String> = emptyList()) {
    /** 제목·요약·절(한 줄 판정, 근거 칩, 문단) 글자 수 합(공백 포함). 길이 검사와 로그에 쓴다. */
    fun length(): Int = title.length + summary.length + sections.sumOf { section ->
        (section.headline?.length ?: 0) + section.facts.sumOf(String::length) + section.paragraphs.sumOf(String::length)
    }

    fun toJson(objectMapper: ObjectMapper): String = objectMapper.writeValueAsString(this)

    companion object {
        /** 저장한 JSON [json]을 읽는다. 없거나 읽지 못하면 null이다(카드로 대신 보여 준다). */
        fun read(json: String?, objectMapper: ObjectMapper): RoastReport? = json?.let { text ->
            try {
                objectMapper.readValue(text, RoastReport::class.java)
            } catch (exception: RuntimeException) {
                null
            }
        }
    }
}
