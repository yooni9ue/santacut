package com.santacut.domain.dossier.model

/**
 * 템플릿 슬롯 뒤에 붙이는 조사. `{slot:을}`처럼 어느 쪽 꼴로 적어도 값의 끝소리를 보고 맞는 꼴을 고른다.
 * 으로/로는 받침이 없거나 ㄹ 받침이면 '로'다. 이야/야·이면/면·이고/고는 서술격(올해 너는 '노답'이야~, 37자면 충분)이다.
 * 숫자는 읽는 소리로, 단위가 붙으면 단위 글자(번·자·개)의 받침으로 본다([FinalSound]).
 */
enum class Josa(private val afterFinal: String, private val afterVowel: String) {
    OBJECT("을", "를"),
    SUBJECT("이", "가"),
    TOPIC("은", "는"),
    WITH("과", "와"),
    DIRECTION("으로", "로"),
    COPULA("이야", "야"),
    CONDITION("이면", "면"),
    LISTING("이고", "고"),
    COMPANION("이랑", "랑"),
    ;

    /** [word] 뒤에 붙일 조사. */
    fun after(word: String): String {
        val sound = FinalSound.of(word)
        if (this == DIRECTION && sound == FinalSound.RIEUL) return afterVowel
        return if (sound == FinalSound.NONE) afterVowel else afterFinal
    }

    companion object {
        /** 템플릿에 적힌 조사 꼴. 모르는 꼴이면 null이다. */
        fun of(marker: String): Josa? = when (marker) {
            "을", "를" -> OBJECT
            "이", "가" -> SUBJECT
            "은", "는" -> TOPIC
            "과", "와" -> WITH
            "으로", "로" -> DIRECTION
            "이야", "야" -> COPULA
            "이면", "면" -> CONDITION
            "이고", "고" -> LISTING
            "이랑", "랑" -> COMPANION
            else -> null
        }
    }
}
