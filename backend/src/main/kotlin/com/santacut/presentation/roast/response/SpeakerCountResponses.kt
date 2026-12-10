package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.application.roast.result.RecapSpeakerCountResults

/** 분석 기간 안 화자별 메시지 수. 본인이 맨 앞이다. JSON에서는 배열 하나로 나간다. */
class SpeakerCountResponses(@field:JsonValue private val values: List<SpeakerCountResponse>) {
    companion object {
        fun from(counts: RecapSpeakerCountResults): SpeakerCountResponses =
            SpeakerCountResponses(counts.values.map { count -> SpeakerCountResponse(count.speaker, count.count) })
    }
}
