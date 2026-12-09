package com.santacut.application.analysis.result

import java.util.UUID

/**
 * 리캡 덱 완성이나 장문 보고서 몫을 반영한 트랜잭션이 커밋된 뒤 리캡 스트림에 알리는 변경. 새 리캡은 받는 쪽이 다시 읽는다.
 *
 * @property participantId 리캡이 바뀐 참가자
 */
data class RecapChangeResult(
    val participantId: UUID,
)
