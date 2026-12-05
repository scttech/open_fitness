package com.scttech.android.kotlin.openfitness.domain.widget

import com.scttech.android.kotlin.openfitness.domain.model.CalendarItem
import com.scttech.android.kotlin.openfitness.domain.schedule.ScheduleInputs
import com.scttech.android.kotlin.openfitness.domain.schedule.ScheduleProjector
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/** What the home-screen widget shows for the active profile. */
data class TodaySummary(
    val profileId: Long,
    val profileName: String,
    val today: LocalDate,
    /** Today's calendar, timed items first in time order, then untimed ones. */
    val items: List<CalendarItem>,
    /** Completed workout and program sessions since Monday, today included. */
    val sessionsThisWeek: Int,
) {
    companion object {
        fun from(
            profileId: Long,
            profileName: String,
            inputs: ScheduleInputs,
            today: LocalDate,
            timeZone: TimeZone = TimeZone.currentSystemDefault(),
        ): TodaySummary {
            val monday = today.minus(today.dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal, DateTimeUnit.DAY)
            fun inWeek(date: LocalDate) = date in monday..today
            val sessions = inputs.workoutSessions.filter { it.isCompleted }.map { it.startedAt.toLocalDateTime(timeZone).date } +
                inputs.programSessions.filter { it.isCompleted }.map { it.startedAt.toLocalDateTime(timeZone).date }
            return TodaySummary(
                profileId = profileId,
                profileName = profileName,
                today = today,
                items = ScheduleProjector.project(inputs, today, today, today, timeZone)
                    .sortedWith(compareBy(nullsLast()) { it.startMinutes }),
                sessionsThisWeek = sessions.count(::inWeek),
            )
        }
    }
}
