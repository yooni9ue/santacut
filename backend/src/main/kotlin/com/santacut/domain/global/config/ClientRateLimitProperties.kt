package com.santacut.domain.global.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * 클라이언트 IP별 요청 한도. 앱 메모리에서 세므로 앱이 다시 뜨면 처음부터 센다.
 *
 * 기본은 꺼 둔다(오너 결정, 2026-12-02). 와이파이·통신사 CGNAT·Vercel 프록시 때문에 IP로 실제 사용자를 막는 일이 없어야 한다.
 * 비용이 걱정되는 비상시에만 `CLIENT_RATE_LIMIT_ENABLED=true`로 켠다.
 *
 * 국내 이동통신사는 공인 IPv4 하나를 많은 가입자가 나눠 쓰고(CGNAT), 학교·회사·카페 와이파이도 한 주소로 나간다.
 * 그래서 IP 한도는 한 사람의 남용을 막는 선이 아니라 한 네트워크가 비용을 몰아 쓰지 못하게 하는 큰 울타리로 둔다.
 * 사람 한 명의 한도는 참가자별 하루 제출 한도가, 전체 AI 비용은 AI 비용 가드(`AiBudgetService`, `santacut.ai.budget.*`)가 맡는다.
 *
 * @property enabled 켜져 있을 때만 IP별 한도를 센다(`CLIENT_RATE_LIMIT_ENABLED`). 꺼져 있으면 아무 요청도 막지 않는다
 * @property registrationsPerClient IP 하나가 [registrationWindow] 동안 만들 수 있는 참가자 수
 * @property registrationWindow 참가 등록 한도를 세는 창 길이
 * @property submissionsPerClient IP 하나가 [submissionWindow] 동안 낼 수 있는 분석 제출 수(JSON 제출과 원본 파일 합산)
 * @property submissionWindow 분석 제출 한도를 세는 창 길이
 */
@ConfigurationProperties(prefix = "santacut.rate-limit")
data class ClientRateLimitProperties(
    val enabled: Boolean = false,
    val registrationsPerClient: Int = 60,
    val registrationWindow: Duration = Duration.ofHours(1),
    val submissionsPerClient: Int = 100,
    val submissionWindow: Duration = Duration.ofHours(24),
)
