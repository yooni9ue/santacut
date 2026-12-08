package com.santacut.domain.roast.model

import tools.jackson.databind.ObjectMapper

/**
 * 검증을 통과해 저장하는 리캡 장문 보고서([com.santacut.domain.roast.model.Roast.reportJson]). 작가 프롬프트와 따로 도는 recap-report 호출이 쓴다.
 *
 * @property title 보고서 제목
 * @property summary 요약 단락
 * @property sections 절 목록([ReportSectionKind] 순서)
 */
data class RoastReport(val title: String, val summary: String, val sections: List<RoastReportSection>) {
    /** 제목·요약·문단 글자 수 합(공백 포함). 로그에 남긴다. */
    fun length(): Int = title.length + summary.length + sections.sumOf { section -> section.paragraphs.sumOf(String::length) }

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
