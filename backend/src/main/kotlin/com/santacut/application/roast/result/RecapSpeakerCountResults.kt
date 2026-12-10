package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.SpeakerCounts

/** 분석 기간 안 화자별 메시지 수. 본인이 맨 앞이고 합은 분석 메시지 수와 같다. */
data class RecapSpeakerCountResults(val values: List<RecapSpeakerCountResult>) {
    companion object {
        fun from(counts: SpeakerCounts): RecapSpeakerCountResults =
            RecapSpeakerCountResults(counts.toList().map { count -> RecapSpeakerCountResult(count.speaker, count.count) })
    }
}
