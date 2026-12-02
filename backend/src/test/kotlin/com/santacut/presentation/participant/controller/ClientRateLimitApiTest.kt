package com.santacut.presentation.participant.controller

import com.santacut.ErrorCodeAssertions.assertErrorCode
import com.santacut.TestChatFiles
import com.santacut.TestChatFiles.SELF_SPEAKER
import com.santacut.TestCsrf.withCsrf
import com.santacut.TestParticipants.REGION_CODE
import com.santacut.TestParticipants.uniqueNickname
import com.santacut.application.analysis.command.UploadAnalysisCommand
import com.santacut.application.analysis.facade.AnalysisFacade
import com.santacut.application.participant.command.RegisterParticipantCommand
import com.santacut.application.participant.facade.ParticipantFacade
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.global.exception.ErrorCode
import com.santacut.infrastructure.analysis.client.ScoreClient
import com.santacut.presentation.global.security.ClientIpFilter
import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * 같은 IP에서 참가자를 계속 만들어 참가자별 한도를 피하지 못하게 IP별 등록·제출 한도를 거는지 확인한다.
 * IP 한도는 기본으로 꺼져 있어 비상 스위치(`santacut.rate-limit.enabled`)를 켜고 확인한다.
 * 한도를 낮춘 설정이라 `build/rate-limit-test.db`와 따로 뜬 컨텍스트를 쓴다.
 * 프록시 비밀을 설정한 강제 모드라, 비밀이 맞는 요청만 프론트엔드 프록시(Vercel)가 넘긴 방문자 주소(X-Real-IP)로 센다.
 */
@SpringBootTest(
    properties = [
        "spring.datasource.url=jdbc:sqlite:./build/rate-limit-test.db",
        "app.season-year=2099",
        "santacut.ai.poll-delay-ms=3600000",
        "santacut.upload.poll-delay-ms=3600000",
        "santacut.rate-limit.enabled=true",
        "santacut.rate-limit.registrations-per-client=2",
        "santacut.rate-limit.submissions-per-client=1",
        "santacut.client-ip.proxy-secrets=test-proxy-shared-secret-0123456789abcdef",
    ],
)
@AutoConfigureMockMvc
@MockitoBean(types = [ScoreClient::class])
class ClientRateLimitApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val participantFacade: ParticipantFacade,
    private val analysisFacade: AnalysisFacade,
    private val scoreClient: ScoreClient,
) {
    private val sessionTokens = mutableMapOf<UUID, String>()

    @Test
    fun `같은 IP의 참가 등록이 한도를 넘으면 429 CLIENT_RATE_LIMITED와 retry_at, Retry-After를 준다`() {
        register(REGISTERING_IP).andExpect(status().isCreated)
        register(REGISTERING_IP).andExpect(status().isCreated)

        register(REGISTERING_IP)
            .andExpect(status().isTooManyRequests)
            .andExpect(jsonPath("$.code").value("CLIENT_RATE_LIMITED"))
            .andExpect(jsonPath("$.retry_at").exists())
            .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
        register(OTHER_IP).andExpect(status().isCreated)
    }

    @Test
    fun `참가자가 달라도 같은 IP의 분석 제출이 한도를 넘으면 CLIENT_RATE_LIMITED다`() {
        given(scoreClient.isEnabled()).willReturn(true)
        analysisFacade.upload(uploadCommand(registerParticipant()))

        assertErrorCode(ErrorCode.CLIENT_RATE_LIMITED) { analysisFacade.upload(uploadCommand(registerParticipant())) }
    }

    @Test
    fun `프록시 비밀이 맞으면 같은 프록시를 거쳐도 방문자 주소마다 따로 센다`() {
        registerVia(PROXY_SECRET, FIRST_VISITOR_IP).andExpect(status().isCreated)
        registerVia(PROXY_SECRET, FIRST_VISITOR_IP).andExpect(status().isCreated)

        registerVia(PROXY_SECRET, FIRST_VISITOR_IP).andExpect(status().isTooManyRequests)
        registerVia(PROXY_SECRET, SECOND_VISITOR_IP).andExpect(status().isCreated)
    }

    @Test
    fun `프록시 비밀이 틀리면 방문자 주소를 바꿔 보내도 연결 주소 하나로 센다`() {
        registerVia("wrong", "192.0.2.1", SPOOFING_PEER_IP).andExpect(status().isCreated)
        registerVia("wrong", "192.0.2.2", SPOOFING_PEER_IP).andExpect(status().isCreated)

        registerVia("wrong", "192.0.2.3", SPOOFING_PEER_IP)
            .andExpect(status().isTooManyRequests)
            .andExpect(jsonPath("$.code").value("CLIENT_RATE_LIMITED"))
    }

    @Test
    fun `프록시 비밀 없이 방문자 주소만 보내면 연결 주소 하나로 센다`() {
        registerWithoutKey("192.0.2.11", MISSING_KEY_PEER_IP).andExpect(status().isCreated)
        registerWithoutKey("192.0.2.12", MISSING_KEY_PEER_IP).andExpect(status().isCreated)

        registerWithoutKey("192.0.2.13", MISSING_KEY_PEER_IP).andExpect(status().isTooManyRequests)
    }

    @Test
    fun `분석 제출도 프록시가 넘긴 방문자 주소로 센다`() {
        given(scoreClient.isEnabled()).willReturn(true)
        submitVia(registerParticipant(), SUBMITTING_VISITOR_IP).andExpect(status().isAccepted)

        submitVia(registerParticipant(), SUBMITTING_VISITOR_IP)
            .andExpect(status().isTooManyRequests)
            .andExpect(jsonPath("$.code").value("CLIENT_RATE_LIMITED"))
        submitVia(registerParticipant(), OTHER_SUBMITTING_VISITOR_IP).andExpect(status().isAccepted)
    }

    private fun register(ip: String): ResultActions = mockMvc.perform(registerRequest(ip))

    private fun registerVia(proxyKey: String, visitorIp: String, peerIp: String = PROXY_IP): ResultActions = mockMvc.perform(
        registerRequest(peerIp)
            .header(ClientIpFilter.PROXY_KEY_HEADER, proxyKey)
            .header(ClientIpFilter.CLIENT_IP_HEADER, visitorIp),
    )

    private fun registerWithoutKey(visitorIp: String, peerIp: String): ResultActions = mockMvc.perform(
        registerRequest(peerIp).header(ClientIpFilter.CLIENT_IP_HEADER, visitorIp),
    )

    private fun registerRequest(peerIp: String): MockHttpServletRequestBuilder =
        withCsrf(mockMvc, post("/v1/participants"))
            .with { it.apply { remoteAddr = peerIp } }
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"nickname":"${uniqueNickname()}","regionCode":"$REGION_CODE"}""")

    private fun submitVia(participantId: UUID, visitorIp: String): ResultActions = mockMvc.perform(
        withCsrf(mockMvc, post("/v1/analyses"))
            .with { it.apply { remoteAddr = PROXY_IP } }
            .header(ClientIpFilter.PROXY_KEY_HEADER, PROXY_SECRET)
            .header(ClientIpFilter.CLIENT_IP_HEADER, visitorIp)
            .header(IDEMPOTENCY_KEY, "key-" + UUID.randomUUID())
            .cookie(Cookie(SESSION_COOKIE, sessionTokens.getValue(participantId)))
            .contentType(MediaType.APPLICATION_JSON)
            .content(events()),
    )

    private fun events(): String {
        val occurredAt = Instant.now().minus(Duration.ofDays(1))
        val event = """{"occurredAt":"$occurredAt","text":"고마워"}"""
        return """{"source":"${DataSource.KAKAO.name}","events":[""" + List(EVENT_COUNT) { event }.joinToString(",") + "]}"
    }

    private fun registerParticipant(): UUID {
        val participant = participantFacade.register(RegisterParticipantCommand(uniqueNickname(), REGION_CODE))
        sessionTokens[participant.id] = participant.sessionToken
        return participant.id
    }

    private fun uploadCommand(participantId: UUID): UploadAnalysisCommand = UploadAnalysisCommand(
        participantId, "key-" + UUID.randomUUID(), DataSource.KAKAO.name, SELF_SPEAKER, SUBMITTING_IP,
    ) { TestChatFiles.kakaoIos(Instant.now(), EVENT_COUNT) }

    companion object {
        private const val REGISTERING_IP = "198.51.100.10"
        private const val OTHER_IP = "198.51.100.11"
        private const val SUBMITTING_IP = "198.51.100.20"
        private const val EVENT_COUNT = 20
        /** 위 `santacut.client-ip.proxy-secrets`와 같은 값이다. */
        private const val PROXY_SECRET = "test-proxy-shared-secret-0123456789abcdef"
        private const val PROXY_IP = "3.36.59.242"
        private const val SPOOFING_PEER_IP = "192.0.2.200"
        private const val MISSING_KEY_PEER_IP = "192.0.2.201"
        private const val FIRST_VISITOR_IP = "203.0.113.30"
        private const val SECOND_VISITOR_IP = "203.0.113.31"
        private const val SUBMITTING_VISITOR_IP = "203.0.113.40"
        private const val OTHER_SUBMITTING_VISITOR_IP = "203.0.113.41"
        private const val SESSION_COOKIE = "sc_session"
        private const val IDEMPOTENCY_KEY = "Idempotency-Key"
    }
}
