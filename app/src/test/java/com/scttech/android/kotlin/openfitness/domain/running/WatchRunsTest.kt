package com.scttech.android.kotlin.openfitness.domain.running

import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchRunsTest {

    private val today = LocalDate(2027, 1, 4)

    private fun day(number: Int) = LocalDate(2027, 1, number)

    private fun run(id: Long, type: RunType = RunType.EASY) = id to RunWorkout(day(4), 1, type, emptyList())

    private fun event(id: Long, date: LocalDate, done: Boolean = false) = ScheduledEvent(
        id = id,
        profileId = 1,
        kind = ScheduledEventKind.CUSTOM,
        title = "",
        date = date,
        completedDates = if (done) setOf(date) else emptySet(),
    )

    @Test
    fun `only unfinished runs in the coming week, on their calendar dates`() {
        val runs = listOf(run(1), run(2), run(3), run(4), run(5), run(6, RunType.STRENGTH), run(7))
        val events = listOf(
            event(1, day(10)),
            event(2, day(11)),
            event(3, day(3)),
            event(4, day(5), done = true),
            // Run 5 was deleted from the calendar.
            event(6, day(5)),
            event(7, day(4)),
        )
        assertEquals(listOf(day(4), day(10)), runsForWatch(runs, events, today).map { it.date })
    }
}
