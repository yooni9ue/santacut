package com.santacut.presentation.global.security

import com.santacut.presentation.global.config.ClientIpProperties
import com.santacut.presentation.global.security.ClientIpFilter.Companion.CLIENT_IP_ATTRIBUTE
import com.santacut.presentation.global.security.ClientIpFilter.Companion.CLIENT_IP_HEADER
import com.santacut.presentation.global.security.ClientIpFilter.Companion.PROXY_KEY_HEADER
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ClientIpFilterTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC)
    private val enforcing = ClientIpFilter(ClientIpProperties(proxySecret = SECRET), clock)
    private val transition = ClientIpFilter(ClientIpProperties(proxySecret = ""), clock)

    @Test
    fun `비밀이 맞으면 프록시가 넘긴 방문자 주소로 센다`() {
        assertEquals(VISITOR_IP, enforcing.resolve(proxied(SECRET, VISITOR_IP)))
    }

    @Test
    fun `비밀이 틀리거나 없으면 방문자 주소 헤더를 믿지 않고 연결 주소로 센다`() {
        assertEquals(PROXY_IP, enforcing.resolve(proxied("wrong", VISITOR_IP)))
        assertEquals(PROXY_IP, enforcing.resolve(proxied(null, VISITOR_IP)))
        assertEquals(PROXY_IP, enforcing.resolve(proxied("", VISITOR_IP)))
    }

    @Test
    fun `원본을 바로 부르며 방문자 주소를 바꿔 보내도 강제 모드에서는 연결 주소 하나로 센다`() {
        val spoofed = (1..5).map { enforcing.resolve(direct(ATTACKER_IP, "198.51.100.$it")) }.toSet()

        assertEquals(setOf(ATTACKER_IP), spoofed)
    }

    @Test
    fun `전환 모드에서는 비밀 없이도 방문자 주소 헤더를 믿는다`() {
        assertEquals(VISITOR_IP, transition.resolve(proxied(null, VISITOR_IP)))
        assertEquals(PROXY_IP, transition.resolve(proxied(null, null)))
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

    private fun proxied(key: String?, visitor: String?): MockHttpServletRequest = direct(PROXY_IP, visitor).apply {
        key?.let { addHeader(PROXY_KEY_HEADER, it) }
    }

    private fun direct(peer: String, visitor: String?): MockHttpServletRequest = MockHttpServletRequest().apply {
        remoteAddr = peer
        visitor?.let { addHeader(CLIENT_IP_HEADER, it) }
    }

    companion object {
        private const val SECRET = "proxy-shared-secret"
        private const val PROXY_IP = "3.36.59.242"
        private const val VISITOR_IP = "203.0.113.7"
        private const val ATTACKER_IP = "192.0.2.66"
    }
}
