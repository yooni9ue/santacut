package com.santacut.presentation.roast.stream

import com.santacut.presentation.roast.response.RecapResponse
import org.springframework.http.MediaType
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.io.IOException

/**
 * 참가자 한 명이 연 리캡 스트림. 리캡 조회와 같은 JSON을 `recap` 이벤트로 보내고, 카드 문장과 장문 보고서를 다 쓴 리캡을 보내면 닫는다.
 * 클라이언트가 끊었거나 시간이 다 됐거나 오류가 나면 [onFinish]로 등록한 정리 작업을 한 번 부른다.
 */
class RecapStream(
    val emitter: SseEmitter,
) {
    private var sentAny = false
    private var finishAction: () -> Unit = {}
    private var finished = false

    fun isOpen(): Boolean = !finished

    /** 정리 작업을 등록하고 SSE 연결의 완료·시간 초과·오류에 잇는다. */
    fun onFinish(action: () -> Unit) {
        finishAction = action
        emitter.onCompletion(::finish)
        emitter.onTimeout(::close)
        emitter.onError { finish() }
    }

    /** 새 리캡을 보낸다. 더 기다릴 것이 없는 리캡을 보내면 닫는다. */
    @Synchronized
    fun send(recap: RecapResponse) {
        if (finished) return
        val sent = trySend(SseEmitter.event().name(EVENT_NAME).data(recap, MediaType.APPLICATION_JSON))
        sentAny = true
        if (sent && isSettled(recap)) close()
    }

    /** 연결 직후 읽은 현재 리캡을 보낸다. 읽는 사이 더 새로운 리캡을 이미 보냈으면 낡은 리캡으로 덮지 않는다. */
    @Synchronized
    fun sendInitial(recap: RecapResponse) {
        if (!sentAny) send(recap)
    }

    /** 연결을 살려 두는 SSE 주석 한 줄. 프록시가 쉬는 연결을 끊지 않게 한다. */
    @Synchronized
    fun heartbeat() {
        if (!finished) trySend(SseEmitter.event().comment(HEARTBEAT_COMMENT))
    }

    /** 스트림을 정상 종료한다. 같은 참가자가 새 스트림을 열었거나 시간이 다 됐거나 다 쓴 리캡을 보냈을 때다. */
    @Synchronized
    fun close() {
        if (finished) return
        emitter.complete()
        finish()
    }

    private fun isSettled(recap: RecapResponse): Boolean = !recap.recapPending && !recap.reportPending

    /** 보내지 못하면(클라이언트가 끊음, 이미 끝난 연결) 스트림을 오류로 끝내고 정리한다. */
    private fun trySend(event: SseEmitter.SseEventBuilder): Boolean =
        try {
            emitter.send(event)
            true
        } catch (exception: IOException) {
            failWith(exception)
        } catch (exception: IllegalStateException) {
            failWith(exception)
        }

    private fun failWith(exception: Exception): Boolean {
        emitter.completeWithError(exception)
        finish()
        return false
    }

    private fun finish() {
        if (finished) return
        finished = true
        finishAction()
    }

    companion object {
        const val EVENT_NAME = "recap"
        private const val HEARTBEAT_COMMENT = "heartbeat"
    }
}
