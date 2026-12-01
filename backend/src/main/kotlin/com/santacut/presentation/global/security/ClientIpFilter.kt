package com.santacut.presentation.global.security

import com.santacut.presentation.global.config.ClientIpProperties
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Clock
import java.time.Duration
import java.util.concurrent.atomic.AtomicLong

/**
 * IP별 한도(참가 등록·분석 제출)를 셀 클라이언트 주소를 골라 요청 속성 [CLIENT_IP_ATTRIBUTE]에 둔다.
 * controller는 `@RequestAttribute`로 이 값만 읽고 `remoteAddr`를 직접 쓰지 않는다.
 *
 * 브라우저 요청은 Vercel 프록시 → Caddy → 앱으로 오므로 remoteAddr은 Vercel 서버 주소다.
 * Vercel은 방문자 주소를 `X-Real-IP`에 실어 보내고(`X-Forwarded-For`는 Caddy가 자기 바로 앞 주소로 바꾼다),
 * 그 헤더는 아래 조건에서만 믿는다. 믿지 않거나 헤더가 IP 하나가 아니면 remoteAddr로 센다.
 * - 강제 모드(`PROXY_SHARED_SECRET` 설정): `X-SantaCut-Proxy-Key`가 비밀과 맞는 요청만 믿는다. 원본을 바로 부르는 쪽은 주소를 속일 수 없다.
 * - 전환 모드(비밀 없음): 헤더가 있으면 믿는다. 원본을 바로 부르면 속일 수 있는 임시 방편이다.
 */
class ClientIpFilter(
    private val properties: ClientIpProperties,
    private val clock: Clock,
) : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(ClientIpFilter::class.java)
    private val lastRejectionLoggedAt = AtomicLong(NEVER_LOGGED)

    init {
        if (properties.enforcing()) {
            log.info("클라이언트 IP: {}가 맞는 요청의 {}만 믿는다.", PROXY_KEY_HEADER, CLIENT_IP_HEADER)
        } else {
            log.warn("클라이언트 IP: PROXY_SHARED_SECRET이 없어 전환 모드로 {}를 확인 없이 믿는다. 원본을 바로 부르면 속일 수 있다.", CLIENT_IP_HEADER)
        }
    }

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        request.setAttribute(CLIENT_IP_ATTRIBUTE, resolve(request))
        chain.doFilter(request, response)
    }

    /** IPv4는 주소, IPv6은 /64로 묶은 한도 열쇠. 주소를 읽을 수 없으면 remoteAddr 그대로다. */
    fun resolve(request: HttpServletRequest): String {
        val client = forwardedClient(request) ?: ClientIpAddress.parse(request.remoteAddr)
        return client?.bucket() ?: request.remoteAddr
    }

    /** 헤더가 여러 개면(프록시가 덮어쓰지 않고 덧붙인 경우) 어느 것이 진짜인지 모르므로 믿지 않는다. */
    private fun forwardedClient(request: HttpServletRequest): ClientIpAddress? {
        if (!trustsProxyHeader(request)) return null
        val values = request.getHeaders(CLIENT_IP_HEADER)?.toList().orEmpty()
        return values.singleOrNull()?.let(ClientIpAddress::parse)
    }

    private fun trustsProxyHeader(request: HttpServletRequest): Boolean {
        if (!properties.enforcing()) return true
        val presented = request.getHeader(PROXY_KEY_HEADER)
        if (properties.accepts(presented)) return true
        if (presented != null) logRejectedKey(request)
        return false
    }

    /** 비밀이 틀린 요청은 설정 실수이거나 주소를 속이려는 시도다. 로그가 넘치지 않게 1분에 한 번만, 가린 주소로 남긴다. */
    private fun logRejectedKey(request: HttpServletRequest) {
        val now = clock.millis()
        val last = lastRejectionLoggedAt.get()
        if (last != NEVER_LOGGED && now - last < REJECTION_LOG_INTERVAL.toMillis()) return
        if (!lastRejectionLoggedAt.compareAndSet(last, now)) return
        val peer = ClientIpAddress.parse(request.remoteAddr)?.masked() ?: UNKNOWN_PEER
        log.warn("클라이언트 IP: {}가 틀린 요청이다(peer={}). {}를 믿지 않고 연결 주소로 센다.", PROXY_KEY_HEADER, peer, CLIENT_IP_HEADER)
    }

    companion object {
        /** controller가 `@RequestAttribute`로 읽는 한도 열쇠 속성 이름. */
        const val CLIENT_IP_ATTRIBUTE = "santacut.clientIp"

        /** 프론트엔드 프록시가 붙이는 공유 비밀 헤더. */
        const val PROXY_KEY_HEADER = "X-SantaCut-Proxy-Key"

        /** Vercel이 외부 원본으로 넘기는 방문자 주소 헤더. */
        const val CLIENT_IP_HEADER = "X-Real-IP"

        private const val NEVER_LOGGED = -1L
        private const val UNKNOWN_PEER = "unknown"
        private val REJECTION_LOG_INTERVAL = Duration.ofMinutes(1)
    }
}
