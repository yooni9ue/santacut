package com.santacut.domain.analysis.model

import java.time.Instant

/**
 * 원본 파일에서 읽은 메시지 하나. [speaker]는 참여자 이름이므로 응답, 로그, 예외에 넣지 않는다.
 *
 * @property asked 물음표(? 또는 ？)가 본문 어디든 하나라도 있었는지. 본문은 [AnalysisEvent.MAX_TEXT_LENGTH]자까지만 모으므로, 자른 뒤쪽이나
 *   이어진 시스템 꼴 줄에만 있던 물음표도 여기 남긴다(이슈 #226: 기준 셈은 여러 줄 본문 전체에서 물음표를 찾는다).
 */
data class ChatMessage(
    val speaker: String,
    val occurredAt: Instant,
    val text: String,
    val asked: Boolean = ScoringMessage.asks(text),
) {
    /**
     * 메시지 줄 다음에 이어진 줄을 본문 새 줄로 붙인다. 이벤트로 바꿀 때 [AnalysisEvent.MAX_TEXT_LENGTH]자에서 자르므로
     * 본문도 그 길이까지만 모은다. 이어진 줄이 수만 개여도 한 번 붙일 때 복사하는 길이가 이 상한을 넘지 않는다. 물음표는 자른 뒤쪽까지 본다([asked]).
     */
    fun continuedWith(line: String): ChatMessage {
        if (text.length >= AnalysisEvent.MAX_TEXT_LENGTH) return withQuestionFrom(line)
        val joined = StringBuilder(text).append(LINE_BREAK).append(line, 0, minOf(line.length, AnalysisEvent.MAX_TEXT_LENGTH))
        return copy(text = joined.take(AnalysisEvent.MAX_TEXT_LENGTH).toString(), asked = asked || ScoringMessage.asks(line))
    }

    /** 본문에 붙이지 않는 줄(시스템 꼴 줄, 상한을 넘은 줄) [line]에 물음표가 있으면 [asked]만 켠다. */
    fun withQuestionFrom(line: String): ChatMessage = if (asked || !ScoringMessage.asks(line)) this else copy(asked = true)

    /** 메시지 뒤에 이어진 빈 줄(날짜 구분선 앞 빈 줄, 파일 끝 줄바꿈)을 뗀다. */
    fun withoutTrailingBlankLines(): ChatMessage = copy(text = text.trimEnd())

    fun isWrittenBy(self: SpeakerName): Boolean = self.matches(speaker)

    /**
     * 분석 이벤트로 바꾼다. 너무 긴 본문은 [AnalysisEvent.MAX_TEXT_LENGTH]자로 자른다. [partner]는 상대 화자 표시, 본인이면 null이다.
     * 남긴 본문에는 없지만 원래 본문에 물음표가 있었으면 [AnalysisEvent.hiddenQuestion]을 켠다.
     */
    fun toEvent(partner: String?): AnalysisEvent {
        val kept = text.take(AnalysisEvent.MAX_TEXT_LENGTH)
        return AnalysisEvent(occurredAt, kept, partner, true.takeIf { asked && !ScoringMessage.asks(kept) })
    }

    companion object {
        private const val LINE_BREAK = "\n"
    }
}
