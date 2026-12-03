package com.santacut.presentation.global.security

import ch.qos.logback.classic.Level
import com.santacut.presentation.global.config.ClientIpProperties
import com.santacut.presentation.global.security.ClientIpFilter.Companion.CLIENT_IP_ATTRIBUTE
import com.santacut.presentation.global.security.ClientIpFilter.Companion.CLIENT_IP_HEADER
import com.santacut.presentation.global.security.ClientIpFilter.Companion.PROXY_KEY_HEADER
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ClientIpFilterTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC)
    private val auditLogs = LogCapture(ProxyKeyAudit::class.java)
    private val startupLogs = LogCapture(ClientIpFilter::class.java)
    private val enforcing = filter(ClientIpProperties(proxySecrets = "$SECRET,$OLD_SECRET"))
    private val reportOnly = filter(ClientIpProperties(proxySecrets = SECRET, enforce = false))
    private val transition = filter(ClientIpProperties(trustWithoutSecret = true))
    private val connectionOnly = filter(ClientIpProperties())
    private val limitOffLogs = LogCapture(ClientIpFilter::class.java)
    private val limitOff = ClientIpFilter(ClientIpProperties(proxySecrets = SECRET), clock)

    @AfterEach
    fun detach() {
        auditLogs.close()
        startupLogs.close()
        limitOffLogs.close()
    }

    @Test
    fun `IP 한도가 꺼져 있으면 헤더도 비밀도 보지 않고 연결 주소를 두며 경고 없이 INFO로 한 번만 남긴다`() {
        val request = proxied("wrong", VISITOR_IP)

        limitOff.doFilter(request, MockHttpServletResponse(), MockFilterChain())

        assertEquals(PROXY_IP, request.getAttribute(CLIENT_IP_ATTRIBUTE))
        assertTrue(limitOffLogs.messages(Level.WARN).isEmpty())
        assertEquals(1, limitOffLogs.messages(Level.INFO).count { it.contains("IP별 한도가 꺼져") })
    }

    @Test
    fun `강제 모드는 비밀이 맞으면 프록시가 넘긴 방문자 주소로 센다`() {
        assertEquals(VISITOR_IP, enforcing.resolve(proxied(SECRET, VISITOR_IP)))
        assertEquals(VISITOR_IP, enforcing.resolve(proxied(OLD_SECRET, VISITOR_IP)))
    }

    @Test
    fun `강제 모드는 비밀이 틀리거나 없으면 방문자 주소 헤더를 믿지 않고 연결 주소로 센다`() {
        assertEquals(PROXY_IP, enforcing.resolve(proxied("wrong", VISITOR_IP)))
        assertEquals(PROXY_IP, enforcing.resolve(proxied(null, VISITOR_IP)))
        assertEquals(PROXY_IP, enforcing.resolve(proxied("", VISITOR_IP)))
    }

    @Test
    fun `강제 모드에서 비밀 없이 방문자 주소만 온 요청은 틀린 비밀과 따로 가린 주소로 남긴다`() {
        enforcing.resolve(proxied(null, VISITOR_IP))
        enforcing.resolve(proxied("wrong", VISITOR_IP))

        val warnings = auditLogs.messages(Level.WARN)
        assertEquals(2, warnings.size)
        assertTrue(warnings.any { it.contains("X-SantaCut-Proxy-Key가 없는 요청") })
        assertTrue(warnings.any { it.contains("X-SantaCut-Proxy-Key가 틀린 요청") })
        assertTrue(warnings.all { it.contains("peer=3.36.59.x") && !it.contains(PROXY_IP) && !it.contains(VISITOR_IP) })
    }

    @Test
    fun `방문자 주소 헤더가 없는 요청은 비밀을 확인하지도 남기지도 않는다`() {
        assertEquals(PROXY_IP, enforcing.resolve(proxied(null, null)))
        assertTrue(auditLogs.messages(Level.WARN).isEmpty())
    }

    @Test
    fun `원본을 바로 부르며 방문자 주소를 바꿔 보내도 강제 모드에서는 연결 주소 하나로 센다`() {
        val spoofed = (1..5).map { enforcing.resolve(direct(ATTACKER_IP, "198.51.100.$it")) }.toSet()

        assertEquals(setOf(ATTACKER_IP), spoofed)
    }

    @Test
    fun `보고 전용 모드는 비밀을 세어 남기지만 방문자 주소 헤더는 그대로 믿는다`() {
        assertEquals(VISITOR_IP, reportOnly.resolve(proxied(SECRET, VISITOR_IP)))
        assertEquals(VISITOR_IP, reportOnly.resolve(proxied("wrong", VISITOR_IP)))
        assertEquals(VISITOR_IP, reportOnly.resolve(proxied(null, VISITOR_IP)))

        assertEquals(1, auditLogs.messages(Level.INFO).size)
        assertEquals(2, auditLogs.messages(Level.WARN).size)
        assertTrue(auditLogs.messages(Level.WARN).all { it.contains("보고 전용") })
    }

    @Test
    fun `전환 모드는 비밀 없이도 방문자 주소 헤더를 믿는다`() {
        assertEquals(VISITOR_IP, transition.resolve(proxied(null, VISITOR_IP)))
        assertEquals(PROXY_IP, transition.resolve(proxied(null, null)))
    }

    @Test
    fun `비밀도 전환 플래그도 없으면 방문자 주소 헤더를 믿지 않는다`() {
        assertEquals(PROXY_IP, connectionOnly.resolve(proxied(null, VISITOR_IP)))
        assertEquals(PROXY_IP, connectionOnly.resolve(proxied(SECRET, VISITOR_IP)))
    }

    @Test
    fun `앱이 뜰 때 모드를 남긴다`() {
        val warnings = startupLogs.messages(Level.WARN)
        assertTrue(warnings.any { it.contains("REPORT_ONLY") })
        assertTrue(warnings.any { it.contains("TRANSITION") })
        assertTrue(warnings.any { it.contains("CONNECTION_ONLY") })
        assertTrue(startupLogs.messages(Level.INFO).any { it.contains("ENFORCE") })
    }

    @Test
    fun `방문자 주소 헤더가 IP 하나가 아니면 연결 주소로 센다`() {
        assertEquals(PROXY_IP, enforcing.resolve(proxied(SECRET, "not-an-ip")))
        assertEquals(PROXY_IP, enforcing.resolve(proxied(SECRET, "$VISITOR_IP, 198.51.100.9")))
        assertEquals(PROXY_IP, enforcing.resolve(proxied(SECRET, VISITOR_IP).apply { addHeader(CLIENT_IP_HEADER, "198.51.100.9") }))
    }

    @Test
    fun `IPv6 방문자는 64비트 접두사로 묶는다`() {
        val first = enforcing.resolve(proxied(SECRET, "2001:db8:aa:bb::1"))
        val second = enforcing.resolve(proxied(SECRET, "2001:db8:aa:bb:ffff::2"))

        assertEquals("2001:db8:aa:bb:0:0:0:0/64", first)
        assertEquals(first, second)
    }

    @Test
    fun `연결 주소가 IPv6이면 그것도 64비트 접두사로 묶는다`() {
        assertEquals("2001:db8:cc:dd:0:0:0:0/64", enforcing.resolve(direct("2001:db8:cc:dd::9", null)))
    }

    @Test
    fun `고른 주소를 요청 속성에 두고 다음 필터로 넘긴다`() {
        val request = proxied(SECRET, VISITOR_IP)
        val chain = MockFilterChain()

        enforcing.doFilter(request, MockHttpServletResponse(), chain)

        assertEquals(VISITOR_IP, request.getAttribute(CLIENT_IP_ATTRIBUTE))
        assertEquals(request, chain.request)
    }

    private fun filter(properties: ClientIpProperties): ClientIpFilter =
        ClientIpFilter(properties.copy(rateLimitEnabled = true), clock)

    private fun proxied(key: String?, visitor: String?): MockHttpServletRequest = direct(PROXY_IP, visitor).apply {
        key?.let { addHeader(PROXY_KEY_HEADER, it) }
    }

    private fun direct(peer: String, visitor: String?): MockHttpServletRequest = MockHttpServletRequest().apply {
        remoteAddr = peer
        visitor?.let { addHeader(CLIENT_IP_HEADER, it) }
    }

    companion object {
        private const val SECRET = "new-proxy-shared-secret-0123456789abcdef"
        private const val OLD_SECRET = "old-proxy-shared-secret-0123456789abcdef"
        private const val PROXY_IP = "3.36.59.242"
        private const val VISITOR_IP = "203.0.113.7"
        private const val ATTACKER_IP = "192.0.2.66"
    }
}
