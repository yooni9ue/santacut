package com.santacut.domain.roast.model

/**
 * 장문 보고서 인용 하나. [text]는 작가가 고른 줄 번호로 서버가 채운 본인 말풍선 표시(이름 가림, 근거 카드와 같은 [LineQuotes] 규칙으로 [QuoteText.REPORT_MAX_LENGTH]자까지)다.
 * 작가가 쓴 글이 아니다. 화자·보낸 시각은 이슈 #231(2026-12-11)부터 싣고, 그 전에 저장한 보고서는 null로 읽는다.
 *
 * @property note 인용 아래 짧은 설명(작가 글, 없으면 null)
 * @property speaker 말한 사람. 보고서 인용은 본인 줄만 고르므로 늘 [SELF_SPEAKER]다. 참여자 이름은 저장하지 않는다(개인정보 설계).
 * @property sentAt 그 줄을 보낸 한국 시각(`yyyy-MM-dd HH:mm`). 모르면 null이다.
 */
data class RoastReportQuote(val text: String, val note: String? = null, val speaker: String? = null, val sentAt: String? = null) {
    companion object {
        /** 본인 줄 인용의 화자 표시. */
        const val SELF_SPEAKER = "본인"
    }
}
