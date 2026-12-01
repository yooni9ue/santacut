package com.santacut.presentation.global.security

import org.slf4j.LoggerFactory
import java.time.Clock
import java.time.Duration
import java.util.EnumMap
import java.util.concurrent.atomic.AtomicLong

/**
 * 프록시 비밀 확인 결과([ProxyKeyCheck])를 종류별로 세고, 종류마다 1분에 한 번만 그동안 센 수와 가린 주소를 로그로 남긴다.
 * 강제 모드는 맞지 않은 요청(틀림·없음)만, 보고 전용 모드는 맞은 요청까지 남겨 프론트가 비밀을 제대로 붙이는지 확인하게 한다.
 *
 * @property enforcing 강제 모드면 참. 로그 문구와 맞은 요청을 남길지가 달라진다
 */
class ProxyKeyAudit(
    private val clock: Clock,
    private val enforcing: Boolean,
) {
    private val log = LoggerFactory.getLogger(ProxyKeyAudit::class.java)
    private val counts = EnumMap<ProxyKeyCheck, AtomicLong>(ProxyKeyCheck::class.java)
    private val lastLoggedAt = EnumMap<ProxyKeyCheck, AtomicLong>(ProxyKeyCheck::class.java)

    init {
        ProxyKeyCheck.entries.forEach {
            counts[it] = AtomicLong()
            lastLoggedAt[it] = AtomicLong(NEVER_LOGGED)
        }
    }

    /** [check]를 하나 센다. [maskedPeer]는 이미 가린 연결 주소다. */
    fun record(check: ProxyKeyCheck, maskedPeer: String) {
        val count = counts.getValue(check).incrementAndGet()
        if (enforcing && check == ProxyKeyCheck.MATCH) return
        if (!claimLogSlot(check)) return
        counts.getValue(check).addAndGet(-count)
        val outcome = if (enforcing) ENFORCING_OUTCOME else REPORT_ONLY_OUTCOME
        if (check == ProxyKeyCheck.MATCH) {
            log.info(MESSAGES.getValue(check), count, maskedPeer, outcome)
        } else {
            log.warn(MESSAGES.getValue(check), count, maskedPeer, outcome)
        }
    }

    private fun claimLogSlot(check: ProxyKeyCheck): Boolean {
        val now = clock.millis()
        val slot = lastLoggedAt.getValue(check)
        val last = slot.get()
        if (last != NEVER_LOGGED && now - last < LOG_INTERVAL.toMillis()) return false
        return slot.compareAndSet(last, now)
    }

    companion object {
        private const val NEVER_LOGGED = -1L
        private val LOG_INTERVAL = Duration.ofMinutes(1)
        private const val ENFORCING_OUTCOME = "X-Real-IP를 믿지 않고 연결 주소로 셌다"
        private const val REPORT_ONLY_OUTCOME = "보고 전용이라 X-Real-IP를 그대로 믿었다"
        private val MESSAGES = mapOf(
            ProxyKeyCheck.MATCH to "클라이언트 IP: X-SantaCut-Proxy-Key가 맞는 요청 {}건(최근 peer={}). {}.",
            ProxyKeyCheck.MISMATCH to "클라이언트 IP: X-SantaCut-Proxy-Key가 틀린 요청 {}건(최근 peer={}). {}.",
            ProxyKeyCheck.MISSING to "클라이언트 IP: X-Real-IP는 있는데 X-SantaCut-Proxy-Key가 없는 요청 {}건(최근 peer={}). {}.",
        )
    }
}
