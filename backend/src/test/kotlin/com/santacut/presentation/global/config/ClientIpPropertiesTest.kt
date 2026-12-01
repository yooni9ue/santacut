package com.santacut.presentation.global.config

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ClientIpPropertiesTest {
    @Test
    fun `비밀을 설정하면 강제 모드이고 같은 값만 받는다`() {
        val properties = ClientIpProperties(proxySecret = SECRET)

        assertTrue(properties.enforcing())
        assertTrue(properties.accepts(SECRET))
        assertFalse(properties.accepts("wrong"))
        assertFalse(properties.accepts(""))
        assertFalse(properties.accepts(null))
    }

    @Test
    fun `비밀이 없으면 전환 모드이고 어떤 값도 비밀로 받지 않는다`() {
        val properties = ClientIpProperties(proxySecret = " ")

        assertFalse(properties.enforcing())
        assertFalse(properties.accepts(" "))
        assertFalse(properties.accepts(null))
    }

    @Test
    fun `문자열로 바꿔도 비밀이 드러나지 않는다`() {
        assertFalse(ClientIpProperties(proxySecret = SECRET).toString().contains(SECRET))
    }

    companion object {
        private const val SECRET = "proxy-shared-secret"
    }
}
