package com.santacut.presentation.global.security

import java.net.Inet4Address
import java.net.InetAddress

/**
 * IP별 한도를 셀 때 쓰는 클라이언트 주소. IPv4는 주소 하나를, IPv6은 앞 64비트(/64)를 한 클라이언트로 본다.
 * 통신사와 가정용 공유기는 가입자 하나에 /64를 통째로 주므로, IPv6 주소를 그대로 세면 주소만 바꿔 가며 한도를 피할 수 있다.
 */
class ClientIpAddress private constructor(private val address: InetAddress) {
    /** 한도를 세는 열쇠. IPv4는 `203.0.113.7`, IPv6은 `2001:db8:1:2:0:0:0:0/64` 꼴이다. */
    fun bucket(): String {
        if (address is Inet4Address) return address.hostAddress
        val prefix = address.address.copyOf(IPV6_PREFIX_BYTES) + ByteArray(IPV6_BYTES - IPV6_PREFIX_BYTES)
        return InetAddress.getByAddress(prefix).hostAddress + IPV6_PREFIX_SUFFIX
    }

    /** 로그에 남길 때 쓰는 가린 주소. IPv4는 마지막 옥텟을, IPv6은 뒤 64비트를 가린다. */
    fun masked(): String {
        if (address !is Inet4Address) return bucket()
        return address.hostAddress.substringBeforeLast(IPV4_SEPARATOR) + MASKED_OCTET
    }

    companion object {
        private const val IPV6_BYTES = 16
        private const val IPV6_PREFIX_BYTES = 8
        private const val IPV6_PREFIX_SUFFIX = "/64"
        private const val IPV4_SEPARATOR = "."
        private const val MASKED_OCTET = ".x"
        private const val IPV6_MARKER = ':'
        private const val MAX_IPV6_LENGTH = 45

        /** 앞자리 0 없는 십진수 네 마디. 8진수·16진수·줄인 꼴(`1.2`)은 받지 않는다. */
        private val IPV4_LITERAL = Regex("""(0|[1-9]\d{0,2})(\.(0|[1-9]\d{0,2})){3}""")

        /** IPv6 리터럴에 나올 수 있는 글자만. 영역 ID(`%eth0`)나 대괄호는 받지 않는다. */
        private val IPV6_LITERAL = Regex("""[0-9A-Fa-f:.]+""")

        /** [raw]가 IP 리터럴이 아니면(없음, 빈 값, 호스트 이름, 쉼표 목록, 범위를 넘는 옥텟) null이다. DNS는 조회하지 않는다. */
        fun parse(raw: String?): ClientIpAddress? {
            val value = raw?.trim().orEmpty()
            if (!isLiteral(value)) return null
            return runCatching { ClientIpAddress(InetAddress.ofLiteral(value)) }.getOrNull()
        }

        private fun isLiteral(value: String): Boolean = IPV4_LITERAL.matches(value) ||
            (value.length <= MAX_IPV6_LENGTH && value.contains(IPV6_MARKER) && IPV6_LITERAL.matches(value))
    }
}
