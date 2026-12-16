package com.scttech.android.kotlin.openfitness.ui.running

import android.content.res.Resources
import androidx.annotation.StringRes
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.PaceRange
import com.scttech.android.kotlin.openfitness.domain.running.PlanWarning
import com.scttech.android.kotlin.openfitness.domain.running.RaceDistance
import com.scttech.android.kotlin.openfitness.domain.running.RunStep
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import com.scttech.android.kotlin.openfitness.domain.running.StepKind
import java.text.NumberFormat

/** Long runs at least this far get a reminder to practice race fueling. */
private const val FUELING_PRACTICE_MILES = 10.0

val RunType.labelRes: Int
    @StringRes get() = when (this) {
        RunType.EASY -> R.string.run_type_easy
        RunType.RECOVERY -> R.string.run_type_recovery
        RunType.LONG_PROGRESSION -> R.string.run_type_long_progression
        RunType.LONG_BLOCKS -> R.string.run_type_long_blocks
        RunType.LONG_RACE_PACE -> R.string.run_type_long_race_pace
        RunType.HILLS -> R.string.run_type_hills
        RunType.TIME_TRIAL -> R.string.run_type_time_trial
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
    }

fun formatMiles(miles: Double): String = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(miles)

fun Resources.paceText(pace: PaceRange): String =
    getString(R.string.run_pace_range, RunSetupForm.formatTime(pace.fast), RunSetupForm.formatTime(pace.slow))

fun Resources.runTitle(workout: RunWorkout, easyPace: Int): String = getString(
    R.string.run_title,
    getString(workout.type.labelRes),
    formatMiles(workout.estimatedMiles(easyPace)),
)

private fun Resources.stepText(step: RunStep): String {
    val miles = step.miles
    val amount = if (miles != null) {
        getString(R.string.run_step_miles, formatMiles(miles))
    } else {
        getString(R.string.run_step_time, RunSetupForm.formatTime(step.seconds ?: 0))
    }
    val labelled = when (step.kind) {
        StepKind.WARMUP -> getString(R.string.run_step_warm_up, amount)
        StepKind.RUN -> amount
        StepKind.RECOVER -> getString(R.string.run_step_recover, amount)
        StepKind.COOLDOWN -> getString(R.string.run_step_cool_down, amount)
        StepKind.STRIDE -> getString(R.string.run_step_stride, step.seconds.toString())
        StepKind.HILL -> getString(R.string.run_step_hill, step.seconds.toString())
    }
    val pace = step.pace ?: return labelled
    return getString(R.string.run_step_at_pace, labelled, paceText(pace))
}

/** The whole run, one line per block. */
fun Resources.runSteps(workout: RunWorkout): String {
    val lines = workout.blocks.map { block ->
        val steps = block.steps.joinToString(getString(R.string.run_step_separator)) { stepText(it) }
        if (block.times > 1) getString(R.string.run_repeat, block.times, steps) else steps
    }
    val miles = workout.blocks.sumOf { block -> block.times * block.steps.sumOf { it.miles ?: 0.0 } }
    val reminder = when {
        workout.type == RunType.TIME_TRIAL -> getString(R.string.run_time_trial_reminder)
        workout.type.isLong && miles >= FUELING_PRACTICE_MILES -> getString(R.string.run_fueling_reminder)
        else -> null
    }
    return (lines + listOfNotNull(reminder)).joinToString("\n")
}
