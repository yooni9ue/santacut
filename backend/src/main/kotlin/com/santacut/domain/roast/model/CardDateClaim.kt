package com.santacut.domain.roast.model

import java.time.DateTimeException
import java.time.MonthDay

/**
 * 리캡 카드 문장에 적힌 날짜(`11월 18일`)가 실제로 있던 날인지 보는 규칙(이슈 #260).
 * 운영 덱의 장면 카드가 메시지가 하나도 없던 11월 18·19일을 날짜로 들고 파일에 없는 말을 인용했다.
 * 날짜는 고른 말풍선과 그 앞뒤 창 메시지를 보낸 날([sceneDays])이거나, 근거 글(칩 값, 기록 카드 사실)에 같은 꼴로 적혀 있을 때만 받는다.
 * 대화 안에서 말한 날('18일 당일치기')은 `N월` 없이 쓰는 꼴이라 이 규칙이 보지 않는다.
 */
object CardDateClaim {
    private val MONTH_DAY = Regex("(?<![0-9０-９])(\\d{1,2})월\\s*(\\d{1,2})일(?!\\s*(?:연속|동안|내내|만에)|간|째|차|치)")

    /** [text]에 적힌 `N월 N일` 가운데 [sceneDays]에도 근거 글 [sources]에도 없는 첫 날짜 표기. 모두 받쳐 주면 null이다. */
    fun unsupportedIn(text: String, sceneDays: Set<MonthDay>, sources: List<String>): String? =
        MONTH_DAY.findAll(text).firstOrNull { match ->
            val day = monthDayOf(match.groupValues[1], match.groupValues[2])
            (day == null || day !in sceneDays) && sources.none { source -> MONTH_DAY.findAll(source).any { found -> monthDayOf(found.groupValues[1], found.groupValues[2]) == day && day != null } }
        }?.value

    private fun monthDayOf(month: String, day: String): MonthDay? = try {
        MonthDay.of(month.toInt(), day.toInt())
    } catch (exception: DateTimeException) {
        null
    }
}
