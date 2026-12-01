package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 리캡 기록 카드 문구 리소스(recap/stats.json). 앱이 뜰 때 한 번 읽어 검사하고, 위반이 있으면 앱을 띄우지 않는다.
 *
 * @property timeRatios 시간대 카드의 덧붙는 사실 후보 지표와 그 이름
 * @property templates 변형별 문구
 */
data class RecapStatCopy(
    val version: Int,
    @JsonProperty("time_ratios") val timeRatios: RecapTimeRatios,
    val templates: RecapStatTemplates,
) {
    /** 문구 위반과 엔진이 모르는 시간대 비율 지표. */
    fun violations(): List<String> = templates.violations() + timeRatios.violations()

    companion object {
        const val VERSION = 1
    }
}
