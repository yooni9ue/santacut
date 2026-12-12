package com.santacut.domain.prompt.model

import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecapReportPromptV14SeedTest {
    private val sql = Files.readString(Path.of("src/main/resources/prompts.sql"))

    private fun contentOf(name: String, version: Int, suffix: String): String {
        val head = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8${suffix}','${name}',${version},'"
        assertEquals(1, Regex(Regex.escape(head)).findAll(sql).count())
        val start = sql.indexOf(head) + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `14판은 사실 규칙을 지키며 근거 있는 산타식 농담을 허용한다`() {
        val report = contentOf("recap-report", 14, "d0014")
        listOf("# 시각·순서·발화자 규칙(scene_facts)", "다른 날짜나 다른 scene의 줄을 한 장면이나 한 인과 이야기로 엮지 않는다", "한 문단에 산타 비유는 많아야 한 번", "웃음의 재료는 입력에 있는 말과 숫자뿐").forEach { assertTrue(report.contains(it), it) }
    }

    @Test
    fun `윤문 9판은 짜임과 사실을 지키고 근거에 기댄 농담을 살린다`() {
        val polish = contentOf("recap-report-polish", 9, "e0009")
        listOf("line_ids를 그대로 둔다", "숫자는 한 글자도 바꾸지 않는다", "산타 세계관 비유는 앞에 근거가 있고", "없던 숫자·장면·감정은 더하지 않는다").forEach { assertTrue(polish.contains(it), it) }
    }
}
