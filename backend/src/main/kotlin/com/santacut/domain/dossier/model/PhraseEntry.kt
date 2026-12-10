package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDateTime
import kotlin.math.ln

/**
 * 입버릇 허용 어휘 하나(phrases.json). 이 목록에 있는 말만 화면과 저장에 쓴다.
 *
 * @property baselinePer100 보통 사람의 본인 메시지 100개당 예상 사용 횟수. 특이도의 기준이다.
 * @property category 말의 분류. 장부 메모를 고를 때 쓴다.
 * @property wholeWord 참이면 표면형 길이와 상관없이 낱말 경계에서만 센다('조지자'처럼 긴 낱말 속에 들어가 뜻이 바뀌는 말).
 *   자모 버릇('ㄱㄱ', 'ㅇㅋ', 'ㄱ?', 'ㅇㅋㅇㅋ')은 거짓으로 두어 말풍선 안에 나온 자리를 모두 센다(이슈 #217: '롤ㄱ?', 'ㄱㄱ?'의 ㄱ?를 빼서 22번이 10번으로 나왔다).
 *   두 글자 이상 표면형은 겹치지 않게 앞에서부터 센다. 그래서 'ㅇㅋㅇㅋ'는 ㅇㅋ 2번이고, 따로 둔 ㅇㅋㅇㅋ 버릇으로도 1번 센다. 'ㄱㄱ?'는 ㄱㄱ 1번, ㄱ? 1번이다.
 */
data class PhraseEntry(
    val key: String,
    val display: String,
    val forms: TextForms,
    @JsonProperty("baseline_per_100") val baselinePer100: Double,
    val category: String,
    @JsonProperty("whole_word") val wholeWord: Boolean = false,
) {
    /** 본인 메시지 본문 [text]에서 이 말을 쓴 횟수. [wholeWord]면 앞뒤에 글자·숫자가 붙지 않은 자리만 센다('ㄱㄱ?' 속 'ㄱ?'는 세지 않는다). */
    fun countIn(text: String): Int = forms.countIn(text, wholeWord)

    /** [countIn]을 표면형마다 나눈 횟수. 순서는 [forms] 순서다. */
    fun countsIn(text: String): IntArray = forms.countsIn(text, wholeWord)

    /** 규칙에 맞지 않는 곳의 설명. 맞으면 빈 목록이다. */
    fun violations(): List<String> = listOfNotNull(
        "phrases.$key: key는 영소문자, 숫자, 밑줄만 쓴다".takeUnless { KEY.matches(key) },
        "phrases.$key: display가 비었다".takeIf { display.isBlank() },
        "phrases.$key: forms가 비었거나 빈 표면형이 있다".takeIf { forms.isMalformed() },
        "phrases.$key: baseline_per_100은 0 이상이다".takeIf { baselinePer100 < 0 },
        "phrases.$key: 모르는 category $category".takeUnless { category in CATEGORIES },
    )

    /** 본인 메시지 [messageCount]개에서 [count]번 쓴 이 말의 특이도. 0.5를 더해 드물게 쓴 말이 튀지 않게 한다. */
    fun specificity(count: Int, messageCount: Int): Double =
        ln((count * PER_HUNDRED / messageCount + SMOOTHING) / (baselinePer100 + SMOOTHING))

    /**
     * [count]번 쓴 이 말의 저장 값. 표면형마다의 횟수 [formCounts]를 주면 가장 많이 친 표면형(같으면 앞 표면형)과 그 횟수를 함께 담는다.
     * 표면형마다 처음 쓴 때 [formFirsts]를 주면 그 표면형을 처음 쓴 때(표면형을 못 고르면 가장 이른 때)도 담는다(이슈 #226).
     * '고마워' 55번과 '땡큐' 15번을 70번으로 묶어 세도 카드에는 본인이 실제로 친 꼴 '고마워' 55번을 찍으려는 것이다.
     */
    fun tally(count: Int, formCounts: IntArray? = null, formFirsts: List<LocalDateTime?>? = null): PhraseTally {
        val top = formCounts?.indices?.filter { index -> formCounts[index] > 0 }?.maxByOrNull { index -> formCounts[index] }
        val firstAt = top?.let { index -> formFirsts?.getOrNull(index) } ?: formFirsts?.filterNotNull()?.minOrNull()
        return PhraseTally(key, display, category, count, top?.let(forms::get), top?.let { index -> formCounts[index] }, firstAt)
    }

    /**
     * 저장한 표면형 [surface]가 지금 사전 표면형에 있으면 그대로 둔 저장 값. 사전에서 빠진 꼴이면 표면형을 비워 대표 표기로 돌아간다.
     * 처음 쓴 때 [firstAt]은 표면형을 그대로 둘 때(표면형 없이 저장한 값이면 늘)만 남긴다.
     */
    fun tally(count: Int, surface: String?, surfaceCount: Int?, firstAt: LocalDateTime? = null): PhraseTally {
        val kept = surface?.takeIf { form -> form in forms.toList() }
        return PhraseTally(key, display, category, count, kept, surfaceCount?.takeIf { kept != null }, firstAt?.takeIf { kept != null || surface == null })
    }

    companion object {
        private val KEY = Regex("[a-z0-9_]+")
        private const val PER_HUNDRED = 100.0
        private const val SMOOTHING = 0.5
        val CATEGORIES = setOf("reaction", "agree", "filler", "slang", "emotion", "polite", "laugh_word", "question", "meme")
    }
}
