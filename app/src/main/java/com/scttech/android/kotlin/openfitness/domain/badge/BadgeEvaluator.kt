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
        if (stats.completedWorkouts >= 1) add(Badge.FIRST_WORKOUT)
        if (stats.completedWorkouts >= 10) add(Badge.WORKOUTS_10)
        if (stats.completedWorkouts >= 25) add(Badge.WORKOUTS_25)
        if (stats.completedWorkouts >= 50) add(Badge.WORKOUTS_50)
        if (stats.completedWorkouts >= 100) add(Badge.WORKOUTS_100)
        if (stats.distinctWorkoutStyles >= 4) add(Badge.STYLE_SAMPLER)

        if (stats.programsCreated >= 1) add(Badge.FIRST_PROGRAM)
        if (stats.programsTested >= 1) add(Badge.FIRST_TEST)
        if (stats.completedProgramSessions >= 1) add(Badge.FIRST_PROGRAM_SESSION)
        if (stats.completedProgramSessions >= 10) add(Badge.PROGRAM_SESSIONS_10)
        if (stats.completedProgramSessions >= 25) add(Badge.PROGRAM_SESSIONS_25)
        if (stats.programsGoalReached >= 1) add(Badge.PROGRAM_COMPLETE_1)
        if (stats.programsGoalReached >= 3) add(Badge.PROGRAM_COMPLETE_3)

        if (stats.weightEntries >= 1) add(Badge.FIRST_WEIGHT_ENTRY)
        if (stats.bloodPressureEntries >= 1) add(Badge.FIRST_BLOOD_PRESSURE_ENTRY)
        if (stats.bloodPressureDays >= 7) add(Badge.BLOOD_PRESSURE_DAYS_7)
        if (stats.bloodPressureDays >= 30) add(Badge.BLOOD_PRESSURE_DAYS_30)

        if (stats.longestDayStreak >= 3) add(Badge.DAY_STREAK_3)
        if (stats.longestDayStreak >= 7) add(Badge.DAY_STREAK_7)
        if (stats.longestWeekStreak >= 4) add(Badge.WEEK_STREAK_4)
        if (stats.longestWeekStreak >= 8) add(Badge.WEEK_STREAK_8)
        if (stats.longestWeekStreak >= 12) add(Badge.WEEK_STREAK_12)

        if (stats.personalRecordsBroken >= 1) add(Badge.FIRST_PERSONAL_RECORD)
        if (stats.personalRecordsBroken >= 10) add(Badge.PERSONAL_RECORDS_10)
        if (stats.personalRecordsBroken >= 25) add(Badge.PERSONAL_RECORDS_25)

        Badge.entries.filter { it.record != null && it.record in stats.runRecords }.forEach(::add)

        if (stats.longestRunWeekStreak >= 4) add(Badge.RUN_WEEK_STREAK_4)
        if (stats.longestRunWeekStreak >= 12) add(Badge.RUN_WEEK_STREAK_12)
        if (stats.longestRunWeekStreak >= 26) add(Badge.RUN_WEEK_STREAK_26)

        if (stats.runs >= 1) add(Badge.FIRST_RUN)
        if (stats.runs >= 10) add(Badge.RUNS_10)
        if (stats.runs >= 50) add(Badge.RUNS_50)
        if (stats.runs >= 100) add(Badge.RUNS_100)

        if (stats.runMiles >= 50) add(Badge.RUN_MILES_50)
        if (stats.runMiles >= 100) add(Badge.RUN_MILES_100)
        if (stats.runMiles >= 500) add(Badge.RUN_MILES_500)
        if (stats.runMiles >= 1000) add(Badge.RUN_MILES_1000)
        if (stats.longestRunMiles >= 10 * WATCH_SHORTFALL) add(Badge.LONG_RUN_10)
        if (stats.longestRunMiles >= 20 * WATCH_SHORTFALL) add(Badge.LONG_RUN_20)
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
