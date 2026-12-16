package com.scttech.android.kotlin.openfitness.domain.badge

import com.scttech.android.kotlin.openfitness.domain.model.Badge
import com.scttech.android.kotlin.openfitness.domain.model.BadgeStats
import com.scttech.android.kotlin.openfitness.domain.model.BloodPressureEntry
import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecords
import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import com.scttech.android.kotlin.openfitness.domain.running.runRecords
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Pure rules deciding which [Badge]s a profile's current [BadgeStats] qualify for. */
object BadgeEvaluator {

    fun earned(stats: BadgeStats): Set<Badge> = buildSet {
        fun tiers(reached: Number, vararg tiers: Pair<Number, Badge>) =
            tiers.filter { reached.toDouble() >= it.first.toDouble() }.forEach { add(it.second) }

        tiers(
            stats.completedWorkouts,
            1 to Badge.FIRST_WORKOUT, 10 to Badge.WORKOUTS_10, 25 to Badge.WORKOUTS_25,
            50 to Badge.WORKOUTS_50, 100 to Badge.WORKOUTS_100,
        )
        tiers(stats.distinctWorkoutStyles, 4 to Badge.STYLE_SAMPLER)

        tiers(stats.programsCreated, 1 to Badge.FIRST_PROGRAM)
        tiers(stats.programsTested, 1 to Badge.FIRST_TEST)
        tiers(
            stats.completedProgramSessions,
            1 to Badge.FIRST_PROGRAM_SESSION, 10 to Badge.PROGRAM_SESSIONS_10, 25 to Badge.PROGRAM_SESSIONS_25,
        )
        tiers(stats.programsGoalReached, 1 to Badge.PROGRAM_COMPLETE_1, 3 to Badge.PROGRAM_COMPLETE_3)

        tiers(stats.weightEntries, 1 to Badge.FIRST_WEIGHT_ENTRY)
        tiers(stats.bloodPressureEntries, 1 to Badge.FIRST_BLOOD_PRESSURE_ENTRY)
        tiers(stats.bloodPressureDays, 7 to Badge.BLOOD_PRESSURE_DAYS_7, 30 to Badge.BLOOD_PRESSURE_DAYS_30)

        tiers(stats.longestDayStreak, 3 to Badge.DAY_STREAK_3, 7 to Badge.DAY_STREAK_7)
        tiers(stats.longestWeekStreak, 4 to Badge.WEEK_STREAK_4, 8 to Badge.WEEK_STREAK_8, 12 to Badge.WEEK_STREAK_12)

        tiers(
            stats.personalRecordsBroken,
            1 to Badge.FIRST_PERSONAL_RECORD, 10 to Badge.PERSONAL_RECORDS_10, 25 to Badge.PERSONAL_RECORDS_25,
        )

        addAll(Badge.entries.filter { it.record != null && it.record in stats.runRecords })

        tiers(
            stats.longestRunWeekStreak,
            4 to Badge.RUN_WEEK_STREAK_4, 12 to Badge.RUN_WEEK_STREAK_12, 26 to Badge.RUN_WEEK_STREAK_26,
        )
        tiers(stats.runs, 1 to Badge.FIRST_RUN, 10 to Badge.RUNS_10, 50 to Badge.RUNS_50, 100 to Badge.RUNS_100)
        tiers(
            stats.runMiles,
            50 to Badge.RUN_MILES_50, 100 to Badge.RUN_MILES_100,
            500 to Badge.RUN_MILES_500, 1000 to Badge.RUN_MILES_1000,
        )
        tiers(stats.longestRunMiles, 10 * WATCH_SHORTFALL to Badge.LONG_RUN_10, 20 * WATCH_SHORTFALL to Badge.LONG_RUN_20)
    }

    /** A watch can read a measured course a little short. */
    private const val WATCH_SHORTFALL = 0.99

    /** [stats] with the running counts taken from [activities]. */
    fun withRuns(stats: BadgeStats, activities: List<RunActivity>): BadgeStats = stats.copy(
        runs = activities.size,
        runMiles = activities.sumOf { it.miles },
        longestRunMiles = activities.maxOfOrNull { it.miles } ?: 0.0,
        longestRunWeekStreak = StreakCalculator.longestWeekStreak(activities.map { it.startedAt.date }),
        runRecords = runRecords(activities).keys,
    )

    /** A program's goal is reached once its latest test meets or beats the goal target. */
    fun isGoalReached(program: Program): Boolean =
        program.lastTestResult?.let { it >= program.goalTarget } == true

    fun statsFrom(
        workoutSessions: List<WorkoutSession>,
        programSessions: List<ProgramSession>,
        programs: List<Program>,
        weightEntryCount: Int,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        bloodPressureEntries: List<BloodPressureEntry> = emptyList(),
    ): BadgeStats {
        val completedWorkouts = workoutSessions.filter { it.isCompleted }
        val completedProgramSessions = programSessions.filter { it.isCompleted }
        val activeDates = completedWorkouts.map { it.startedAt.toLocalDateTime(timeZone).date } +
            completedProgramSessions.map { it.startedAt.toLocalDateTime(timeZone).date }
        return BadgeStats(
            completedWorkouts = completedWorkouts.size,
            distinctWorkoutStyles = completedWorkouts.map { it.style }.distinct().size,
            programsCreated = programs.size,
            programsTested = programs.count { it.lastTestResult != null },
            completedProgramSessions = completedProgramSessions.size,
            programsGoalReached = programs.count(::isGoalReached),
            weightEntries = weightEntryCount,
            bloodPressureEntries = bloodPressureEntries.size,
            bloodPressureDays = bloodPressureEntries.map { it.date }.distinct().size,
            longestDayStreak = StreakCalculator.longestDayStreak(activeDates),
            longestWeekStreak = StreakCalculator.longestWeekStreak(activeDates),
            personalRecordsBroken = PersonalRecords.recordsBrokenCount(
                PersonalRecords.setsFrom(workoutSessions, programSessions, programs),
            ),
        )
    }
}
