package com.santacut.presentation.roast.controller

import com.santacut.application.analysis.command.OpenAnalysisStreamCommand
import com.santacut.application.analysis.facade.AnalysisStatusFacade
import com.santacut.application.analysis.result.RecapChangeResult
import com.santacut.application.roast.command.MyRecapCommand
import com.santacut.application.roast.facade.RecapFacade
import com.santacut.presentation.roast.docs.StreamMyRecapApi
import com.santacut.presentation.roast.response.RecapResponse
import com.santacut.presentation.roast.stream.RecapStream
import com.santacut.presentation.roast.stream.RecapStreams
import io.swagger.v3.oas.annotations.Parameter
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.http.ResponseEntity
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.util.UUID

/**
 * 참가자의 최신 리캡(카드 덱과 장문 보고서)을 SSE로 밀어 준다. 리캡 조회 폴링(GET /v1/me/recap)을 대신할 수 있을 뿐 없애지 않는다.
 *
 * 열린 스트림은 이 인스턴스 메모리([RecapStreams])에만 있다. 카드 문장이나 보고서 몫을 반영한 트랜잭션이 커밋되면
 * 실행기가 변경을 알리고, 이 controller가 그 참가자의 스트림이 열려 있을 때만 리캡을 다시 읽어 보낸다.
 * 스트림 수 상한은 진행 상황 스트림과 같은 규칙을 이 스트림 목록에 따로 적용한다.
 */
@RestController
class RecapStreamController(
    private val recapFacade: RecapFacade,
    private val analysisStatusFacade: AnalysisStatusFacade,
) {
    private val streams = RecapStreams()
    private val logger = LoggerFactory.getLogger(RecapStreamController::class.java)

    @GetMapping("/v1/me/recap/events")
    @StreamMyRecapApi
    fun events(@AuthenticationPrincipal @Parameter(hidden = true) participantId: UUID): ResponseEntity<SseEmitter> {
        val stream = RecapStream(SseEmitter(STREAM_TIMEOUT_MS))
        streams.open(
            participantId,
            stream,
            { openStreams, replacing -> analysisStatusFacade.verifyStreamOpenable(OpenAnalysisStreamCommand(openStreams, replacing)) },
            { loadRecap(participantId) },
        )
        return ResponseEntity.ok(stream.emitter)
    }

    /** 커밋된 리캡 변경을 그 참가자의 스트림으로 보낸다. 스트림이 없으면 읽지 않는다. 실패해도 작업 흐름을 막지 않도록 로그만 남긴다. */
    @EventListener
    fun onRecapChange(change: RecapChangeResult) {
        if (!streams.watches(change.participantId)) return
        try {
            streams.publish(change.participantId, loadRecap(change.participantId))
        } catch (exception: RuntimeException) {
            logger.warn("리캡 스트림 다시 보내기 실패: {}", exception.javaClass.simpleName)
        }
    }

    /** 열린 스트림마다 SSE 주석을 보내 연결을 살려 둔다. */
    @Scheduled(fixedRate = HEARTBEAT_INTERVAL_MS)
    fun sendHeartbeats() {
        streams.heartbeat()
    }

    private fun loadRecap(participantId: UUID): RecapResponse = RecapResponse.from(recapFacade.getMyRecap(MyRecapCommand(participantId)))

    companion object {
        /** 서버가 스트림을 닫는 시간. 보고서는 채점 뒤 길어야 약 100초 안에 끝나므로 넉넉히 3분이다. */
        private const val STREAM_TIMEOUT_MS = 180_000L
        private const val HEARTBEAT_INTERVAL_MS = 15_000L
    }
}
