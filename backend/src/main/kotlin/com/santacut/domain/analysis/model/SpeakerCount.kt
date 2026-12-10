package com.santacut.domain.analysis.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 분석 기간 안 한 사람의 메시지 수. 이름은 담지 않고 화자 표시만 담는다.
 *
 * @property speaker 화자 표시. 본인은 [SELF], 다른 참여자는 이벤트의 화자 표시(`상대`, 여럿이면 파일에 처음 나온 순서의 `상대1`, `상대2`)다.
 * @property count 그 사람이 보낸 메시지 수(사진·이모티콘 같은 자리표시 포함, [AnalysisScope]의 메시지 수 정의와 같다)
 */
data class SpeakerCount(
    @JsonProperty("speaker") val speaker: String,
    @JsonProperty("count") val count: Int,
) {
    companion object {
        /** 본인 화자 표시. */
        const val SELF = "본인"
    }
}
