package com.santacut.presentation.global.security

import ch.qos.logback.classic.Level
import com.santacut.MutableClock
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

class ProxyKeyAuditTest {
    private val clock = MutableClock(NOW)
    private val logs = LogCapture(ProxyKeyAudit::class.java)

    @AfterEach
    fun detach() = logs.close()

    @Test
    fun `틀린 비밀과 없는 비밀은 따로 남긴다`() {
        val audit = ProxyKeyAudit(clock, enforcing = true)

        audit.record(ProxyKeyCheck.MISMATCH, PEER)
        audit.record(ProxyKeyCheck.MISSING, PEER)

        val warnings = logs.messages(Level.WARN)
        assertEquals(2, warnings.size)
        assertTrue(warnings[0].contains("틀린 요청 1건"))
        assertTrue(warnings[1].contains("없는 요청 1건"))
        assertTrue(warnings.all { it.contains("peer=$PEER") && it.contains("연결 주소로 셌다") })
    }

    @Test
    fun `같은 종류는 1분에 한 번만 남기고 그동안 센 수를 함께 남긴다`() {
        val audit = ProxyKeyAudit(clock, enforcing = true)

        audit.record(ProxyKeyCheck.MISMATCH, PEER)
        repeat(3) { audit.record(ProxyKeyCheck.MISMATCH, PEER) }
        clock.moveTo(NOW.plus(Duration.ofSeconds(59)))
        audit.record(ProxyKeyCheck.MISMATCH, PEER)
        clock.moveTo(NOW.plus(Duration.ofMinutes(1)))
        audit.record(ProxyKeyCheck.MISMATCH, PEER)

        val warnings = logs.messages(Level.WARN)
        assertEquals(2, warnings.size)
        assertTrue(warnings[0].contains("1건"))
        assertTrue(warnings[1].contains("5건"))
    }

    @Test
    fun `강제 모드는 맞은 요청을 남기지 않고 보고 전용은 남긴다`() {
        ProxyKeyAudit(clock, enforcing = true).record(ProxyKeyCheck.MATCH, PEER)
        assertTrue(logs.messages(Level.INFO).isEmpty())

        ProxyKeyAudit(clock, enforcing = false).record(ProxyKeyCheck.MATCH, PEER)
        val infos = logs.messages(Level.INFO)
        assertEquals(1, infos.size)
        assertTrue(infos.single().contains("맞는 요청 1건") && infos.single().contains("보고 전용"))
    }

    companion object {
        private const val PEER = "3.36.59.x"
        private val NOW: Instant = Instant.parse("2026-12-24T00:00:00Z")
    }
}
