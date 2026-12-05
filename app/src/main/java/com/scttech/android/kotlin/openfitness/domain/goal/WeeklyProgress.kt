package com.scttech.android.kotlin.openfitness.domain.goal

import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/**
 * Where a profile stands this week against its weekly session goal, and its current streaks.
 * Weeks run Monday to Sunday. A session is any completed workout or program session.
 */
data class WeeklyProgress(
    val weekStart: LocalDate,
    val sessionsThisWeek: Int,
    /** Sessions per week to aim for, or null when the profile has no goal. */
    val goal: Int?,
    /** Days left in this week, today included (Monday 7, Sunday 1). */
    val daysLeft: Int,
    /**
     * Consecutive weeks that met the goal, ending with this week once it is met, otherwise with
     * last week: an unfinished week does not break the streak. Zero without a goal.
     */
    val goalWeekStreak: Int,
    /** Consecutive days with a session, ending today, or yesterday if nothing is logged today yet. */
    val dayStreak: Int,
) {
    val sessionsToGo: Int get() = goal?.let { (it - sessionsThisWeek).coerceAtLeast(0) } ?: 0
    val isGoalMet: Boolean get() = goal != null && sessionsThisWeek >= goal

    /**
     * True when the goal is still open and needs a session on nearly every remaining day: at most
     * one day to spare. This is when the app reminds the profile.
     */
    val isBehind: Boolean get() = sessionsToGo > 0 && sessionsToGo >= daysLeft - 1

    companion object {
        fun from(
            sessionDates: List<LocalDate>,
            goal: Int?,
            today: LocalDate,
        ): WeeklyProgress {
            val weekStart = weekStartOf(today)
            val countsByWeek = sessionDates.filter { it <= today }.groupingBy(::weekStartOf).eachCount()
            val thisWeek = countsByWeek[weekStart] ?: 0

            val goalWeekStreak = if (goal == null) 0 else {
                var week = if (thisWeek >= goal) weekStart else weekStart.minus(7, DateTimeUnit.DAY)
                var streak = 0
                while ((countsByWeek[week] ?: 0) >= goal) {
                    streak++
                    week = week.minus(7, DateTimeUnit.DAY)
                }
                streak
            }

            val activeDays = sessionDates.toSet()
            var day = if (today in activeDays) today else today.minus(1, DateTimeUnit.DAY)
            var dayStreak = 0
            while (day in activeDays) {
                dayStreak++
                day = day.minus(1, DateTimeUnit.DAY)
            }

            return WeeklyProgress(
                weekStart = weekStart,
                sessionsThisWeek = thisWeek,
                goal = goal,
                daysLeft = 7 - today.dayOfWeek.ordinal,
                goalWeekStreak = goalWeekStreak,
                dayStreak = dayStreak,
            )
        }

        /** The local dates of every completed workout and program session. */
        fun sessionDates(
            workoutSessions: List<WorkoutSession>,
            programSessions: List<ProgramSession>,
            timeZone: TimeZone,
        ): List<LocalDate> =
            workoutSessions.filter { it.isCompleted }.map { it.startedAt.toLocalDateTime(timeZone).date } +
                programSessions.filter { it.isCompleted }.map { it.startedAt.toLocalDateTime(timeZone).date }

        fun weekStartOf(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.ordinal, DateTimeUnit.DAY)
    }
}
