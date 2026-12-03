package com.santacut.presentation.global.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.security.MessageDigest

/**
 * 프론트엔드 프록시(Vercel)가 넘겨 준 방문자 주소를 믿을지 정하는 설정. 모드는 [mode]가 정한다.
 * IP 한도가 꺼져 있으면([rateLimitEnabled]가 거짓) 주소를 고를 일이 없어 나머지 값은 쓰지 않는다. 비밀이 없어도 아무것도 막지 않는다.
 *
 * @property proxySecrets 프론트엔드 프록시가 `X-SantaCut-Proxy-Key` 헤더로 보내는 공유 비밀(`PROXY_SHARED_SECRET`).
 * 비밀을 바꾸는 동안 새 값과 옛 값을 함께 받도록 쉼표로 여러 개 적을 수 있다(`새값,옛값`). 값마다 앞뒤 공백을 지우고, 32자 이상이어야 한다
 * @property enforce 비밀이 있을 때 맞는 요청의 헤더만 믿을지(`CLIENT_IP_ENFORCE`). 거짓이면 보고 전용으로 세기만 한다
 * @property trustWithoutSecret 비밀이 없을 때 헤더를 확인 없이 믿을지(`CLIENT_IP_TRANSITION`)
 * @property rateLimitEnabled IP 한도(`santacut.rate-limit.enabled`, `CLIENT_RATE_LIMIT_ENABLED`)가 켜져 있는지. 설정 파일이 같은 값을 넘긴다
 */
@ConfigurationProperties(prefix = "santacut.client-ip")
data class ClientIpProperties(
    val proxySecrets: String = "",
    val enforce: Boolean = true,
    val trustWithoutSecret: Boolean = false,
    val rateLimitEnabled: Boolean = false,
) {
    private val secrets: List<ByteArray> = proxySecrets.split(SECRET_SEPARATOR)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .onEach { require(it.length >= MIN_SECRET_LENGTH) { "PROXY_SHARED_SECRET의 값은 각각 ${MIN_SECRET_LENGTH}자 이상이어야 합니다." } }
        .map(String::toByteArray)

    fun mode(): ClientIpTrustMode = when {
        secrets.isEmpty() && trustWithoutSecret -> ClientIpTrustMode.TRANSITION
        secrets.isEmpty() -> ClientIpTrustMode.CONNECTION_ONLY
        enforce -> ClientIpTrustMode.ENFORCE
        else -> ClientIpTrustMode.REPORT_ONLY
    }

    /**
     * [presented]가 설정한 비밀 가운데 하나와 같으면 참이다. 어느 비밀과 맞았는지 시간으로 드러나지 않게
     * 비밀마다 끝까지 비교한다(단락 평가하지 않는 `or`).
     */
    fun accepts(presented: String?): Boolean {
        if (presented == null) return false
        val candidate = presented.toByteArray()
        return secrets.fold(false) { matched, secret -> MessageDigest.isEqual(secret, candidate) or matched }
    }

    override fun toString(): String =
        "ClientIpProperties(proxySecrets=****, enforce=$enforce, trustWithoutSecret=$trustWithoutSecret, " +
            "rateLimitEnabled=$rateLimitEnabled)"

    companion object {
        private const val SECRET_SEPARATOR = ","
        private const val MIN_SECRET_LENGTH = 32
    }
}
