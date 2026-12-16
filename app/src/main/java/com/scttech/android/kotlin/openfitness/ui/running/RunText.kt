package com.scttech.android.kotlin.openfitness.ui.running

import android.content.res.Resources
import androidx.annotation.StringRes
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.Effort
import com.scttech.android.kotlin.openfitness.domain.running.PaceRange
import com.scttech.android.kotlin.openfitness.domain.running.PlanWarning
import com.scttech.android.kotlin.openfitness.domain.running.RaceDistance
import com.scttech.android.kotlin.openfitness.domain.running.RecordDistance
import com.scttech.android.kotlin.openfitness.domain.running.RunCategory
import com.scttech.android.kotlin.openfitness.domain.running.RunStep
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import com.scttech.android.kotlin.openfitness.domain.running.StepKind
import java.text.NumberFormat

/** Long runs at least this far get a reminder to practice race fueling. */
private const val FUELING_PRACTICE_MILES = 10.0
private const val TYPICAL_EASY_PACE = 10 * 60

val RunType.labelRes: Int
    @StringRes get() = when (this) {
        RunType.EASY -> R.string.run_type_easy
        RunType.RECOVERY -> R.string.run_type_recovery
        RunType.LONG_PROGRESSION -> R.string.run_type_long_progression
        RunType.LONG_BLOCKS -> R.string.run_type_long_blocks
        RunType.LONG_RACE_PACE -> R.string.run_type_long_race_pace
        RunType.HILLS -> R.string.run_type_hills
        RunType.TIME_TRIAL -> R.string.run_type_time_trial
        RunType.STRIDES -> R.string.run_type_strides
        RunType.ONE_ONES -> R.string.run_type_one_ones
        RunType.GEAR_SHIFT -> R.string.run_type_gear_shift
        RunType.HILL_SPRINTS -> R.string.run_type_hill_sprints
        RunType.CRUISE -> R.string.run_type_cruise
        RunType.LADDER -> R.string.run_type_ladder
        RunType.TRACK_5K -> R.string.run_type_track_5k
        RunType.FOUR_TWO_FOUR -> R.string.run_type_four_two_four
        RunType.BURSTS -> R.string.run_type_bursts
        RunType.OUT_AND_BACK -> R.string.run_type_out_and_back
        RunType.STRENGTH -> R.string.run_type_strength
        RunType.MOBILITY -> R.string.run_type_mobility
        RunType.LONG -> R.string.run_type_long
        RunType.LONG_FAST_FINISH -> R.string.run_type_long_fast_finish
        RunType.FARTLEK -> R.string.run_type_fartlek
        RunType.INTERVALS -> R.string.run_type_intervals
        RunType.TEMPO -> R.string.run_type_tempo
        RunType.RACE_PACE -> R.string.run_type_race_pace
        RunType.RACE -> R.string.run_type_race
        RunType.GOAL_RUN -> R.string.run_type_goal_run
    }

/** What a speed workout is for and how to approach it, for the less familiar ones. */
val RunType.aboutRes: Int?
    @StringRes get() = when (this) {
        RunType.STRIDES -> R.string.run_about_strides
        RunType.ONE_ONES -> R.string.run_about_one_ones
        RunType.GEAR_SHIFT -> R.string.run_about_gear_shift
        RunType.HILL_SPRINTS -> R.string.run_about_hill_sprints
        RunType.TEMPO -> R.string.run_about_tempo
        RunType.CRUISE -> R.string.run_about_cruise
        RunType.LONG_FAST_FINISH -> R.string.run_about_fast_finish
        RunType.LADDER, RunType.FOUR_TWO_FOUR, RunType.BURSTS -> R.string.run_about_track
        RunType.TRACK_5K -> R.string.run_about_track_5k
        RunType.OUT_AND_BACK -> R.string.run_about_out_and_back
        else -> null
    }

private val Effort.labelRes: Int
    @StringRes get() = when (this) {
        Effort.WALK -> R.string.run_effort_walk
        Effort.EASY -> R.string.run_effort_easy
        Effort.MEDIUM -> R.string.run_effort_medium
        Effort.FAST -> R.string.run_effort_fast
        Effort.HARD -> R.string.run_effort_hard
        Effort.ALL_OUT -> R.string.run_effort_all_out
    }

val RunCategory.labelRes: Int
    @StringRes get() = when (this) {
        RunCategory.ENDURANCE -> R.string.run_group_endurance
        RunCategory.STAMINA -> R.string.run_group_stamina
        RunCategory.CAPACITY -> R.string.run_group_capacity
        RunCategory.SPEED -> R.string.run_group_speed
        RunCategory.STRENGTH -> R.string.run_group_strength
    }

/** What the group's workouts are and what they improve. */
val RunCategory.aboutRes: Int
    @StringRes get() = when (this) {
        RunCategory.ENDURANCE -> R.string.run_group_endurance_about
        RunCategory.STAMINA -> R.string.run_group_stamina_about
        RunCategory.CAPACITY -> R.string.run_group_capacity_about
        RunCategory.SPEED -> R.string.run_group_speed_about
        RunCategory.STRENGTH -> R.string.run_group_strength_about
    }

val RecordDistance.labelRes: Int
    @StringRes get() = when (this) {
        RecordDistance.MILE -> R.string.race_mile
        RecordDistance.FIVE_K -> R.string.race_5k
        RecordDistance.TEN_K -> R.string.race_10k
        RecordDistance.HALF_MARATHON -> R.string.race_half
        RecordDistance.MARATHON -> R.string.race_marathon
    }

val RaceDistance.labelRes: Int
    @StringRes get() = when (this) {
        RaceDistance.FIVE_K -> R.string.race_5k
        RaceDistance.TEN_K -> R.string.race_10k
        RaceDistance.HALF_MARATHON -> R.string.race_half
        RaceDistance.MARATHON -> R.string.race_marathon
    }

val PlanWarning.messageRes: Int
    @StringRes get() = when (this) {
        PlanWarning.LOW_BASE -> R.string.run_warning_low_base
        PlanWarning.SHORT_PLAN -> R.string.run_warning_short_plan
        PlanWarning.SHORT_LONG_RUN -> R.string.run_warning_short_long_run
        PlanWarning.AMBITIOUS_GOAL -> R.string.run_warning_ambitious_goal
        PlanWarning.BACK_TO_BACK -> R.string.run_warning_back_to_back
    }

/** Short repeats keep a second decimal, so a quarter mile does not read as 0.2. */
fun formatMiles(miles: Double): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = if (miles < 1) 2 else 1 }.format(miles)

fun Resources.paceText(pace: PaceRange): String =
    getString(R.string.run_pace_range, RunSetupForm.formatTime(pace.fast), RunSetupForm.formatTime(pace.slow))

fun Resources.runTitle(workout: RunWorkout, easyPace: Int): String = getString(
    R.string.run_title,
    getString(workout.type.labelRes),
    formatMiles(workout.estimatedMiles(easyPace)),
)

private fun Resources.stepText(step: RunStep): String {
    val miles = step.miles
    val meters = step.meters
    val amount = when {
        miles != null -> getString(R.string.run_step_miles, formatMiles(miles))
        meters != null -> getString(R.string.run_step_meters, meters)
        else -> getString(R.string.run_step_time, RunSetupForm.formatTime(step.seconds ?: 0))
    }
    val labelled = when (step.kind) {
        StepKind.WARMUP -> getString(R.string.run_step_warm_up, amount)
        StepKind.RUN -> amount
        // A walk break reads as one, rather than as a recovery walked.
        StepKind.RECOVER -> if (step.effort == Effort.WALK) {
            return getString(R.string.run_step_walk, amount)
        } else {
            getString(R.string.run_step_recover, amount)
        }
        StepKind.COOLDOWN -> getString(R.string.run_step_cool_down, amount)
        StepKind.STRIDE -> getString(R.string.run_step_stride, step.seconds.toString())
        StepKind.HILL -> getString(R.string.run_step_hill, step.seconds.toString())
    }
    val pace = step.pace
    val effort = step.effort
    val heart = step.heartRate
    return when {
        heart != null && step.heartRateTarget -> getString(R.string.run_step_at_heart_rate, labelled, heart.low, heart.high)
        heart != null && pace != null -> getString(
            R.string.run_step_pace_heart_rate, labelled, paceText(pace), heart.low, heart.high,
        )
        pace != null -> getString(R.string.run_step_at_pace, labelled, paceText(pace))
        effort != null -> getString(R.string.run_step_effort, labelled, getString(effort.labelRes))
        else -> labelled
    }
}

/** The short label a step carries on the watch. */
fun Resources.watchStepName(step: RunStep): String = step.effort?.let { getString(it.labelRes) }
    ?: getString(
        when (step.kind) {
            StepKind.WARMUP -> R.string.watch_step_warm_up
            StepKind.RUN -> R.string.watch_step_run
            StepKind.RECOVER -> R.string.watch_step_recover
            StepKind.COOLDOWN -> R.string.watch_step_cool_down
            StepKind.STRIDE -> R.string.watch_step_stride
            StepKind.HILL -> R.string.watch_step_hill
        },
    )

/** The whole run, one line per block. */
fun Resources.runSteps(workout: RunWorkout): String {
    val lines = workout.blocks.map { block ->
        val steps = block.steps.joinToString(getString(R.string.run_step_separator)) { stepText(it) }
        if (block.times > 1) getString(R.string.run_repeat, block.times, steps) else steps
    }
    // Run-walk long runs are timed, so their distance is the estimate.
    val miles = workout.estimatedMiles(TYPICAL_EASY_PACE)
    val reminder = when {
        workout.type == RunType.TIME_TRIAL -> getString(R.string.run_time_trial_reminder)
        workout.type.isLong && miles >= FUELING_PRACTICE_MILES -> getString(R.string.run_fueling_reminder)
        else -> null
    }
    return (lines + listOfNotNull(reminder)).joinToString("\n")
}
