package com.santacut.presentation.roast.stream

import com.santacut.presentation.roast.response.RecapResponse
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * 이 앱 인스턴스에 열려 있는 리캡 스트림. 참가자 한 명당 하나이며, 새로 열면 이전 것을 닫고 대신한다.
 * 서버가 한 대라 메모리에만 둔다. 끝난 스트림은 스스로 목록에서 빠진다.
 */
class RecapStreams(
    private val values: MutableMap<UUID, RecapStream> = ConcurrentHashMap(),
) {
    fun size(): Int = values.size

    /**
     * [stream]을 이 참가자의 스트림으로 먼저 등록한 뒤 [loadInitial]로 현재 리캡을 읽어 보낸다.
     * 읽기 전에 등록하므로, 읽는 사이 보고서 몫이 반영돼도 그 알림을 놓치지 않는다.
     * 이전 스트림은 읽기에 성공한 뒤에야 닫는다. 읽기에 실패하면(결과나 리캡이 없음) 새 스트림만 닫고 이전 스트림을 되돌린다.
     *
     * @param verifyOpenable 지금 열린 스트림 수와 이 참가자 스트림을 대신하는지를 받아 상한을 확인한다
     */
    fun open(
        participantId: UUID,
        stream: RecapStream,
        verifyOpenable: (openStreams: Int, replacing: Boolean) -> Unit,
        loadInitial: () -> RecapResponse,
    ) {
        val previous = register(participantId, stream, verifyOpenable)
        val initial = try {
            loadInitial()
        } catch (exception: RuntimeException) {
            restore(participantId, stream, previous)
            throw exception
        }
        previous?.close()
        stream.sendInitial(initial)
    }

    /** 이 참가자가 연 스트림이 있으면 새 리캡을 보낸다. */
    fun publish(participantId: UUID, recap: RecapResponse) {
        values[participantId]?.send(recap)
    }

    /** 이 참가자가 연 스트림이 아직 열려 있는지. */
    fun watches(participantId: UUID): Boolean = values[participantId]?.isOpen() == true

    fun heartbeat() {
        values.values.forEach { stream -> stream.heartbeat() }
    }

    /** 상한 확인과 등록을 한 잠금 안에서 해, 동시에 들어온 요청이 함께 상한을 넘지 못하게 한다. 대신한 이전 스트림을 돌려준다. */
    @Synchronized
    private fun register(
        participantId: UUID,
        stream: RecapStream,
        verifyOpenable: (openStreams: Int, replacing: Boolean) -> Unit,
    ): RecapStream? {
        verifyOpenable(values.size, values.containsKey(participantId))
        stream.onFinish { values.remove(participantId, stream) }
        return values.put(participantId, stream)
    }

    /** 열지 못한 [stream]을 닫고, 이전 스트림이 아직 열려 있으면 그 자리에 되돌린다. */
    @Synchronized
    private fun restore(participantId: UUID, stream: RecapStream, previous: RecapStream?) {
        if (previous != null && previous.isOpen()) values.replace(participantId, stream, previous)
        stream.close()
    }
}
