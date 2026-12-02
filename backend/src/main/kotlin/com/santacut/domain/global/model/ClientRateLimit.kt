package com.santacut.domain.global.model

import com.santacut.domain.global.exception.ErrorCode
import com.santacut.domain.global.exception.SantaCutException
import java.time.Duration
import java.time.Instant

/**
 * 클라이언트 IP 하나가 [window] 동안 할 수 있는 요청 수. 참가자를 새로 만들어 참가자별 한도를 피하는 일을 막는다.
 * 고정 창으로 센다. 창은 그 IP의 첫 요청 때 열리고 [window]가 지나면 닫힌다.
 *
 * 기억하는 IP 수는 [maxTrackedClients]를 넘지 않는다. 끝난 창을 지워도 꽉 차 있으면 처음 보는 IP는 자리가 날 때까지 받지 않는다.
 * 주소를 바꿔 가며 보내는 요청이 메모리를 끝없이 늘리지 못하게 한다.
 *
 * @property maxRequests 창 하나에서 받을 요청 수
 * @property window 창 길이
 * @property maxTrackedClients 한 번에 기억하는 IP 수 상한
 * @property enabled 거짓이면 아무것도 세지 않고 모든 요청을 받는다(기본 설정에서 IP 한도는 꺼져 있다)
 */
class ClientRateLimit(
    private val maxRequests: Int,
    private val window: Duration,
    private val maxTrackedClients: Int = MAX_TRACKED_CLIENTS,
    private val enabled: Boolean = true,
) {
    private val windows = RequestWindows()

    /**
     * [client]의 요청을 하나 센다. 한도를 넘으면 [ErrorCode.CLIENT_RATE_LIMITED]이고 retry_at은 창이 닫히는 시각이다.
     * 기억하는 IP가 꽉 찼는데 처음 보는 [client]면 창을 만들지 않고 같은 오류를 낸다. retry_at은 가장 먼저 닫히는 창의 시각이다.
     * 한도가 꺼져 있거나 [client]가 null이면(HTTP 밖의 호출) 세지 않는다.
     */
    fun acquire(client: String?, now: Instant) {
        if (!enabled || client == null) return
        rejectWhenFull(client, now)
        val current = windows.record(client, now, window)
        if (current.count <= maxRequests) return
        throw SantaCutException(ErrorCode.CLIENT_RATE_LIMITED, "count=${current.count}", current.retryAt(window))
    }

    private fun rejectWhenFull(client: String, now: Instant) {
        if (windows.size() < maxTrackedClients) return
        windows.evictOverAt(now, window)
        if (windows.size() < maxTrackedClients || windows.contains(client)) return
        val retryAt = windows.earliestRetryAt(window) ?: now.plus(window)
        throw SantaCutException(ErrorCode.CLIENT_RATE_LIMITED, TRACKED_CLIENTS_FULL, retryAt)
    }

    companion object {
        /**
         * 한 한도가 기억하는 IP 수 상한. 창 하나가 대략 200바이트라 꽉 차도 한도 하나에 10MB쯤이다.
         * 제출 창은 24시간이라 출시 날 하루 방문 IP가 이 수를 넘으면 새 IP가 막히므로 넉넉히 둔다.
         */
        const val MAX_TRACKED_CLIENTS = 50_000
        private const val TRACKED_CLIENTS_FULL = "tracked-clients-full"
    }
}
