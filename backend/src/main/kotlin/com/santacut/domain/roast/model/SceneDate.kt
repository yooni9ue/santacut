package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonValue

/**
 * 장면 말풍선(가운데 줄과 앞뒤 창)에 나온 날짜 표현 하나와 그 말을 한 사람(이슈 #226). 작가 입력 scene_facts의 mentioned_dates에 `19일 점심 이후 (상대)`처럼 싣는다.
 * 운영 보고서가 상대가 '19일 점심 이후 가능', 본인이 '18일 당일치기'를 말한 장면을 날짜 없이 '일정과 장소를 대신 정해 달라고 요청했어요'로 뭉갰다.
 * 표현은 정해진 꼴(`N일`, `N월 N일`, 요일과 그 뒤의 때 말)만 뽑아 이름이나 다른 본문은 담지 않는다.
 *
 * @property phrase 날짜 표현(`19일 점심 이후`, `금요일`)
 * @property self 본인이 한 말이면 참, 다른 사람 말이면 거짓
 */
data class SceneDate(val phrase: String, val self: Boolean) {
    /** 작가 입력 꼴 `19일 점심 이후 (상대)`. */
    @JsonValue
    fun label(): String = "$phrase (${if (self) SELF else PARTNER})"

    /** 이 표현의 날(일). 요일 표현이면 null이다. */
    fun day(): Int? = DAY.find(phrase)?.groupValues?.get(1)?.toIntOrNull()

    /** 문장 [sentence]가 이 날짜를 적었는지. 날 표현은 같은 `N일`이, 요일 표현은 같은 요일이 있어야 한다. */
    fun isWrittenIn(sentence: String): Boolean {
        val day = day() ?: return WEEKDAY.find(phrase)?.value?.let(sentence::contains) == true
        return day in daysIn(sentence)
    }

    companion object {
        private const val SELF = "본인"
        private const val PARTNER = "상대"

        /** 한 장면에서 싣는 날짜 표현 수 상한(입력 토큰 상한). */
        const val MAX_PER_SCENE = 6

        /**
         * 작가에게 주는 장면 날짜 규칙. scene_facts에 mentioned_dates가 있을 때만 싣는다. 숫자를 넣지 않는다(서버 사실 숫자 근거가 되지 않게).
         */
        const val RULE = "scene_facts의 mentioned_dates는 그 장면 말풍선에 나온 날짜 표현과 말한 사람(본인·상대)이다. 그 장면의 일정·약속·날짜 이야기를 쓰면 " +
            "mentioned_dates의 날짜를 하나 이상 말한 사람과 함께 그대로 쓴다('상대는 ○일 점심 이후 가능, 본인은 ○일 당일치기 제안'). 날짜를 빼고 '일정을 정해 달라고 했다'처럼 뭉개지 않는다. " +
            "mentioned_dates·말풍선 시각·서버 사실에 없는 날짜는 쓰지 않는다. 이 규칙에 어긋난 문장은 서버가 뺀다."

        /**
         * 작가에게 주는 일정 장면 규칙(이슈 #232). 날짜를 말한 일정 장면 줄(schedule_scenes)이 있을 때만 싣는다. 숫자를 넣지 않는다(서버 사실 숫자 근거가 되지 않게).
         * 운영 보고서가 칩 후보 장면만 골라 11월 23일 일정 장면을 아예 싣지 않았다.
         */
        const val SCHEDULE_RULE = "schedule_scenes는 날짜를 말하며 일정을 맞춘 장면의 본인 줄 번호다(앞일수록 날짜를 주고받은 장면이다). " +
            "scenes 절 인용 가운데 하나는 이 줄 가운데 하나로 고르고, 그 문단은 scene_facts의 at으로 그날(○월 ○일)을 밝히고 mentioned_dates의 날짜를 말한 사람과 함께 쓴다" +
            "('상대는 ○일 점심 이후 가능하다고 했고 본인은 ○일 당일치기를 제안했어요'). 문단의 line_ids에도 그 줄 번호를 넣는다."

        /** 때를 덧붙이는 말(점심 이후, 당일치기 등). 날짜 표현에 함께 담는다. */
        private const val TIME_OF_DAY = "(?:\\s*(?:점심|저녁|아침|오전|오후|밤|새벽|당일치기|당일)(?:\\s*(?:이후|이전|부터|까지|쯤|전|후))?)?"

        /** 날로 읽지 않는 뒷말(3일 연속, 2일간, 1일차, 며칠째 등). */
        private const val NOT_A_DATE = "(?!\\s*(?:연속|동안|내내|만에)|간|째|차|치|정|요일)"

        private val PHRASE = Regex("(?<!\\d)(?:\\d{1,2}월\\s*)?\\d{1,2}일$NOT_A_DATE$TIME_OF_DAY|(?:(?:이번|다음|저번)\\s*주\\s*|담주\\s*)?[월화수목금토일]요일$TIME_OF_DAY")
        private val DAY = Regex("(?<!\\d)(\\d{1,2})일$NOT_A_DATE")
        private val WEEKDAY = Regex("[월화수목금토일]요일")

        /** 말풍선 본문 [text]에 나온 날짜 표현. [self]는 말한 사람이 본인인지다. */
        fun allIn(text: String, self: Boolean): List<SceneDate> =
            PHRASE.findAll(text).map { match -> SceneDate(match.value.trim().replace(SPACES, " "), self) }.toList()

        /** 문장 [sentence]에 `N일`로 적힌 날(일). `3일 연속`, `2일간`처럼 날이 아닌 말은 뺀다. */
        fun daysIn(sentence: String): Set<Int> = DAY.findAll(sentence).mapNotNull { match -> match.groupValues[1].toIntOrNull() }.toSet()

        private val SPACES = Regex("\\s+")
    }
}
