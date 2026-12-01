package com.santacut.presentation.global.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.security.MessageDigest

/**
 * 프론트엔드 프록시(Vercel)가 넘겨 준 클라이언트 IP를 믿을지 정하는 설정.
 *
 * @property proxySecret 프론트엔드 프록시가 `X-SantaCut-Proxy-Key` 헤더로 보내는 공유 비밀(`PROXY_SHARED_SECRET`).
 * 비어 있으면 전환 모드라 비밀 없이도 프록시 IP 헤더를 믿는다
 */
@ConfigurationProperties(prefix = "santacut.client-ip")
data class ClientIpProperties(
    val proxySecret: String = "",
) {
    /** 비밀을 설정했으면 참이다. 이때는 비밀이 맞는 요청의 IP 헤더만 믿는다. */
    fun enforcing(): Boolean = proxySecret.isNotBlank()

    /** 설정한 비밀이 없거나 [presented]가 비밀과 다르면 거짓이다. 길이 말고는 시간 차이가 나지 않게 비교한다. */
    fun accepts(presented: String?): Boolean {
        if (!enforcing() || presented == null) return false
        return MessageDigest.isEqual(proxySecret.toByteArray(), presented.toByteArray())
    }

    override fun toString(): String = "ClientIpProperties(proxySecret=****)"
}
