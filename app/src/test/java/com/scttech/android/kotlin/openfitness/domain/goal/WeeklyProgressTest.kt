package com.scttech.android.kotlin.openfitness.domain.goal

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyProgressTest {

    // Thursday 3 Dec 2026; that week runs Mon 30 Nov to Sun 6 Dec.
    private val thursday = LocalDate(2026, 12, 3)

    private fun d(month: Int, day: Int, year: Int = 2026) = LocalDate(year, month, day)

    @Test
    fun countsSessionsNotDaysThisWeek() {
        val progress = WeeklyProgress.from(listOf(d(11, 30), d(11, 30), d(12, 2), d(11, 29)), goal = 4, today = thursday)
        assertEquals(d(11, 30), progress.weekStart)
        assertEquals(3, progress.sessionsThisWeek)
        assertEquals(1, progress.sessionsToGo)
        assertEquals(4, progress.daysLeft)
        assertFalse(progress.isGoalMet)
    }

    @Test
    fun unfinishedWeekDoesNotBreakGoalStreak() {
        val dates = listOf(
            d(11, 16), d(11, 18), // week of 16 Nov: 2, met
            d(11, 23), d(11, 25), // week of 23 Nov: 2, met
            d(12, 1), // this week: 1 so far
        )
        val progress = WeeklyProgress.from(dates, goal = 2, today = thursday)
        assertEquals(2, progress.goalWeekStreak)
    }

    @Test
    fun metWeekExtendsGoalStreakAndMissedWeekEndsIt() {
        val dates = listOf(
            d(11, 9), d(11, 10), // met, but the next week breaks the run
            d(11, 17), // week of 16 Nov: missed
            d(11, 24), d(11, 26), // met
            d(11, 30), d(12, 2), // this week: met
        )
        val progress = WeeklyProgress.from(dates, goal = 2, today = thursday)
        assertTrue(progress.isGoalMet)
        assertEquals(2, progress.goalWeekStreak)
    }

    @Test
    fun noGoalMeansNoGoalStreakAndNeverBehind() {
        val progress = WeeklyProgress.from(listOf(d(11, 24)), goal = null, today = d(12, 6))
        assertEquals(0, progress.goalWeekStreak)
        assertFalse(progress.isBehind)
    }

    @Test
    fun dayStreakEndsTodayOrYesterday() {
        val trainedToday = WeeklyProgress.from(listOf(d(12, 1), d(12, 2), d(12, 3)), goal = null, today = thursday)
        assertEquals(3, trainedToday.dayStreak)
        val notYetToday = WeeklyProgress.from(listOf(d(12, 1), d(12, 2)), goal = null, today = thursday)
        assertEquals(2, notYetToday.dayStreak)
        val gap = WeeklyProgress.from(listOf(d(11, 30), d(12, 1)), goal = null, today = thursday)
        assertEquals(0, gap.dayStreak)
    }

    @Test
    fun behindOnceAtMostOneDayIsSpare() {
        // Goal 3, none done: Thursday leaves 4 days, so one to spare.
        assertTrue(WeeklyProgress.from(emptyList(), goal = 3, today = thursday).isBehind)
        // Wednesday leaves 5 days: two to spare.
        assertFalse(WeeklyProgress.from(emptyList(), goal = 3, today = d(12, 2)).isBehind)
        // Goal already met is never behind.
        assertFalse(WeeklyProgress.from(listOf(d(12, 1)), goal = 1, today = d(12, 6)).isBehind)
    }

    @Test
    fun sundayIsTheLastDay() {
        val progress = WeeklyProgress.from(emptyList(), goal = 1, today = d(12, 6))
        assertEquals(1, progress.daysLeft)
        assertTrue(progress.isBehind)
    }

    @Test
    fun futureSessionsAreIgnored() {
        val progress = WeeklyProgress.from(listOf(d(12, 5)), goal = 1, today = thursday)
        assertEquals(0, progress.sessionsThisWeek)
    }
}
