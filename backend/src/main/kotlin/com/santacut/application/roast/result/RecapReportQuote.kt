package com.santacut.application.roast.result

import com.santacut.domain.roast.model.QuoteText
import com.santacut.domain.roast.model.RoastReportQuote

/**
 * 리캡 장문 보고서 인용 블록 하나. 본인 말풍선 표시(이름 가림)를 서버가 채운 것이다.
 *
 * @property text 말풍선 글
 * @property note 인용 아래 짧은 설명. 없으면 null이다.
 * @property masked 이름을 ○○로 가린 인용인지([QuoteText.isMasked]). 화면이 '이름은 가렸어요'를 붙인다.
 * @property speaker 말한 사람(본인 줄만 인용하므로 '본인'). 이 값이 생기기 전 보고서면 null이다.
 * @property sentAt 그 줄을 보낸 한국 시각(`yyyy-MM-dd HH:mm`). 모르거나 이 값이 생기기 전 보고서면 null이다.
 */
data class RecapReportQuote(val text: String, val note: String?, val masked: Boolean, val speaker: String? = null, val sentAt: String? = null) {
    companion object {
        fun from(quote: RoastReportQuote): RecapReportQuote =
            RecapReportQuote(quote.text, quote.note, QuoteText.isMasked(quote.text), quote.speaker, quote.sentAt)
    }
}
