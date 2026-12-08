package com.santacut.domain.roast.model

import java.time.Duration

/**
 * 장문 보고서 윤문 호출에 줄 수 있는 시간. 보고서는 리캡 대기([Roast.RECAP_WAIT]) 안에 끝나야 하므로, 보고서 실행기 시작부터 지난 시간과 반영 여유([MARGIN])를 뺀
 * 남은 시간 안에서만 윤문한다. 윤문 호출 시간은 방금 성공한 보고서 호출 시간으로 어림한다(윤문은 생각 수준이 낮아 보통 더 빨리 끝난다).
 */
object ReportPolishWindow {
    /** 남은 시간에서 빼 두는 여유. 윤문을 기다린 뒤 보고서를 반영하는 시간과, 보고서 대기 표시와 실행기 시작 사이의 틈을 덮는다. */
    val MARGIN: Duration = Duration.ofSeconds(5)

    /** 실행기 시작부터 [elapsed]가 지났고 보고서 호출이 [reportTook] 걸렸을 때 윤문을 기다릴 시간. 그만큼 남지 않았으면 null(윤문을 건너뛴다)이다. */
    fun of(elapsed: Duration, reportTook: Duration): Duration? {
        val remaining = Roast.RECAP_WAIT.minus(elapsed).minus(MARGIN)
        return remaining.takeIf { left -> left.isPositive && left >= reportTook }
    }
}
