package com.santacut.presentation.global.security

import com.santacut.presentation.global.config.ClientIpProperties
import com.santacut.presentation.global.config.ClientIpTrustMode
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Clock

/**
 * IP별 한도(참가 등록·분석 제출)를 셀 클라이언트 주소를 골라 요청 속성 [CLIENT_IP_ATTRIBUTE]에 둔다.
 * controller는 `@RequestAttribute`로 이 값만 읽고 `remoteAddr`를 직접 쓰지 않는다.
 *
 * 브라우저 요청은 Vercel 프록시 → Caddy → 앱으로 오므로 remoteAddr은 Vercel 서버 주소다.
 * Vercel은 방문자 주소를 `X-Real-IP`에 실어 보내고(`X-Forwarded-For`는 Caddy가 자기 바로 앞 주소로 바꾼다),
 * 그 헤더를 믿을지는 [ClientIpTrustMode]가 정한다. 믿지 않거나 헤더가 IP 하나가 아니면 remoteAddr로 센다.
 *
 * IP 한도가 꺼져 있으면(기본) 셀 일이 없으므로 헤더도 비밀도 보지 않고 remoteAddr를 그대로 둔다.
 * 이때는 앱이 뜰 때 INFO로 한 번만 남기고 모드 경고나 비밀 확인 로그를 내지 않는다.
 */
class ClientIpFilter(
    private val properties: ClientIpProperties,
    clock: Clock,
) : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(ClientIpFilter::class.java)
    private val mode = properties.mode()
    private val audit = ProxyKeyAudit(clock, enforcing = mode == ClientIpTrustMode.ENFORCE)

    private val rateLimitEnabled = properties.rateLimitEnabled

    init {
        val message = STARTUP_MESSAGES.getValue(mode)
        when {
            !rateLimitEnabled -> log.info(RATE_LIMIT_OFF_MESSAGE)
            mode == ClientIpTrustMode.ENFORCE -> log.info(message, mode)
            else -> log.warn(message, mode)
        }
    }

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val client = if (rateLimitEnabled) resolve(request) else request.remoteAddr
        request.setAttribute(CLIENT_IP_ATTRIBUTE, client)
        chain.doFilter(request, response)
    }

    /** IPv4는 주소, IPv6은 /64로 묶은 한도 열쇠. 주소를 읽을 수 없으면 remoteAddr 그대로다. */
    fun resolve(request: HttpServletRequest): String {
        val client = forwardedClient(request) ?: ClientIpAddress.parse(request.remoteAddr)
        return client?.bucket() ?: request.remoteAddr
    }

    /** 헤더가 여러 개면(프록시가 덮어쓰지 않고 덧붙인 경우) 어느 것이 진짜인지 모르므로 믿지 않는다. */
    private fun forwardedClient(request: HttpServletRequest): ClientIpAddress? {
        val values = request.getHeaders(CLIENT_IP_HEADER)?.toList().orEmpty()
        if (values.isEmpty() || !trustsProxyHeader(request)) return null
        return values.singleOrNull()?.let(ClientIpAddress::parse)
    }

    private fun trustsProxyHeader(request: HttpServletRequest): Boolean = when (mode) {
        ClientIpTrustMode.CONNECTION_ONLY -> false
        ClientIpTrustMode.TRANSITION -> true
        ClientIpTrustMode.REPORT_ONLY -> {
            checkProxyKey(request)
            true
        }
        ClientIpTrustMode.ENFORCE -> checkProxyKey(request) == ProxyKeyCheck.MATCH
    }

    private fun checkProxyKey(request: HttpServletRequest): ProxyKeyCheck {
        val presented = request.getHeader(PROXY_KEY_HEADER)
        val check = when {
            presented == null -> ProxyKeyCheck.MISSING
            properties.accepts(presented) -> ProxyKeyCheck.MATCH
            else -> ProxyKeyCheck.MISMATCH
        }
        audit.record(check, ClientIpAddress.parse(request.remoteAddr)?.masked() ?: UNKNOWN_PEER)
        return check
    }

    companion object {
        /** controller가 `@RequestAttribute`로 읽는 한도 열쇠 속성 이름. */
        const val CLIENT_IP_ATTRIBUTE = "santacut.clientIp"

        /** 프론트엔드 프록시가 붙이는 공유 비밀 헤더. */
        const val PROXY_KEY_HEADER = "X-SantaCut-Proxy-Key"

        /** Vercel이 외부 원본으로 넘기는 방문자 주소 헤더. */
        const val CLIENT_IP_HEADER = "X-Real-IP"

        private const val UNKNOWN_PEER = "unknown"
        private const val RATE_LIMIT_OFF_MESSAGE =
            "IP별 한도가 꺼져 있다(santacut.rate-limit.enabled=false). 방문자 주소로 막지 않으며 비용은 AI 비용 가드가 맡는다."
        private val STARTUP_MESSAGES = mapOf(
            ClientIpTrustMode.CONNECTION_ONLY to
                "클라이언트 IP 모드 {}: 비밀도 CLIENT_IP_TRANSITION도 없어 X-Real-IP를 믿지 않는다. Vercel 뒤라면 모든 방문자가 Vercel 주소로 묶인다.",
            ClientIpTrustMode.TRANSITION to
                "클라이언트 IP 모드 {}: PROXY_SHARED_SECRET 없이 X-Real-IP를 확인 없이 믿는다. 원본을 바로 부르면 속일 수 있다. 출시 전에 비밀을 넣는다.",
            ClientIpTrustMode.REPORT_ONLY to
                "클라이언트 IP 모드 {}: X-SantaCut-Proxy-Key를 세어 로그로만 남기고 X-Real-IP는 그대로 믿는다. 로그를 확인한 뒤 CLIENT_IP_ENFORCE=true로 바꾼다.",
            ClientIpTrustMode.ENFORCE to
                "클라이언트 IP 모드 {}: X-SantaCut-Proxy-Key가 맞는 요청의 X-Real-IP만 믿는다.",
        )
    }
}
