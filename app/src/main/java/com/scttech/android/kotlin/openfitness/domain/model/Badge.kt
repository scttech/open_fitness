package com.scttech.android.kotlin.openfitness.domain.model

import com.scttech.android.kotlin.openfitness.domain.running.RecordDistance
import kotlinx.datetime.Instant

enum class BadgeCategory {
    WORKOUTS,
    PROGRAMS,
    BODY,
    STREAKS,
    RECORDS,
    RUNNING_BESTS,
    RUNNING_CONSISTENCY,
    RUNNING_TRAINING,
    RUNNING_DISTANCE,
}

/**
 * An achievement a profile can earn. Persisted by [name], so entries must never be renamed - only
 * added. Unlock rules live in [com.scttech.android.kotlin.openfitness.domain.badge.BadgeEvaluator].
 */
enum class Badge(val category: BadgeCategory, val record: RecordDistance? = null) {
    FIRST_WORKOUT(BadgeCategory.WORKOUTS),
    WORKOUTS_10(BadgeCategory.WORKOUTS),
    WORKOUTS_25(BadgeCategory.WORKOUTS),
    WORKOUTS_50(BadgeCategory.WORKOUTS),
    WORKOUTS_100(BadgeCategory.WORKOUTS),
    STYLE_SAMPLER(BadgeCategory.WORKOUTS),

    FIRST_PROGRAM(BadgeCategory.PROGRAMS),
    FIRST_TEST(BadgeCategory.PROGRAMS),
    FIRST_PROGRAM_SESSION(BadgeCategory.PROGRAMS),
    PROGRAM_SESSIONS_10(BadgeCategory.PROGRAMS),
    PROGRAM_SESSIONS_25(BadgeCategory.PROGRAMS),
    PROGRAM_COMPLETE_1(BadgeCategory.PROGRAMS),
    PROGRAM_COMPLETE_3(BadgeCategory.PROGRAMS),

    FIRST_WEIGHT_ENTRY(BadgeCategory.BODY),
    FIRST_BLOOD_PRESSURE_ENTRY(BadgeCategory.BODY),
    BLOOD_PRESSURE_DAYS_7(BadgeCategory.BODY),
    BLOOD_PRESSURE_DAYS_30(BadgeCategory.BODY),

    DAY_STREAK_3(BadgeCategory.STREAKS),
    DAY_STREAK_7(BadgeCategory.STREAKS),
    WEEK_STREAK_4(BadgeCategory.STREAKS),
    WEEK_STREAK_8(BadgeCategory.STREAKS),
    WEEK_STREAK_12(BadgeCategory.STREAKS),

    FIRST_PERSONAL_RECORD(BadgeCategory.RECORDS),
    PERSONAL_RECORDS_10(BadgeCategory.RECORDS),
    PERSONAL_RECORDS_25(BadgeCategory.RECORDS),

    FASTEST_MILE(BadgeCategory.RUNNING_BESTS, RecordDistance.MILE),
    FASTEST_FIVE_K(BadgeCategory.RUNNING_BESTS, RecordDistance.FIVE_K),
    FASTEST_TEN_K(BadgeCategory.RUNNING_BESTS, RecordDistance.TEN_K),
    FASTEST_HALF_MARATHON(BadgeCategory.RUNNING_BESTS, RecordDistance.HALF_MARATHON),
    FASTEST_MARATHON(BadgeCategory.RUNNING_BESTS, RecordDistance.MARATHON),

    RUN_WEEK_STREAK_4(BadgeCategory.RUNNING_CONSISTENCY),
    RUN_WEEK_STREAK_12(BadgeCategory.RUNNING_CONSISTENCY),
    RUN_WEEK_STREAK_26(BadgeCategory.RUNNING_CONSISTENCY),

    FIRST_RUN(BadgeCategory.RUNNING_TRAINING),
    RUNS_10(BadgeCategory.RUNNING_TRAINING),
    RUNS_50(BadgeCategory.RUNNING_TRAINING),
    RUNS_100(BadgeCategory.RUNNING_TRAINING),

    RUN_MILES_50(BadgeCategory.RUNNING_DISTANCE),
    RUN_MILES_100(BadgeCategory.RUNNING_DISTANCE),
    RUN_MILES_500(BadgeCategory.RUNNING_DISTANCE),
    RUN_MILES_1000(BadgeCategory.RUNNING_DISTANCE),
    LONG_RUN_10(BadgeCategory.RUNNING_DISTANCE),
    LONG_RUN_20(BadgeCategory.RUNNING_DISTANCE),
}

/** A [Badge] a profile has earned, and when. */
data class EarnedBadge(val badge: Badge, val earnedAt: Instant)

/** The counts [com.scttech.android.kotlin.openfitness.domain.badge.BadgeEvaluator] decides badges from. */
data class BadgeStats(
    val completedWorkouts: Int = 0,
    val distinctWorkoutStyles: Int = 0,
    val programsCreated: Int = 0,
    val programsTested: Int = 0,
    val completedProgramSessions: Int = 0,
    val programsGoalReached: Int = 0,
    val weightEntries: Int = 0,
    val bloodPressureEntries: Int = 0,
    /** Distinct days with at least one blood-pressure reading. */
    val bloodPressureDays: Int = 0,
    /** Longest run of consecutive days with a completed workout or program session. */
    val longestDayStreak: Int = 0,
    /** Longest run of consecutive weeks (Mon-Sun) with a completed workout or program session. */
    val longestWeekStreak: Int = 0,
    /** Times a session beat an exercise's earlier best, counted once per session and exercise. */
    val personalRecordsBroken: Int = 0,
    val runs: Int = 0,
    val runMiles: Double = 0.0,
    val longestRunMiles: Double = 0.0,
    /** Longest run of consecutive weeks (Mon-Sun) with a run. */
    val longestRunWeekStreak: Int = 0,
    /** The distances with a fastest run to show. */
    val runRecords: Set<RecordDistance> = emptySet(),
)
