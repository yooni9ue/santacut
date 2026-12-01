package com.santacut.domain.roast.model

/**
 * 작가에게 보낸 본인 줄의 말풍선 표시 목록. 상대 줄은 처음부터 들어 있지 않아 작가가 상대 줄 번호를 골라도 찾지 못한다.
 */
class LineQuotes(private val values: List<LineQuote>) {
    /** [lineId]번 본인 줄의 말풍선 표시. 보낸 본인 줄이 아니거나 지우고 나서 빈 줄이면 null이다. */
    fun find(lineId: Int): String? = values.find { quote -> quote.lineId == lineId }?.text?.takeIf(String::isNotBlank)

    /** [lineId]번 본인 줄의 말풍선 표시와 보낸 시각. 보낸 본인 줄이 아니거나 지우고 나서 빈 줄이면 null이다. */
    fun lineOf(lineId: Int): LineQuote? = values.find { quote -> quote.lineId == lineId }?.takeIf { quote -> quote.text.isNotBlank() }

    /** 말풍선 표시 전체. 지어낸 낱말을 볼 때 대화 근거로 쓴다(숫자를 가리지 않은 표시다). */
    fun texts(): List<String> = values.map(LineQuote::text)

    /** 근거로 쓸 만한 말풍선 표시([QuoteText.isSubstantial])가 남은 줄 수. 근거 카드 슬롯 수의 상한이다. */
    fun usableCount(): Int = usableIds().size

    /** 근거로 쓸 만한 말풍선 표시가 남은 줄 번호. 대표 사실 칩을 붙일 줄이 있는지 볼 때 쓴다. */
    fun usableIds(): List<Int> = values.filter { quote -> QuoteText.isSubstantial(quote.text) }.map(LineQuote::lineId)

    /** 근거로 쓰기엔 짧지만 짧은 말풍선 칩 카드에는 띄울 수 있는 줄 번호([QuoteText.isShowable], 13차). */
    fun shortIds(): List<Int> = values.filter { quote -> !QuoteText.isSubstantial(quote.text) && QuoteText.isShowable(quote.text) }.map(LineQuote::lineId)

    /** [text]가 어느 말풍선 표시 안에 띄어쓰기를 빼고 그대로 있는지. 로그에 남길 검증 사유에서 본인 말을 가릴 때 쓴다. */
    fun containsText(text: String): Boolean {
        val bare = text.replace(WHITESPACE, "")
        return bare.isNotEmpty() && values.any { quote -> bare in quote.text.replace(WHITESPACE, "") }
    }

    companion object {
        val EMPTY = LineQuotes(emptyList())
        private val WHITESPACE = Regex("\\s+")
    }
}
