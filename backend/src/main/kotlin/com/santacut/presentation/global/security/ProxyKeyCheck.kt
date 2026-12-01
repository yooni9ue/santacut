package com.santacut.presentation.global.security

/**
 * 방문자 주소 헤더(`X-Real-IP`)가 실린 요청에서 프록시 비밀 헤더(`X-SantaCut-Proxy-Key`)를 확인한 결과.
 */
enum class ProxyKeyCheck {
    /** 설정한 비밀 가운데 하나와 같다. */
    MATCH,

    /** 비밀 헤더가 있지만 어느 비밀과도 다르다. 설정 실수이거나 주소를 속이려는 시도다. */
    MISMATCH,

    /** 비밀 헤더가 없다. 프론트가 아직 헤더를 붙이지 않았거나 원본을 바로 불렀다. */
    MISSING,
}
