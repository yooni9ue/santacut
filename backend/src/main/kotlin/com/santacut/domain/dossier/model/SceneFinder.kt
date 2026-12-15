package com.santacut.domain.dossier.model

import com.santacut.domain.analysis.model.ScoringMessage
import com.santacut.domain.roast.model.QuoteText
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 방 말풍선이 가장 많은 날(하루 경계 05:00, 같으면 앞선 날)을 찾아 그날 실제로 이어진 대화 몇 줄을 남긴다.
 * 하루치 말풍선만 들고 있다가 날이 바뀌면 그날이 지금까지 가장 많은 날일 때만 줄을 고르고 버린다.
 * 줄은 자리표시 없이 바로 이어진 말풍선 [SceneTally.MAX_LINES]줄까지이고, 본인과 다른 사람이 함께 있는 첫 묶음을 먼저 고른다(없으면 이어진 첫 묶음).
 * 링크·전화번호·계좌번호는 여기서 지우고 이름은 저장 전에 가린다([JudgmentStats.maskedWith]).
 */
class SceneFinder {
    private var day: LocalDate? = null
    private val today = ArrayList<ScoringMessage>()
    private var best: LocalDate? = null
    private var bestCount = 0
    private var bestLines: List<ScoringMessage> = emptyList()

    fun add(message: ScoringMessage) {
        val date = DossierCalendar.dayOf(message)
        if (date != day) close()
        day = date
        today += message
    }

    /** 가장 많은 날의 장면. 화자 표시는 [labelOf]로 바꾼다. 이어진 줄이 [SceneTally.MIN_LINES]줄보다 적으면 null이다. */
    fun scene(labelOf: (String) -> String): SceneTally? {
        close()
        val date = best ?: return null
        val lines = bestLines.map { message -> SceneTallyLine(labelOf(message.speaker), QuoteText.render(message.text, null, QuoteText.REPORT_MAX_LENGTH), message.localTime.format(SENT_AT)) }
            .filter { line -> line.text.isNotBlank() }
        return if (lines.size < SceneTally.MIN_LINES) null else SceneTally(date.toString(), bestCount, lines)
    }

    private fun close() {
        val date = day ?: return
        if (today.size > bestCount) {
            best = date
            bestCount = today.size
            bestLines = linesOf(today)
        }
        today.clear()
        day = null
    }

    private fun linesOf(messages: List<ScoringMessage>): List<ScoringMessage> {
        val runs = messages.indices.map { start -> messages.subList(start, minOf(start + SceneTally.MAX_LINES, messages.size)).takeWhile { message -> !message.isPlaceholder() } }
            .filter { run -> run.size >= SceneTally.MIN_LINES }
        return runs.firstOrNull { run -> run.any(ScoringMessage::isSelf) && run.map(ScoringMessage::speaker).distinct().size > 1 } ?: runs.firstOrNull().orEmpty()
    }

    companion object {
        private val SENT_AT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}
