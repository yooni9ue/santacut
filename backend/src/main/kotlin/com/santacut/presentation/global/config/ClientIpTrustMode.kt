package com.santacut.presentation.global.config

/**
 * 프론트엔드 프록시(Vercel)가 넘긴 방문자 주소 헤더(`X-Real-IP`)를 언제 믿을지.
 */
enum class ClientIpTrustMode {
    /** 비밀도 전환 플래그도 없다. 헤더를 믿지 않고 연결 주소로 센다. Vercel 뒤라면 모든 방문자가 Vercel 주소로 묶인다. */
    CONNECTION_ONLY,

    /** 비밀 없이 전환 플래그만 켰다. 헤더를 확인 없이 믿는다. 원본을 바로 부르면 주소를 속일 수 있다. */
    TRANSITION,

    /** 비밀은 있지만 강제하지 않는다. 비밀이 맞는지 세어 로그로 남기고, 헤더는 전환 모드처럼 믿는다. */
    REPORT_ONLY,

    /** 비밀이 맞는 요청의 헤더만 믿는다. */
    ENFORCE,
}
