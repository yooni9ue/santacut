package com.santacut.domain.analysis.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/**
 * 분석 기간 안 화자별 메시지 수. 본인이 맨 앞이고, 다른 참여자는 화자 표시 번호 순서(파일에 처음 나온 순서)다.
 * 이벤트 하나가 정확히 한 사람 몫으로 들어가므로 합은 늘 분석 메시지 수([AnalysisScope.analyzedMessageCount])와 같다. JSON에서는 배열 하나로 읽고 쓴다.
 */
class SpeakerCounts @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: List<SpeakerCount>,
) {
    @JsonValue
    fun toList(): List<SpeakerCount> = values.toList()

    /** 모든 사람의 메시지 수 합. */
    fun total(): Int = values.sumOf(SpeakerCount::count)

    companion object {
        /** 이벤트마다의 화자 표시 [speakers](본인은 null)를 센다. */
        fun of(speakers: List<String?>): SpeakerCounts {
            val counts = speakers.groupingBy { speaker -> speaker ?: SpeakerCount.SELF }.eachCount()
            val ordered = counts.keys.sortedWith(compareBy<String> { speaker -> speaker != SpeakerCount.SELF }.thenBy(::partnerNumberOf).thenBy { speaker -> speaker })
            return SpeakerCounts(ordered.map { speaker -> SpeakerCount(speaker, counts.getValue(speaker)) })
        }

        /** `상대3`의 3. 번호 없는 `상대`는 0이다. */
        private fun partnerNumberOf(speaker: String): Int = speaker.dropWhile { character -> !character.isDigit() }.toIntOrNull() ?: 0
    }
}
