package com.scttech.android.kotlin.openfitness.domain.record

import com.scttech.android.kotlin.openfitness.domain.model.PerformedSet
import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.model.ProgramGoalType
import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.SessionResult
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import kotlinx.datetime.Instant

/** The kinds of best a profile can set on an exercise. */
enum class RecordKind(val label: String) {
    /** Most reps in one set with no added weight: push-ups, pull-ups, and the like. */
    MOST_REPS("Most reps"),
    HEAVIEST_WEIGHT("Heaviest weight"),

    /** Epley estimate, weight × (1 + reps / 30), from sets of up to [MAX_REPS_FOR_ESTIMATE] reps. */
    ESTIMATED_ONE_REP_MAX("Estimated 1-rep max"),
}

/** One completed set from history, flattened out of whichever session logged it. */
data class LoggedSet(
    val exerciseName: String,
    val reps: Int,
    val weightKg: Double?,
    val performedAt: Instant,
    /** Sets sharing a key came from the same session. */
    val sessionKey: String,
)

/** A profile's best for one [kind] on one exercise, and the set that set it. */
data class PersonalRecord(
    val exerciseName: String,
    val kind: RecordKind,
    /** Reps for [RecordKind.MOST_REPS], kilograms otherwise. */
    val value: Double,
    val reps: Int,
    val weightKg: Double?,
    val achievedAt: Instant,
)

/** Estimates above this many reps say more about endurance than strength, so they are left out. */
const val MAX_REPS_FOR_ESTIMATE = 12

private const val EPSILON = 1e-6

/** Pure rules for personal records; history is read by the data layer and passed in. */
object PersonalRecords {

    /**
     * Every completed set with reps from completed sessions. Program sessions count only when their
     * program measures reps: a timed or distance program stores seconds or meters in the same field.
     */
    fun setsFrom(
        workoutSessions: List<WorkoutSession>,
        programSessions: List<ProgramSession>,
        programs: List<Program>,
    ): List<LoggedSet> {
        val repPrograms = programs.filter { it.goalType == ProgramGoalType.REPS }.map { it.id }.toSet()
        val fromWorkouts = workoutSessions.filter { it.isCompleted }.flatMap { session ->
            val sets = when (val result = session.result) {
                is SessionResult.GreaseTheGrooveResult -> result.setsLogged
                is SessionResult.PyramidResult -> result.setsLogged
                is SessionResult.StepLoadingResult -> result.setsLogged
                else -> emptyList()
            }
            loggedSets(sets, session.completedAt ?: session.startedAt, "w${session.id}")
        }
        val fromPrograms = programSessions.filter { it.isCompleted && it.programId in repPrograms }.flatMap { session ->
            loggedSets(session.loggedSets, session.completedAt ?: session.startedAt, "p${session.id}")
        }
        return fromWorkouts + fromPrograms
    }

    /** The sets of one session that can hold a record: completed, with at least one rep. No weight or zero = bodyweight. */
    fun loggedSets(sets: List<PerformedSet>, at: Instant, sessionKey: String): List<LoggedSet> = sets.mapNotNull { set ->
        val reps = set.reps?.takeIf { it > 0 && set.completed } ?: return@mapNotNull null
        LoggedSet(set.exerciseName, reps, set.weightKg?.takeIf { it > 0 }, at, sessionKey)
    }

    /** Current bests for [exerciseName], in [RecordKind] order; kinds it has no qualifying set for are absent. */
    fun recordsFor(exerciseName: String, sets: List<LoggedSet>): List<PersonalRecord> {
        val key = keyOf(exerciseName)
        return bests(sets.filter { keyOf(it.exerciseName) == key }.sortedBy { it.performedAt }).values.sortedBy { it.kind }
    }

    /**
     * The records [session] breaks, one per exercise and kind, given the [history] before it. A first
     * attempt at an exercise only sets the baseline, so it is not reported.
     */
    fun newRecords(history: List<LoggedSet>, session: List<LoggedSet>): List<PersonalRecord> =
        session.groupBy { keyOf(it.exerciseName) }.flatMap { (key, sets) ->
            val before = bests(history.filter { keyOf(it.exerciseName) == key })
            bests(sets).values.filter { candidate ->
                val previous = before[candidate.kind] ?: return@filter false
                candidate.value > previous.value + EPSILON
            }.sortedBy { it.kind }
        }

    /** How many times, in all of [sets], a session beat an exercise's earlier best: once per session and exercise. */
    fun recordsBrokenCount(sets: List<LoggedSet>): Int {
        val bySession = sets.groupBy { it.sessionKey }.values.sortedBy { session -> session.minOf { it.performedAt } }
        val history = mutableListOf<LoggedSet>()
        var count = 0
        for (session in bySession) {
            count += newRecords(history, session).map { keyOf(it.exerciseName) }.distinct().size
            history += session
        }
        return count
    }

    /** Epley: a 1-rep set estimates to its own weight. */
    fun estimatedOneRepMaxKg(weightKg: Double, reps: Int): Double =
        if (reps == 1) weightKg else weightKg * (1 + reps / 30.0)

    /** The best set per kind; on a tie the earliest set keeps the record. */
    private fun bests(sets: List<LoggedSet>): Map<RecordKind, PersonalRecord> {
        val best = mutableMapOf<RecordKind, PersonalRecord>()
        fun offer(record: PersonalRecord) {
            val current = best[record.kind]
            if (current == null || record.value > current.value + EPSILON ||
                (record.value > current.value - EPSILON && record.achievedAt < current.achievedAt)
            ) {
                best[record.kind] = record
            }
        }
        for (set in sets) {
            val weight = set.weightKg
            if (weight == null) {
                offer(PersonalRecord(set.exerciseName, RecordKind.MOST_REPS, set.reps.toDouble(), set.reps, null, set.performedAt))
            } else {
                offer(PersonalRecord(set.exerciseName, RecordKind.HEAVIEST_WEIGHT, weight, set.reps, weight, set.performedAt))
                if (set.reps <= MAX_REPS_FOR_ESTIMATE) {
                    offer(
                        PersonalRecord(
                            set.exerciseName, RecordKind.ESTIMATED_ONE_REP_MAX,
                            estimatedOneRepMaxKg(weight, set.reps), set.reps, weight, set.performedAt,
                        ),
                    )
                }
            }
        }
        return best
    }

    /** Exercise names are typed into workouts, so match them loosely: "push-up " and "Push-Up" are one exercise. */
    private fun keyOf(name: String) = name.trim().lowercase()
}
