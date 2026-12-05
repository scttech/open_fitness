package com.scttech.android.kotlin.openfitness.domain.record

import com.scttech.android.kotlin.openfitness.domain.model.PerformedSet
import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.model.ProgramGoalType
import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.SessionResult
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyle
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.days

class PersonalRecordsTest {

    private val day0 = Instant.parse("2026-10-01T10:00:00Z")
    private fun day(n: Int) = day0 + n.days

    private fun set(name: String, reps: Int, kg: Double? = null, day: Int = 0, session: String = "s$day") =
        LoggedSet(name, reps, kg, day(day), session)

    @Test
    fun bodyweightSetsHoldMostRepsAndWeightedSetsHoldTheWeightRecords() {
        val records = PersonalRecords.recordsFor(
            "Push-Up",
            listOf(set("Push-Up", 20), set("Push-Up", 25, day = 1), set("Push-Up", 10, kg = 10.0, day = 2)),
        )
        assertEquals(listOf(RecordKind.MOST_REPS, RecordKind.HEAVIEST_WEIGHT, RecordKind.ESTIMATED_ONE_REP_MAX), records.map { it.kind })
        assertEquals(25.0, records[0].value, 0.0)
        assertEquals(day(1), records[0].achievedAt)
        assertEquals(10.0, records[1].value, 0.0)
    }

    @Test
    fun estimateUsesEpleyAndSkipsHighRepSets() {
        assertEquals(100.0, PersonalRecords.estimatedOneRepMaxKg(100.0, 1), 1e-9)
        assertEquals(116.6667, PersonalRecords.estimatedOneRepMaxKg(100.0, 5), 1e-4)
        val records = PersonalRecords.recordsFor("Squat", listOf(set("Squat", 20, kg = 60.0)))
        assertEquals(listOf(RecordKind.HEAVIEST_WEIGHT), records.map { it.kind })
    }

    @Test
    fun heavierSetWithFewerRepsCanLoseTheEstimate() {
        val records = PersonalRecords.recordsFor(
            "Deadlift",
            listOf(set("Deadlift", 1, kg = 140.0), set("Deadlift", 8, kg = 120.0, day = 1)),
        )
        val heaviest = records.first { it.kind == RecordKind.HEAVIEST_WEIGHT }
        val estimate = records.first { it.kind == RecordKind.ESTIMATED_ONE_REP_MAX }
        assertEquals(140.0, heaviest.value, 0.0)
        assertEquals(152.0, estimate.value, 1e-9) // 120 × (1 + 8/30)
        assertEquals(8, estimate.reps)
    }

    @Test
    fun aTieKeepsTheEarlierDate() {
        val records = PersonalRecords.recordsFor("Pull-Up", listOf(set("Pull-Up", 10, day = 3), set("Pull-Up", 10, day = 5)))
        assertEquals(day(3), records.single().achievedAt)
    }

    @Test
    fun namesMatchIgnoringCaseAndSpaces() {
        val records = PersonalRecords.recordsFor("Push-Up", listOf(set(" push-up ", 30)))
        assertEquals(30.0, records.single().value, 0.0)
    }

    @Test
    fun newRecordsNeedAnEarlierBestToBeat() {
        val history = listOf(set("Push-Up", 20), set("Squat", 5, kg = 100.0))
        val session = listOf(
            set("Push-Up", 22, day = 1), // beats 20
            set("Squat", 5, kg = 100.0, day = 1), // ties: not a record
            set("Lunge", 12, day = 1), // first time: baseline only
        )
        val new = PersonalRecords.newRecords(history, session)
        assertEquals(listOf("Push-Up" to RecordKind.MOST_REPS), new.map { it.exerciseName to it.kind })
    }

    @Test
    fun oneSessionCanBreakSeveralKindsOnOneExercise() {
        val history = listOf(set("Bench Press", 5, kg = 80.0))
        val new = PersonalRecords.newRecords(history, listOf(set("Bench Press", 5, kg = 85.0, day = 1)))
        assertEquals(listOf(RecordKind.HEAVIEST_WEIGHT, RecordKind.ESTIMATED_ONE_REP_MAX), new.map { it.kind })
    }

    @Test
    fun brokenCountIsOncePerSessionAndExerciseInDateOrder() {
        val sets = listOf(
            set("Bench Press", 5, kg = 90.0, day = 2), // beats day 0 on weight and estimate: counts once
            set("Bench Press", 5, kg = 80.0, day = 0),
            set("Push-Up", 20, day = 0),
            set("Push-Up", 25, day = 1), // counts
            set("Push-Up", 24, day = 2), // below best: no
        )
        assertEquals(2, PersonalRecords.recordsBrokenCount(sets))
    }

    @Test
    fun historySkipsUnfinishedSessionsSkippedSetsAndNonRepPrograms() {
        fun workout(id: Long, completed: Boolean, sets: List<PerformedSet>) = WorkoutSession(
            id = id, profileId = 1, workoutId = 1, workoutName = "w", style = WorkoutStyle.PYRAMID,
            startedAt = day0, completedAt = if (completed) day0 else null, result = SessionResult.PyramidResult(sets),
        )
        fun program(id: Long, goal: ProgramGoalType) = Program(
            id = id, profileId = 1, name = "p", exerciseId = null, exerciseName = "Plank",
            goalType = goal, goalTarget = 60, createdAt = day0,
        )
        val sets = PersonalRecords.setsFrom(
            workoutSessions = listOf(
                workout(1, completed = true, sets = listOf(
                    PerformedSet("Push-Up", 0, reps = 10),
                    PerformedSet("Push-Up", 1, reps = 12, completed = false),
                    PerformedSet("Push-Up", 2, reps = null),
                )),
                workout(2, completed = false, sets = listOf(PerformedSet("Push-Up", 0, reps = 50))),
            ),
            programSessions = listOf(
                ProgramSession(id = 1, profileId = 1, programId = 10, programName = "p", startedAt = day0, completedAt = day0,
                    loggedSets = listOf(PerformedSet("Pull-Up", 0, reps = 8))),
                ProgramSession(id = 2, profileId = 1, programId = 11, programName = "p", startedAt = day0, completedAt = day0,
                    loggedSets = listOf(PerformedSet("Plank", 0, reps = 90))),
            ),
            programs = listOf(program(10, ProgramGoalType.REPS), program(11, ProgramGoalType.DURATION_SECONDS)),
        )
        assertEquals(listOf("Push-Up" to 10, "Pull-Up" to 8), sets.map { it.exerciseName to it.reps })
        assertTrue(sets.map { it.sessionKey }.distinct().size == 2)
    }
}
