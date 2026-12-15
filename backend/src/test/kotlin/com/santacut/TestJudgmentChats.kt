package com.santacut

import com.santacut.domain.analysis.model.ScoringMessage
import java.time.LocalDateTime

/** 심판 덱 테스트용 합성 단체 대화(본인, 상대1, 상대2). 실제 사람 대화가 아니다. */
object TestJudgmentChats {
    const val FIRST = "상대1"
    const val SECOND = "상대2"
    val SPEAKER_NAMES = listOf("김산타", "박루돌", "이요정")
    private val QUIET_DAY: LocalDateTime = LocalDateTime.of(2026, 2, 3, 9, 0)
    private val BUSY_DAY: LocalDateTime = LocalDateTime.of(2026, 3, 14, 20, 0)
    private val NIGHT: LocalDateTime = LocalDateTime.of(2026, 4, 2, 1, 0)

    /** 시각순 메시지. 3월 14일이 방 말풍선이 가장 많은 날이고, 그날 상대1이 본인 이름(산타, 김산타)을 부른다. */
    fun messages(): List<ScoringMessage> {
        val quiet = List(QUIET_COUNT) { index ->
            val speaker = if (index % 2 == 0) ScoringMessage.SELF else FIRST
            ScoringMessage(QUIET_DAY.plusMinutes(index * 3L), "오늘 점심 뭐 먹을까 고민중 $index?", speaker)
        }
        val busy = listOf(
            ScoringMessage(BUSY_DAY, "김산타 오늘 모임 몇 시야", FIRST),
            ScoringMessage(BUSY_DAY.plusMinutes(2), "일곱 시에 역 앞에서 보자", ScoringMessage.SELF),
            ScoringMessage(BUSY_DAY.plusMinutes(3), "산타야 나 조금 늦을 것 같아", SECOND),
            ScoringMessage(BUSY_DAY.plusMinutes(4), "괜찮아 천천히 와도 돼", ScoringMessage.SELF),
            ScoringMessage(BUSY_DAY.plusMinutes(5), "케이크는 내가 사 갈게 www.example.com", FIRST),
            ScoringMessage(BUSY_DAY.plusMinutes(6), "사진", SECOND),
        ) + List(BUSY_EXTRA) { index -> ScoringMessage(BUSY_DAY.plusMinutes(10L + index), "좋아 좋아 $index", if (index % 3 == 0) SECOND else FIRST) }
        val night = List(NIGHT_COUNT) { index -> ScoringMessage(NIGHT.plusMinutes(index * 5L), "잠이 안 와서 그냥 말 걸어 봄", if (index % 2 == 0) SECOND else ScoringMessage.SELF) }
        return quiet + busy + night
    }

    private const val QUIET_COUNT = 24
    private const val BUSY_EXTRA = 24
    private const val NIGHT_COUNT = 12
}
