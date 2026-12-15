package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.roast.model.MaskPattern
import com.santacut.domain.roast.model.QuoteText

/**
 * 올해의 장면: 방 말풍선이 가장 많았던 날(하루 경계 05:00, 같으면 앞선 날)과 그날 실제로 이어진 대화 몇 줄.
 *
 * @property date 그날(`yyyy-MM-dd`)
 * @property messageCount 그날 방 말풍선 수(본인 포함, 자리표시 포함)
 * @property lines 그날 이어진 말풍선 [MIN_LINES]~[MAX_LINES]줄(자리표시 없이 바로 이어진 줄만)
 */
data class SceneTally(
    val date: String,
    @JsonProperty("message_count") val messageCount: Int,
    val lines: List<SceneTallyLine>,
) {
    /** 줄 글에서 참여자 이름 [names]를 ○○로 가린 장면. 가리고 나서 빈 줄은 뺀다. 줄이 [MIN_LINES]줄보다 적어지면 null이다. */
    fun maskedWith(names: MaskPattern?): SceneTally? {
        val masked = lines.map { line -> line.copy(text = QuoteText.render(line.text, names, QuoteText.REPORT_MAX_LENGTH)) }.filter { line -> line.text.isNotBlank() }
        return if (masked.size < MIN_LINES) null else copy(lines = masked)
    }

    companion object {
        const val MIN_LINES = 3
        const val MAX_LINES = 5
    }
}
