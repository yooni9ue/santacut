package com.santacut.presentation.analysis.controller

import com.santacut.application.analysis.command.AnalysisJobCommand
import com.santacut.application.analysis.command.OpenAnalysisStreamCommand
import com.santacut.application.analysis.facade.AnalysisStatusFacade
import com.santacut.application.analysis.result.AnalysisStatusChangeResult
import com.santacut.application.analysis.result.AnalysisStatusResult
import com.santacut.presentation.analysis.docs.StreamAnalysisStatusApi
import com.santacut.presentation.analysis.stream.AnalysisStatusEvent
import com.santacut.presentation.analysis.stream.AnalysisStatusStream
import com.santacut.presentation.analysis.stream.AnalysisStatusStreams
import io.swagger.v3.oas.annotations.Parameter
import jakarta.annotation.PreDestroy
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.http.ResponseEntity
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.time.Clock
import java.time.Duration
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * 분석 작업 진행 상황을 SSE로 밀어 준다. 폴링(GET /v1/analyses/{id})을 대신할 수 있을 뿐 없애지 않는다.
 *
 * 열린 스트림은 이 인스턴스 메모리([AnalysisStatusStreams])에만 있다. 작업 상태가 바뀐 트랜잭션이 커밋되면
 * facade가 새 상태를 알리고, 이 controller가 그 참가자의 스트림으로 보낸다. 스트림마다 따로 DB를 다시 읽지 않는다.
 * 최소 노출 시간 때문에 늦춰 보여 주는 상태(nextChangeAt이 있음)는 작업 행이 더 바뀌지 않아도 그 시각에 상태를 한 번 다시 읽어 보낸다.
 * 이 예약은 작업자 폴링이 쓰는 기본 스케줄러 스레드가 아니라 이 controller의 스레드 하나에서 돌려, 긴 작업 뒤로 밀리지 않게 한다.
 */
@RestController
class AnalysisStreamController(
    private val analysisStatusFacade: AnalysisStatusFacade,
    private val clock: Clock,
) {
    private val streams = AnalysisStatusStreams()
    private val pacer: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "analysis-stream-pacer").apply { isDaemon = true }
    }
    private val logger = LoggerFactory.getLogger(AnalysisStreamController::class.java)

    @GetMapping("/v1/analyses/{id}/events")
    @StreamAnalysisStatusApi
    fun events(
        @AuthenticationPrincipal @Parameter(hidden = true) participantId: UUID,
        @PathVariable id: UUID,
    ): ResponseEntity<SseEmitter> {
        val stream = AnalysisStatusStream(id.toString(), SseEmitter(STREAM_TIMEOUT_MS))
        streams.open(
            participantId,
            stream,
            { openStreams, replacing -> analysisStatusFacade.verifyStreamOpenable(OpenAnalysisStreamCommand(openStreams, replacing)) },
            { AnalysisStatusEvent.from(loadStatus(participantId, id)) },
        )
        return ResponseEntity.ok(stream.emitter)
    }

    /** 커밋된 상태 변경을 그 참가자의 스트림으로 보낸다. */
    @EventListener
    fun onStatusChange(change: AnalysisStatusChangeResult) {
        streams.publish(change.participantId, AnalysisStatusEvent.from(change.status))
        scheduleRefresh(change.participantId, change.status)
    }

    /** 열린 스트림마다 SSE 주석을 보내 연결을 살려 둔다. 작업자와 같은 스케줄러 스레드라 작업이 길면 늦을 수 있다. */
    @Scheduled(fixedRate = HEARTBEAT_INTERVAL_MS)
    fun sendHeartbeats() {
        streams.heartbeat()
    }

    @PreDestroy
    fun shutdownPacer() {
        pacer.shutdownNow()
    }

    private fun loadStatus(participantId: UUID, jobId: UUID): AnalysisStatusResult =
        analysisStatusFacade.getStatus(AnalysisJobCommand(participantId, jobId)).also { status -> scheduleRefresh(participantId, status) }

    /** 늦춰 보여 주는 상태면 보여 줄 단계가 바뀌는 시각에 다시 읽어 보내도록 예약한다. 그 작업을 보는 스트림이 없으면 예약하지 않는다. */
    private fun scheduleRefresh(participantId: UUID, status: AnalysisStatusResult) {
        val changeAt = status.nextChangeAt ?: return
        if (!streams.watches(participantId, status.id)) return
        val delayMs = Duration.between(clock.instant(), changeAt).toMillis().coerceAtLeast(0) + REFRESH_MARGIN_MS
        pacer.schedule({ refresh(participantId, status.id) }, delayMs, TimeUnit.MILLISECONDS)
    }

    private fun refresh(participantId: UUID, jobId: String) {
        if (!streams.watches(participantId, jobId)) return
        try {
            streams.publish(participantId, AnalysisStatusEvent.from(loadStatus(participantId, UUID.fromString(jobId))))
        } catch (exception: RuntimeException) {
            logger.warn("분석 작업 {} 진행 상황 다시 보내기 실패: {}", jobId, exception.javaClass.simpleName)
        }
    }

    companion object {
        /** 경계 시각 바로 앞에서 읽어 같은 단계를 또 읽지 않도록 조금 늦게 깨운다. */
        private const val REFRESH_MARGIN_MS = 50L

        /** 서버가 스트림을 닫는 시간. 브라우저 EventSource는 닫히면 Last-Event-ID를 붙여 다시 연결한다. */
        private const val STREAM_TIMEOUT_MS = 300_000L
        private const val HEARTBEAT_INTERVAL_MS = 15_000L
    }
}
