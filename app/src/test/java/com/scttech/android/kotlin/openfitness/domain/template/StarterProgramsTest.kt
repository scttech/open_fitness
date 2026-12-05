package com.scttech.android.kotlin.openfitness.domain.template

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class StarterProgramsTest {

    @Test
    fun goalProgramExercisesAreInTheStarterLibrary() {
        val library = StarterExercises.all().map { it.name }.toSet()
        val missing = StarterPrograms.goalPrograms.map { it.exerciseName }.filter { it !in library }
        assertTrue("Missing exercises: $missing", missing.isEmpty())
    }

    @Test
    fun planWorkoutsAreStarterTemplates() {
        val templates = StarterTemplates.all().map { it.name }.toSet()
        val missing = StarterPrograms.plans.flatMap { it.templateNames }.filter { it !in templates }
        assertTrue("Missing templates: $missing", missing.isEmpty())
    }

    @Test
    fun namesAreUnique() {
        val names = StarterPrograms.goalPrograms.map { it.name } + StarterPrograms.plans.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun planEventsCoverEveryScheduledDayExactlyOnce() {
        val start = LocalDate(2026, 12, 7) // a Monday
        StarterPrograms.plans.forEach { plan ->
            val ids = plan.templateNames.withIndex().associate { (i, name) -> name to i.toLong() + 1 }
            val events = StarterPrograms.planEvents(plan, profileId = 1L, startDate = start, workoutIdsByName = ids)

            var day = start
            plan.phases.forEach { phase ->
                repeat(phase.weeks * 7) {
                    val occurring = events.filter { it.occursOn(day) }
                    val expected = phase.days[day.dayOfWeek]
                    assertEquals("${plan.name} $day", listOfNotNull(expected), occurring.map { it.title })
                    occurring.forEach { assertEquals(ids[it.title], it.workoutId) }
                    day = LocalDate.fromEpochDays(day.toEpochDays() + 1)
                }
            }
            assertTrue("${plan.name} runs past its end", events.none { it.occursOn(day) })
        }
    }

    @Test
    fun planStartingMidWeekBeginsOnTheNextScheduledDay() {
        val plan = StarterPrograms.plans.first { it.name == "6-Week BJJ Conditioning" }
        val thursday = LocalDate(2026, 12, 10)
        val events = StarterPrograms.planEvents(plan, 1L, thursday, emptyMap())
        val first = events.minBy { it.date }
        assertEquals(DayOfWeek.FRIDAY, first.date.dayOfWeek)
        assertTrue(events.none { it.occursOn(LocalDate(2026, 12, 9)) })
    }
}
