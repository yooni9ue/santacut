package com.santacut.presentation.global.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ClientIpPropertiesTest {
    @Test
    fun `비밀과 플래그에 따라 모드가 정해진다`() {
        assertEquals(ClientIpTrustMode.CONNECTION_ONLY, ClientIpProperties().mode())
        assertEquals(ClientIpTrustMode.TRANSITION, ClientIpProperties(trustWithoutSecret = true).mode())
        assertEquals(ClientIpTrustMode.ENFORCE, ClientIpProperties(proxySecrets = SECRET, trustWithoutSecret = true).mode())
        assertEquals(ClientIpTrustMode.REPORT_ONLY, ClientIpProperties(proxySecrets = SECRET, enforce = false).mode())
    }

    @Test
    fun `설정한 비밀과 같은 값만 받는다`() {
        val properties = ClientIpProperties(proxySecrets = SECRET)

        assertTrue(properties.accepts(SECRET))
        assertFalse(properties.accepts(SECRET.dropLast(1)))
        assertFalse(properties.accepts(""))
        assertFalse(properties.accepts(null))
    }

    @Test
    fun `비밀을 바꾸는 동안 쉼표로 적은 새 값과 옛 값을 모두 받는다`() {
        val properties = ClientIpProperties(proxySecrets = " $SECRET , $OLD_SECRET ,")

        assertEquals(ClientIpTrustMode.ENFORCE, properties.mode())
        assertTrue(properties.accepts(SECRET))
        assertTrue(properties.accepts(OLD_SECRET))
        assertFalse(properties.accepts("$SECRET,$OLD_SECRET"))
    }

    @Test
    fun `32자보다 짧은 비밀이 하나라도 있으면 뜨지 않는다`() {
        assertThrows<IllegalArgumentException> { ClientIpProperties(proxySecrets = "$SECRET,short") }
    }

    @Test
    fun `비밀이 없으면 어떤 값도 비밀로 받지 않는다`() {
        val properties = ClientIpProperties(proxySecrets = " , ", trustWithoutSecret = true)

        assertEquals(ClientIpTrustMode.TRANSITION, properties.mode())
        assertFalse(properties.accepts(""))
        assertFalse(properties.accepts(" "))
    }

    @Test
    fun `문자열로 바꿔도 비밀이 드러나지 않는다`() {
        val text = ClientIpProperties(proxySecrets = "$SECRET,$OLD_SECRET").toString()

        assertFalse(text.contains(SECRET))
        assertFalse(text.contains(OLD_SECRET))
    }

    companion object {
        private const val SECRET = "new-proxy-shared-secret-0123456789abcdef"
        private const val OLD_SECRET = "old-proxy-shared-secret-0123456789abcdef"
    }
}
