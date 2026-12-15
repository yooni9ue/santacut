package com.santacut.domain.dossier.model

import java.time.LocalDate

/**
 * 본인 메시지의 양을 쌓는다. 메시지 수와 활동일은 모든 본인 메시지로, 글자 수는 글 메시지의 코드 포인트(이모지 하나가 한 글자)로 센다.
 * 활동일(출석)은 달력 날짜(한국 시각 자정 경계)로 센다(이슈 #260: 조서 하루 경계 05:00로 세어 새벽 메시지가 전날에 묻혀 54일을 53일로 찍었다).
 * 최다일과 최장 연속 일수는 조서 하루 경계([DossierCalendar])로 센 날짜 그대로다.
 */
class VolumeCounter {
    private var messageCount = 0
    private var charCount = 0
    private var mediaCount = 0
    private val days = DayCounts()
    private val calendarDays = HashSet<LocalDate>()

    /** 조서 하루 경계로 센 날 [day]와 달력 날짜 [calendarDay]에 보낸 본인 메시지 하나를 더한다. */
    fun add(day: LocalDate, calendarDay: LocalDate) {
        messageCount++
        days.add(day)
        calendarDays.add(calendarDay)
    }

    /** 사진·이모티콘 [count]개를 더한다(사진 여러 장을 한 번에 보낸 말풍선은 장 수만큼). */
    fun addMedia(count: Int) {
        mediaCount += count
    }

    /** 자리표시가 아닌 글 메시지 [text]의 글자 수를 더한다. */
    fun addText(text: String) {
        charCount += text.codePointCount(0, text.length)
    }

    fun messageCount(): Int = messageCount

    /** 쌓은 양. [textCount]는 글 메시지 수다. */
    fun stats(textCount: Int): VolumeStats =
        VolumeStats(messageCount, textCount, charCount, calendarDays.size, days.busiest(), days.longestStreak(), mediaCount)
}
