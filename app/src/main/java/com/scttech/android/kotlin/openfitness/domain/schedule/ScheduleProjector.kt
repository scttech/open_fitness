package com.scttech.android.kotlin.openfitness.domain.schedule

import com.scttech.android.kotlin.openfitness.domain.model.CalendarItem
import com.scttech.android.kotlin.openfitness.domain.model.CalendarItemStatus
import com.scttech.android.kotlin.openfitness.domain.model.CalendarItemType
import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.model.ProgramDaySkip
import com.scttech.android.kotlin.openfitness.domain.model.ProgramDayType
import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.ProgramTest
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** Everything the calendar needs to know to turn schedules and history into [CalendarItem]s. */
data class ScheduleInputs(
    val events: List<ScheduledEvent> = emptyList(),
    val programs: List<Program> = emptyList(),
    val programTests: List<ProgramTest> = emptyList(),
    val programSessions: List<ProgramSession> = emptyList(),
    val workoutSessions: List<WorkoutSession> = emptyList(),
    val programDaySkips: List<ProgramDaySkip> = emptyList(),
)

/**
 * Pure logic behind the calendar: expands recurring events, projects each program's weekly
 * schedule and retest cadence, and marks every occurrence done, missed or upcoming against what
 * was actually logged.
 */
object ScheduleProjector {

    fun project(
        inputs: ScheduleInputs,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): List<CalendarItem> {
        if (to < from) return emptyList()
        val days = generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= to }.toList()
        val projection = Projection(inputs, days, today, timeZone)
        // Events first: a program day scheduled by hand stands in for the projected one.
        inputs.events.forEach(projection::addEvent)
        inputs.programs.associateBy { it.id }.values.filterNot { it.isArchived }.forEach(projection::addProgram)

        return projection.items.sortedWith(
            compareBy<CalendarItem> { it.date }
                .thenBy { it.startMinutes ?: Int.MAX_VALUE }
                .thenBy { it.title },
        )
    }

    /** Gathers the [items] of one [project] call over [days]. */
    private class Projection(
        inputs: ScheduleInputs,
        private val days: List<LocalDate>,
        private val today: LocalDate,
        private val timeZone: TimeZone,
    ) {
        val items = mutableListOf<CalendarItem>()

        private val completedWorkoutDays = inputs.workoutSessions
            .filter { it.isCompleted }
            .map { it.workoutId to it.startedAt.toLocalDateTime(timeZone).date }
            .toSet()
        private val completedProgramDays = inputs.programSessions
            .filter { it.isCompleted }
            .map { it.programId to it.startedAt.toLocalDateTime(timeZone).date }
            .toSet()
        private val testDays = inputs.programTests
            .map { it.programId to it.testedAt.toLocalDateTime(timeZone).date }
            .toSet()
        private val skips = inputs.programDaySkips.map { it.programId to it.date }.toSet()
        private val manualProgramDays = mutableSetOf<Pair<Long, LocalDate>>()
        private val manualTestDays = mutableSetOf<Pair<Long, LocalDate>>()

        private fun statusFor(done: Boolean, day: LocalDate) = when {
            done -> CalendarItemStatus.DONE
            day < today -> CalendarItemStatus.MISSED
            else -> CalendarItemStatus.UPCOMING
        }

        /** A manual event, including expanded recurrences. */
        fun addEvent(event: ScheduledEvent) {
            days.filter { event.occursOn(it) && it !in event.skippedDates }.forEach { day ->
                noteManual(event, day)
                items += CalendarItem(
                    date = day,
                    startMinutes = event.startMinutes,
                    title = event.title,
                    type = itemType(event.kind),
                    status = statusFor(day in event.completedDates || isLogged(event, day), day),
                    eventId = event.id,
                    workoutId = event.workoutId,
                    programId = event.programId,
                    isRecurring = event.isRecurring,
                    notes = event.notes,
                )
            }
        }

        /** Whether a session or test on [day] shows the event was done. */
        private fun isLogged(event: ScheduledEvent, day: LocalDate): Boolean = when (event.kind) {
            ScheduledEventKind.WORKOUT -> event.workoutId?.let { (it to day) in completedWorkoutDays } == true
            ScheduledEventKind.PROGRAM_SESSION -> event.programId?.let { (it to day) in completedProgramDays } == true
            ScheduledEventKind.PROGRAM_TEST -> event.programId?.let { (it to day) in testDays } == true
            ScheduledEventKind.CUSTOM -> false
        }

        private fun noteManual(event: ScheduledEvent, day: LocalDate) {
            val programId = event.programId ?: return
            when (event.kind) {
                ScheduledEventKind.PROGRAM_SESSION -> manualProgramDays += programId to day
                ScheduledEventKind.PROGRAM_TEST -> manualTestDays += programId to day
                else -> Unit
            }
        }

        private fun itemType(kind: ScheduledEventKind) = when (kind) {
            ScheduledEventKind.WORKOUT -> CalendarItemType.WORKOUT
            ScheduledEventKind.PROGRAM_SESSION -> CalendarItemType.PROGRAM_SESSION
            ScheduledEventKind.PROGRAM_TEST -> CalendarItemType.PROGRAM_TEST
            ScheduledEventKind.CUSTOM -> CalendarItemType.CUSTOM
        }

        fun addProgram(program: Program) {
            val createdDay = program.createdAt.toLocalDateTime(timeZone).date
            val testWeekStarts = testWeekStarts(program, timeZone)
            days.filter { it >= createdDay && (program.id to it) !in skips }
                .forEach { addScheduledDay(program, it, testWeekStarts) }
            addUnscheduledTests(program)
        }

        private fun addScheduledDay(program: Program, day: LocalDate, testWeekStarts: Set<LocalDate>) {
            val key = program.id to day
            when (program.config.weekSchedule[day.dayOfWeek]) {
                ProgramDayType.WORKOUT -> if (key !in manualProgramDays) {
                    val status = statusFor(key in completedProgramDays, day)
                    items += programItem(program, day, CalendarItemType.PROGRAM_SESSION, status)
                }
                ProgramDayType.TEST -> {
                    val weekStart = day.plus(-day.dayOfWeek.ordinal, DateTimeUnit.DAY)
                    val tested = key in testDays
                    if (key !in manualTestDays && (tested || weekStart in testWeekStarts)) {
                        items += programItem(program, day, CalendarItemType.PROGRAM_TEST, statusFor(tested, day))
                    }
                }
                ProgramDayType.REST -> Unit
            }
        }

        /** Tests recorded on days the schedule doesn't call a test day still belong on the calendar. */
        private fun addUnscheduledTests(program: Program) {
            val schedule = program.config.weekSchedule
            days.filter { day ->
                val key = program.id to day
                key in testDays && key !in manualTestDays && schedule[day.dayOfWeek] != ProgramDayType.TEST
            }.forEach { items += programItem(program, it, CalendarItemType.PROGRAM_TEST, CalendarItemStatus.DONE) }
        }

        private fun programItem(program: Program, day: LocalDate, type: CalendarItemType, status: CalendarItemStatus) =
            CalendarItem(
                date = day,
                startMinutes = null,
                title = program.name,
                type = type,
                status = status,
                programId = program.id,
                exerciseName = program.exerciseName,
            )
    }

    /**
     * Mondays of the weeks a program's test day recurs in: every `retestEveryWeeks` weeks after the
     * week of the last test (or creation, if never tested), matching
     * [com.scttech.android.kotlin.openfitness.domain.program.ProgramRetestPolicy.computeNextTestDueAt].
     */
    private fun testWeekStarts(program: Program, timeZone: TimeZone): Set<LocalDate> {
        val anchor = (program.lastTestedAt ?: program.createdAt).toLocalDateTime(timeZone).date
        val anchorWeekStart = anchor.plus(-anchor.dayOfWeek.ordinal, DateTimeUnit.DAY)
        val step = program.config.retestEveryWeeks.coerceAtLeast(1)
        return (1..MAX_PROJECTED_RETESTS).map { anchorWeekStart.plus(it * step, DateTimeUnit.WEEK) }.toSet()
    }

    /**
     * Consecutive scheduled days, counting back from [today], on which everything scheduled got
     * done. Days with nothing scheduled neither extend nor break the streak, and today only counts
     * once it's fully done (an unfinished today doesn't break it yet).
     */
    fun currentStreak(items: List<CalendarItem>, today: LocalDate): Int {
        val byDay = items.groupBy { it.date }
        var streak = 0
        var day = today
        val earliest = items.minOfOrNull { it.date } ?: return 0
        while (day >= earliest) {
            val dayItems = byDay[day]
            if (dayItems != null) {
                if (dayItems.all { it.isDone }) {
                    streak++
                } else if (day != today) {
                    break
                }
            }
            day = day.plus(-1, DateTimeUnit.DAY)
        }
        return streak
    }

    private const val MAX_PROJECTED_RETESTS = 260
}
