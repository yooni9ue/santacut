package com.santacut.domain.dossier.model

import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals

/** 최장 연속 일수와 가장 많이 보낸 날. 날짜는 조서 하루 경계로 이미 센 값이다. */
class DayCountsTest {
    @Test
    fun `메시지가 없으면 최장 연속 일수는 0이다`() {
        assertEquals(0, DayCounts().longestStreak())
    }

    @Test
    fun `하루만 보냈으면 1일이다`() {
        assertEquals(1, countsOf(day(3, 2)).longestStreak())
    }

    @Test
    fun `같은 날 여러 번 보내도 하루로 센다`() {
        assertEquals(2, countsOf(day(3, 2), day(3, 2), day(3, 2), day(3, 3)).longestStreak())
    }

    @Test
    fun `하루라도 비면 연속이 끊기고 가장 긴 구간을 고른다`() {
        val counts = countsOf(day(3, 1), day(3, 2), day(3, 4), day(3, 5), day(3, 6), day(3, 8))

        assertEquals(3, counts.longestStreak())
    }

    @Test
    fun `넣은 순서와 상관없이 날짜순으로 이어 본다`() {
        assertEquals(3, countsOf(day(5, 3), day(5, 1), day(5, 2)).longestStreak())
    }

    @Test
    fun `12월 31일과 다음 해 1월 1일은 이어진다`() {
        val counts = countsOf(LocalDate.of(2025, 12, 30), LocalDate.of(2025, 12, 31), LocalDate.of(2026, 1, 1))

        assertEquals(3, counts.longestStreak())
    }

    @Test
    fun `윤년 2월 28일에서 29일, 3월 1일도 이어진다`() {
        val counts = countsOf(LocalDate.of(2028, 2, 28), LocalDate.of(2028, 2, 29), LocalDate.of(2028, 3, 1))

        assertEquals(3, counts.longestStreak())
    }

    @Test
    fun `15차 - 가장 많이 보낸 날이 여럿이면 그 달 메시지가 더 많은 날을 고른다`() {
        val counts = countsOf(*repeated(day(3, 2), 3), *repeated(day(8, 8), 3), day(8, 9))

        assertEquals(BusiestDay(3, 8, 8), counts.busiest())
    }

    @Test
    fun `15차 - 개수도 그 달 메시지도 같으면 늦은 날을 고른다`() {
        val counts = countsOf(*repeated(day(3, 2), 2), *repeated(day(8, 8), 2))

        assertEquals(BusiestDay(2, 8, 8), counts.busiest())
    }

    private fun repeated(day: LocalDate, times: Int): Array<LocalDate> = Array(times) { day }

    private fun countsOf(vararg days: LocalDate): DayCounts = DayCounts().also { counts -> days.forEach(counts::add) }

    private fun day(month: Int, dayOfMonth: Int): LocalDate = LocalDate.of(YEAR, month, dayOfMonth)

    private companion object {
        const val YEAR = 2026
    }

    @Test
    fun `이슈 260 - 최다일은 달과 날을 함께 찍고 날을 세기 전 집계는 달만 찍는다`() {
        assertEquals("3월 17일", BusiestDay(31, 3, 17).dateLabel())
        assertEquals("3월", BusiestDay(31, 3).dateLabel())
    }
}
