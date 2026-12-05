package com.scttech.android.kotlin.openfitness.domain.widget

import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyle
import com.scttech.android.kotlin.openfitness.domain.schedule.ScheduleInputs
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.hours

class TodaySummaryTest {

    private val tz = TimeZone.UTC
    private val thursday = LocalDate(2026, 12, 3)

    private fun at(date: LocalDate) = date.atStartOfDayIn(tz) + 9.hours

    private fun workout(date: LocalDate, completed: Boolean = true) = WorkoutSession(
        profileId = 1, workoutId = 99, workoutName = "w", style = WorkoutStyle.TABATA,
        startedAt = at(date), completedAt = if (completed) at(date) else null,
    )

    private fun event(title: String, startMinutes: Int?, date: LocalDate = thursday) = ScheduledEvent(
        profileId = 1, kind = ScheduledEventKind.WORKOUT, title = title, workoutId = 7, date = date, startMinutes = startMinutes,
    )

    private fun summary(inputs: ScheduleInputs) = TodaySummary.from(1, "Sam", inputs, thursday, tz)

    @Test
    fun weekCountRunsFromMondayThroughTodayAndSkipsUnfinishedSessions() {
        val inputs = ScheduleInputs(
            workoutSessions = listOf(
                workout(LocalDate(2026, 11, 30)), // Monday: counts
                workout(thursday), // today: counts
                workout(LocalDate(2026, 11, 29)), // last Sunday: no
                workout(LocalDate(2026, 12, 1), completed = false), // unfinished: no
            ),
            programSessions = listOf(
                ProgramSession(profileId = 1, programId = 1, programName = "p", startedAt = at(LocalDate(2026, 12, 2)), completedAt = at(LocalDate(2026, 12, 2))),
            ),
        )
        assertEquals(3, summary(inputs).sessionsThisWeek)
    }

    @Test
    fun onlyTodaysItemsTimedOnesFirstInOrder() {
        val inputs = ScheduleInputs(
            events = listOf(
                event("Untimed", null),
                event("Evening", 18 * 60),
                event("Morning", 7 * 60),
                event("Tomorrow", 8 * 60, date = LocalDate(2026, 12, 4)),
            ),
        )
        assertEquals(listOf("Morning", "Evening", "Untimed"), summary(inputs).items.map { it.title })
    }

    @Test
    fun nothingScheduledIsAnEmptyList() {
        val s = summary(ScheduleInputs())
        assertEquals(emptyList<Any>(), s.items)
        assertEquals(0, s.sessionsThisWeek)
    }
}
