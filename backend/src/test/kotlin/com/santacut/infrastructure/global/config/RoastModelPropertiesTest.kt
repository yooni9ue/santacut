package com.santacut.infrastructure.global.config

import com.santacut.domain.roast.model.ReportGrouping
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** 작가 모델 설정 검사. 틀린 값이면 앱이 뜰 때 막는다. */
class RoastModelPropertiesTest {
    @Test
    fun `다시 쓰기 횟수가 음수면 설정을 만들 수 없다`() {
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(maxRewrites = -1) }
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(maxRewrites = RoastModelProperties.MAX_REWRITES + 1) }
    }

    @Test
    fun `카드 작가는 기본으로 생각 LOW, 편집 끔, 고쳐 쓰기 한 번이라 호출이 많아야 두 번이고 운영 설정 기본값도 같다`() {
        val properties = RoastModelProperties()

        assertEquals("LOW", properties.thinkingLevel)
        assertEquals(false, properties.editorEnabled)
        assertEquals(1, properties.maxRewrites)
        assertEquals(2, properties.maxCalls())
        assertEquals("LOW", properties.fixThinkingLevel())
        val yml = Files.readString(Path.of("src/main/resources/application.yml"))
        listOf("\${ROAST_THINKING_LEVEL:LOW}", "\${ROAST_EDITOR_ENABLED:false}", "\${ROAST_MAX_REWRITES:1}", "\${ROAST_EDITOR_THINKING_LEVEL:MEDIUM}")
            .forEach { setting -> assertTrue(setting in yml, setting) }
    }

    @Test
    fun `장문 보고서 최대 시도는 기본 2이고 1부터 상한까지만 받는다`() {
        assertEquals(2, RoastModelProperties().reportMaxAttempts)
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(reportMaxAttempts = 0) }
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(reportMaxAttempts = RoastModelProperties.MAX_REPORT_ATTEMPTS + 1) }
    }

    @Test
    fun `장문 보고서는 기본으로 생각 수준 LOW로 쓰고 문장을 뺀 몫만 8초 안에서 윤문한다`() {
        val properties = RoastModelProperties()

        assertEquals("LOW", properties.reportLevel())
        assertTrue(properties.reportPolishOnlyWhenTrimmed)
        assertEquals(Duration.ofSeconds(8), properties.reportPolishTimeout)
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(reportPolishTimeout = Duration.ZERO) }
    }

    @Test
    fun `보고서 묶음 나누기는 기본 SECTION이고 도메인 나누기 이름만 받는다`() {
        assertEquals("SECTION", RoastModelProperties().reportGrouping)
        assertEquals(ReportGrouping.entries.map(ReportGrouping::name).toSet(), RoastModelProperties.REPORT_GROUPINGS)
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(reportGrouping = "PAIR") }
    }

    @Test
    fun `모르는 생각 수준이면 설정을 만들 수 없고 비우거나 아는 값이면 된다`() {
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(thinkingLevel = "LOWEST") }
        assertEquals(1, RoastModelProperties(thinkingLevel = "", maxRewrites = 0).maxCalls())
        assertEquals("HIGH", RoastModelProperties(thinkingLevel = "HIGH").thinkingLevel)
    }

    @Test
    fun `편집 호출 생각 수준은 기본이 MEDIUM이고 비우면 작가 호출 수준을 쓰며 모르는 값은 막는다`() {
        assertEquals("MEDIUM", RoastModelProperties().editThinkingLevel())
        assertEquals("LOW", RoastModelProperties(editorThinkingLevel = "").editThinkingLevel())
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(editorThinkingLevel = "LOWEST") }
    }

    @Test
    fun `고쳐 쓰기 호출 생각 수준은 기본이 LOW이고 비우면 작가 호출 수준을 쓰며 모르는 값은 막는다`() {
        assertEquals("LOW", RoastModelProperties(thinkingLevel = "HIGH").fixThinkingLevel())
        assertEquals("HIGH", RoastModelProperties(thinkingLevel = "HIGH", repairThinkingLevel = "").fixThinkingLevel())
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(repairThinkingLevel = "LOWEST") }
    }

    @Test
    fun `어림 출력 토큰 수는 1부터 출력 상한까지만 받는다`() {
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(estimatedOutputTokens = 0) }
        assertFailsWith<IllegalArgumentException> { RoastModelProperties(maxOutputTokens = 1000, estimatedOutputTokens = 1001) }
        assertEquals(2500, RoastModelProperties().estimatedOutputTokens)
    }

    @Test
    fun `작가 단가 기본값은 Gemini 3_5 Flash 정가이고 생각 토큰은 출력 단가로 센다`() {
        val properties = RoastModelProperties()

        assertEquals(0, BigDecimal("1.5").compareTo(properties.inputUsdPerMillionTokens))
        assertEquals(0, BigDecimal("0.15").compareTo(properties.cachedInputUsdPerMillionTokens))
        assertEquals(0, BigDecimal("9").compareTo(properties.outputUsdPerMillionTokens))
        assertEquals(properties.outputUsdPerMillionTokens, properties.thinkingUsdPerMillionTokens)
    }
}
