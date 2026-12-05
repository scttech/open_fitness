package com.scttech.android.kotlin.openfitness.domain.widget

import com.scttech.android.kotlin.openfitness.domain.goal.WeeklyProgress
import com.scttech.android.kotlin.openfitness.domain.model.CalendarItem
import com.scttech.android.kotlin.openfitness.domain.schedule.ScheduleInputs
import com.scttech.android.kotlin.openfitness.domain.schedule.ScheduleProjector
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** What the home-screen widget shows for the active profile. */
data class TodaySummary(
    val profileId: Long,
    val profileName: String,
    val today: LocalDate,
    /** Today's calendar, timed items first in time order, then untimed ones. */
    val items: List<CalendarItem>,
    /** This week's sessions, the profile's weekly goal and its streaks. */
    val weeklyProgress: WeeklyProgress,
) {
    /** Completed workout and program sessions since Monday, today included. */
    val sessionsThisWeek: Int get() = weeklyProgress.sessionsThisWeek

    /** The footer line: progress toward the weekly goal, or just the count without one. */
    val weekLine: String
        get() {
            val count = sessionsThisWeek
            val goal = weeklyProgress.goal
            return when {
                goal == null -> "$count ${if (count == 1) "session" else "sessions"} this week"
                weeklyProgress.isGoalMet -> "$count of $goal this week · goal met"
                else -> "$count of $goal this week"
            }
        }

    companion object {
        fun from(
            profileId: Long,
            profileName: String,
            inputs: ScheduleInputs,
            today: LocalDate,
            timeZone: TimeZone = TimeZone.currentSystemDefault(),
            weeklyGoal: Int? = null,
        ): TodaySummary = TodaySummary(
            profileId = profileId,
            profileName = profileName,
            today = today,
            items = ScheduleProjector.project(inputs, today, today, today, timeZone)
                .sortedWith(compareBy(nullsLast()) { it.startMinutes }),
            weeklyProgress = WeeklyProgress.from(
                WeeklyProgress.sessionDates(inputs.workoutSessions, inputs.programSessions, timeZone),
                weeklyGoal,
                today,
            ),
        )
    }
}
