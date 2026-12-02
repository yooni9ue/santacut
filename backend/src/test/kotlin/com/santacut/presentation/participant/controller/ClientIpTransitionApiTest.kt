package com.santacut.presentation.participant.controller

import com.santacut.TestCsrf.withCsrf
import com.santacut.TestParticipants.REGION_CODE
import com.santacut.TestParticipants.uniqueNickname
import com.santacut.presentation.global.security.ClientIpFilter
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

/**
 * IP 한도 비상 스위치를 켜고 프록시 비밀 없이 전환 플래그(`CLIENT_IP_TRANSITION`)만 켠 전환 모드에서,
 * 같은 프록시(Vercel)를 거친 요청도 방문자 주소(X-Real-IP)마다 따로 세는지 확인한다.
 * 등록 한도를 낮춘 설정이라 `build/client-ip-transition-test.db`와 따로 뜬 컨텍스트를 쓴다.
 */
@SpringBootTest(
    properties = [
        "spring.datasource.url=jdbc:sqlite:./build/client-ip-transition-test.db",
        "app.season-year=2099",
        "santacut.ai.poll-delay-ms=3600000",
        "santacut.upload.poll-delay-ms=3600000",
        "santacut.rate-limit.enabled=true",
        "santacut.rate-limit.registrations-per-client=1",
        "santacut.client-ip.proxy-secrets=",
        "santacut.client-ip.trust-without-secret=true",
    ],
)
@AutoConfigureMockMvc
class ClientIpTransitionApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
) {
    @Test
    fun `전환 모드는 비밀 없이 온 방문자 주소마다 따로 센다`() {
        register(FIRST_VISITOR_IP).andExpect(status().isCreated)
        register(SECOND_VISITOR_IP).andExpect(status().isCreated)

        register(FIRST_VISITOR_IP)
            .andExpect(status().isTooManyRequests)
            .andExpect(jsonPath("$.code").value("CLIENT_RATE_LIMITED"))
    }

    @Test
    fun `전환 모드에서도 방문자 주소가 없으면 연결 주소로 센다`() {
        register(null, DIRECT_PEER_IP).andExpect(status().isCreated)

        register(null, DIRECT_PEER_IP).andExpect(status().isTooManyRequests)
    }

    private fun register(visitorIp: String?, peerIp: String = PROXY_IP): ResultActions {
        val request = withCsrf(mockMvc, post("/v1/participants"))
            .with { it.apply { remoteAddr = peerIp } }
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"nickname":"${uniqueNickname()}","regionCode":"$REGION_CODE"}""")
        visitorIp?.let { request.header(ClientIpFilter.CLIENT_IP_HEADER, it) }
        return mockMvc.perform(request)
    }

    companion object {
        private const val PROXY_IP = "3.36.59.242"
        private const val DIRECT_PEER_IP = "192.0.2.150"
        private const val FIRST_VISITOR_IP = "203.0.113.50"
        private const val SECOND_VISITOR_IP = "203.0.113.51"
    }
}
