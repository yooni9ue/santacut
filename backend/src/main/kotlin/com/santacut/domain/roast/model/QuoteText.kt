package com.santacut.domain.roast.model

/**
 * 근거 카드 말풍선에 싣는 본인 말 표시. 서버가 원문에서 만든다.
 * 링크·전화번호·계좌번호처럼 보이는 숫자열을 지우고, 사람 이름과 사는 곳 이름을 ○○로 가린 뒤 [MAX_LENGTH]자에서 자르고 …을 붙인다.
 * 장문 보고서 인용은 원문을 다 보여 주려고 같은 규칙으로 [REPORT_MAX_LENGTH]자까지 남긴다(이슈 #231).
 */
object QuoteText {
    /** 말풍선 글자 수 상한(…포함, 코드 포인트). */
    const val MAX_LENGTH = 20

    /** 장문 보고서 인용 글자 수 상한(…포함, 코드 포인트). 카톡 한 말풍선은 대개 이 안에 든다. */
    const val REPORT_MAX_LENGTH = 80

    /** 가린 이름 자리 표시. */
    const val NAME_MASK = "○○"

    private const val ELLIPSIS = "…"
    private const val SPACE = " "
    private val LINK = Regex("(?i)(?:https?://|www\\.)\\S+")
    private val PHONE = Regex("\\d{2,4}[-. ]?\\d{3,4}[-. ]?\\d{4}")
    private val ACCOUNT = Regex("\\d[\\d-]{8,}\\d")
    private val SPACES = Regex("\\s+")
    private val NON_SYLLABLE = Regex("[^가-힣]")

    /** 근거 말풍선으로 쓰려면 필요한 한글 음절 수. ㅇㅇ·ㅋㅋ·ㄴㄴ 같은 자모 반응이나 넹·응 같은 단답은 버릇을 보여 주지 못한다. */
    const val MIN_SYLLABLES = 4

    /** 말풍선 표시 [text]가 근거로 쓸 만한지. 가린 이름(○○)과 자모·기호를 빼고 한글 음절이 [MIN_SYLLABLES]개 이상이어야 한다. */
    fun isSubstantial(text: String): Boolean = NON_SYLLABLE.replace(text, "").length >= MIN_SYLLABLES

    /** 짧은 말풍선 칩 카드에 띄울 수 있는 짧은 줄인지(13차). 한글 음절이 하나 이상이고 띄어쓰기를 뺀 글자가 [MIN_SHORT_LENGTH]자 이상이다('3번', '가지마'). */
    fun isShowable(text: String): Boolean = NON_SYLLABLE.replace(text, "").isNotEmpty() && SPACES.replace(text, "").length >= MIN_SHORT_LENGTH

    private const val MIN_SHORT_LENGTH = 2

    /**
     * 말풍선 표시 [text]에서 이름을 가렸는지([NAME_MASK]가 있는지). 응답의 가림 표시(보고서 인용 `masked`, 근거 카드 `quote_masked`)에 쓴다.
     * 저장한 글만으로 알 수 있어 옛 결과에도 맞다. 본인이 ○○를 직접 친 말풍선만 가리지 않았는데도 참이 된다.
     */
    fun isMasked(text: String): Boolean = NAME_MASK in text

    /**
     * 원문 [original]을 말풍선 표시로 바꾼다. [names]는 ○○로 가릴 이름 패턴이고 없으면 null이다. [maxLength]자를 넘으면 자른다(근거 카드 [MAX_LENGTH], 보고서 인용 [REPORT_MAX_LENGTH]).
     * 지우고 나서 비면 빈 문자열이다.
     */
    fun render(original: String, names: MaskPattern?, maxLength: Int = MAX_LENGTH): String {
        val stripped = PHONE.replace(ACCOUNT.replace(LINK.replace(original, ""), ""), "")
        val masked = names?.maskIn(stripped, mutableListOf()) ?: stripped
        return truncated(SPACES.replace(masked, SPACE).trim(), maxLength)
    }

    private fun truncated(text: String, maxLength: Int): String {
        if (text.codePointCount(0, text.length) <= maxLength) return text
        return text.substring(0, text.offsetByCodePoints(0, maxLength - ELLIPSIS.length)).trimEnd() + ELLIPSIS
    }
}
