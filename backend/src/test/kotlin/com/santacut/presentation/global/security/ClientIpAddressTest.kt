package com.santacut.presentation.global.security

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource

class ClientIpAddressTest {
    @Test
    fun `IPv4는 주소 하나를 한 클라이언트로 센다`() {
        assertEquals("203.0.113.7", ClientIpAddress.parse(" 203.0.113.7 ")?.bucket())
    }

    @Test
    fun `IPv6은 앞 64비트가 같으면 한 클라이언트로 센다`() {
        val first = ClientIpAddress.parse("2001:db8:1:2:aaaa:bbbb:cccc:dddd")?.bucket()
        val second = ClientIpAddress.parse("2001:DB8:1:2::1")?.bucket()
        val otherPrefix = ClientIpAddress.parse("2001:db8:1:3::1")?.bucket()

        assertEquals("2001:db8:1:2:0:0:0:0/64", first)
        assertEquals(first, second)
        assertEquals("2001:db8:1:3:0:0:0:0/64", otherPrefix)
    }

    @Test
    fun `IPv4를 담은 IPv6 주소는 IPv4 주소로 센다`() {
        assertEquals("203.0.113.7", ClientIpAddress.parse("::ffff:203.0.113.7")?.bucket())
    }

    @Test
    fun `로그용 주소는 IPv4 마지막 옥텟과 IPv6 뒤 64비트를 가린다`() {
        assertEquals("203.0.113.x", ClientIpAddress.parse("203.0.113.7")?.masked())
        assertEquals("2001:db8:1:2:0:0:0:0/64", ClientIpAddress.parse("2001:db8:1:2::abcd")?.masked())
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(
        strings = [
            "", " ", "unknown", "localhost", "example.com", "256.1.1.1", "1.2.3", "010.1.1.1", "0x7f.0.0.1",
            "203.0.113.7, 198.51.100.1", "fe80::1%eth0", "[2001:db8::1]", "2001:db8::g", "1:2:3:4:5:6:7:8:9",
        ],
    )
    fun `IP 리터럴이 아니면 null이다`(raw: String?) {
        assertNull(ClientIpAddress.parse(raw))
    }
}
