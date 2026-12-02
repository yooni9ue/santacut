package com.santacut.domain.roast.model

/**
 * 말풍선·앞뒤 창의 헷갈리는 짧은 말과 그 풀이 하나(roast/rules.json의 glosses, 작가 프롬프트 21판).
 * 15차 심사에서 작가가 오라는 뜻의 문장 끝 '와'를 감탄사로 읽고, '마음만 받을게'를 '다 받겠다'로 뒤집었다. 서버가 그런 말을 찾아 풀이를 작가·편집 입력에 함께 싣는다.
 *
 * @property pattern 찾을 정규식(가리기 전 메시지 본문에 맞춘다)
 * @property note 작가에게 보이는 풀이. 대화 낱말 대신 찾은 짧은 말만 담는다.
 */
data class GlossRule(val pattern: String, val note: String) {
    /** 카탈로그를 읽을 때 바로 컴파일한다. 깨진 정규식이면 앱이 뜰 때 실패한다(첫 작가 호출 때 터지지 않게 한다). */
    private val regex: Regex = Regex(pattern)

    /** [text]에 이 말이 있으면 풀이, 없으면 null이다. */
    fun noteFor(text: String): String? = note.takeIf { regex.containsMatchIn(text) }
}
