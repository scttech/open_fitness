package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RunEditTest {

    private val paces = TrainingPaces.from(Fitness.EasyPace(600), null, RaceDistance.MARATHON)
    private val setup = RunSetup(
        raceDate = LocalDate(2027, 4, 11), startDate = LocalDate(2026, 12, 21), weeklyMiles = 20, longestRunMiles = 8,
        daysPerWeek = 4, longRunDay = 6, fitness = Fitness.EasyPace(600),
    )

    private fun workout(type: RunType, vararg blocks: RunBlock) = RunWorkout(LocalDate(2027, 1, 3), 2, type, blocks.toList())
    private fun run(miles: Double, pace: PaceRange) = RunBlock(listOf(RunStep(StepKind.RUN, miles = miles, pace = pace)))

    private fun edit(workout: RunWorkout, change: (RunDraft) -> RunDraft): RunWorkout {
        val initial = draftOf(workout, paces.easy.middle)
        return editedWorkout(workout, initial, change(initial), setup, paces)
    }

    @Test
    fun anUnchangedDraftLeavesTheRunAlone() {
        val progression = workout(RunType.LONG_PROGRESSION, run(4.0, paces.easy), run(3.0, paces.steady))
        assertEquals(progression, edit(progression) { it })
    }

    @Test
    fun lengtheningAProgressiveLongRunKeepsItsShape() {
        val progression = workout(RunType.LONG_PROGRESSION, run(4.0, paces.easy), run(3.0, paces.steady))
        val longer = edit(progression) { it.copy(miles = it.miles + 2) }
        assertEquals(RunType.LONG_PROGRESSION, longer.type)
        assertEquals(listOf(6.0, 3.0), longer.blocks.map { it.steps.single().miles })
    }

    @Test
    fun repeatsAndPaceChangeWithoutTouchingTheWarmUp() {
        val warmUp = RunBlock(listOf(RunStep(StepKind.WARMUP, miles = 1.5, pace = paces.easy)))
        val reps = RunBlock(
            listOf(RunStep(StepKind.RUN, miles = 0.5, pace = PaceRange(440, 460)), RunStep(StepKind.RECOVER, seconds = 120)),
            times = 5,
        )
        val edited = edit(workout(RunType.INTERVALS, warmUp, reps)) { it.copy(reps = 6, paceSeconds = 440) }
        assertEquals(warmUp, edited.blocks.first())
        assertEquals(6, edited.blocks.last().times)
        assertEquals(PaceRange(430, 450), edited.blocks.last().steps.first().pace)
    }

    @Test
    fun anotherTypeBuildsTheRunAfresh() {
        val easy = workout(RunType.EASY, run(5.0, paces.easy))
        val edited = edit(easy) { RunDraft.of(RunType.OUT_AND_BACK, paces) }
        assertEquals(RunType.OUT_AND_BACK, edited.type)
        assertEquals(2, edited.blocks.size)
    }
}
