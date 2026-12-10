package com.santacut.infrastructure.roast.client

import com.santacut.domain.roast.model.ReportSectionGroup
import com.santacut.domain.roast.model.ReportSectionKind

/**
 * 장문 보고서 응답(recap-report 프롬프트 4판)의 JSON 스키마. Gemini 구조화 출력으로 보낸다. 절 key는 [ReportSectionKind] 순서의 enum이고,
 * 절마다 한 줄 판정(headline), 근거 칩(facts), 문단, 인용을 받는다. 인용은 본인 줄 번호(line_id)와 짧은 설명(note)만 받는다(글은 서버가 채운다).
 * 길이·개수 규칙은 도메인 모델([com.santacut.domain.roast.model.ReportAnswer])이 다시 검증한다.
 * 7판부터 묶음([ReportSectionGroup])으로 나눠 부를 때는 [of]로 그 묶음의 절 key만 받고, 제목과 요약 줄은 판결 절을 쓰는 묶음일 때만 받는다.
 * 묶음은 두 나누기(절마다, 세 묶음) 것을 모두 미리 만들어 둔다. 13판부터 절마다 문단이 가리키는 본인 줄 번호(line_ids)를 고를 수 있게 한다(필수 아님).
 */
object RecapReportSchema {
    private const val STRING = """{"type":"string"}"""
    private const val QUOTE = """{"type":"object","properties":{"line_id":{"type":"integer"},"note":{"type":"string","maxLength":40}},"required":["line_id","note"]}"""

    /** 보고서 전체(여섯 절, 제목, 요약 줄) 스키마 JSON 문자열. */
    val JSON: String = schema(ReportSectionKind.keys(), true)

    private val GROUPS: Map<ReportSectionGroup, String> = ReportSectionGroup.entries.associateWith { group -> schema(group.keys(), group.writesHead) }

    /** 묶음 [group]의 응답 스키마 JSON 문자열. */
    fun of(group: ReportSectionGroup): String = GROUPS.getValue(group)

    private fun schema(sectionKeys: List<String>, withHead: Boolean): String {
        val keys = sectionKeys.joinToString(",") { key -> "\"$key\"" }
        val section = """{"type":"object","properties":{"key":{"type":"string","enum":[$keys]},""" +
            """"headline":{"type":"string","maxLength":36,"description":"절의 한 줄 판정"},""" +
            """"facts":{"type":"array","items":$STRING,"description":"숫자를 담은 근거 칩 2~4개"},""" +
            """"paragraphs":{"type":"array","items":$STRING,"description":"절마다 문단 두 개 이상. scenes는 인용 하나에 문단 하나"},""" +
            """"quotes":{"type":"array","items":$QUOTE},""" +
            """"line_ids":{"type":"array","items":{"type":"integer"},"description":"문단이 가리키는 본인 줄 번호(시각·간격·연달아·날짜 검사 범위)"}},""" +
            """"required":["key","headline","facts","paragraphs","quotes"]}"""
        if (!withHead) return """{"type":"object","properties":{"sections":{"type":"array","items":$section}},"required":["sections"]}"""
        return """{"type":"object","properties":{"title":{"type":"string","maxLength":40},""" +
            """"summary_points":{"type":"array","items":$STRING,"description":"분석 요약 세 줄"},""" +
            """"sections":{"type":"array","items":$section}},"required":["title","summary_points","sections"]}"""
    }
}
