package com.santacut.domain.roast.model

import java.time.Duration

/**
 * 장문 보고서 윤문 호출에 줄 수 있는 시간. 보고서는 리캡 대기([Roast.RECAP_WAIT]) 안에 끝나야 하므로, 보고서 실행기 시작부터 지난 시간과 반영 여유([MARGIN])를 뺀
 * 남은 시간 안에서만 윤문한다. 윤문은 생각 수준이 낮아 보고서 호출보다 훨씬 빨리 끝나므로, 남은 시간이 [MIN_POLISH]만 되면 시도하고 남은 시간까지만 기다린다.
 */
object ReportPolishWindow {
    /** 남은 시간에서 빼 두는 여유. 윤문을 기다린 뒤 보고서를 반영하는 시간과, 보고서 대기 표시와 실행기 시작 사이의 틈을 덮는다. */
    val MARGIN: Duration = Duration.ofSeconds(5)

    /** 윤문을 시도할 최소 남은 시간. 생각 수준 LOW 윤문 호출은 보통 이 안에 끝난다. */
    val MIN_POLISH: Duration = Duration.ofSeconds(15)

    /** 실행기 시작부터 [elapsed]가 지났을 때 윤문을 기다릴 시간. [MIN_POLISH]만큼 남지 않았으면 null(윤문을 건너뛴다)이다. [reportTook]은 로그 비교용으로만 받는다. */
    @Suppress("UNUSED_PARAMETER")
    fun of(elapsed: Duration, reportTook: Duration): Duration? {
        val remaining = Roast.RECAP_WAIT.minus(elapsed).minus(MARGIN)
        return remaining.takeIf { left -> left >= MIN_POLISH }
    }
}
