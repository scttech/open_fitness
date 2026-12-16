package com.scttech.android.kotlin.openfitness.ui.workout.builder

import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutExercise
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyle
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyleConfig

/**
 * Text-editable mirror of [WorkoutStyleConfig], one variant per style. Kept as raw strings (not
 * Int/Double) so text fields can hold transient/invalid states (e.g. an emptied field) while the
 * user is typing, without fighting the parsed domain value. Converted to a real
 * [WorkoutStyleConfig] + exercise list only on save.
 */
sealed interface StyleFormFields {

    data class TabataFields(
        val workSeconds: String,
        val restSeconds: String,
        val roundsPerCycle: String,
        val cycles: String,
        val restBetweenCyclesSeconds: String,
        val countdownSoundEnabled: Boolean = false,
    ) : StyleFormFields

    data class GtgFields(
        val exerciseName: String,
        val repsPerSet: String,
        val targetSetsPerDay: String,
        val minRestMinutesBetweenSets: String,
        val exerciseId: Long? = null,
    ) : StyleFormFields

    data class PyramidFields(
        val exerciseName: String,
        val direction: WorkoutStyleConfig.PyramidDirection,
        val startReps: String,
        val stepReps: String,
        val peakReps: String,
        val restSeconds: String,
        val exerciseId: Long? = null,
    ) : StyleFormFields

    data class DensityFields(
        val durationMinutes: String,
        val targetRounds: String,
    ) : StyleFormFields

    data class StepLoadingFields(
        val exerciseName: String,
        /** Entered in the profile's [WeightUnit], not necessarily kilograms. */
        val startWeight: String,
        val stepWeight: String,
        val setCount: String,
        val repsPerSet: String,
        val deloadEverySessions: String,
        val restSeconds: String,
        val exerciseId: Long? = null,
    ) : StyleFormFields

    data class EmomFields(
        val repGoal: String,
        val rounds: String,
        val restBetweenRoundsSeconds: String,
    ) : StyleFormFields

    data class FollowAlongFields(
        val defaultRestSeconds: String,
    ) : StyleFormFields

    companion object {
        fun default(style: WorkoutStyle, unit: WeightUnit = WeightUnit.KG): StyleFormFields = when (style) {
            WorkoutStyle.TABATA -> TabataFields("20", "10", "8", "1", "60")
            WorkoutStyle.GREASE_THE_GROOVE -> GtgFields("", "5", "10", "30")
            WorkoutStyle.PYRAMID -> PyramidFields("", WorkoutStyleConfig.PyramidDirection.UP_DOWN, "2", "2", "10", "60")
            WorkoutStyle.DENSITY -> DensityFields("15", "")
            WorkoutStyle.STEP_LOADING -> when (unit) {
                WeightUnit.KG -> StepLoadingFields("", "20", "5", "5", "5", "", "60")
                WeightUnit.LBS -> StepLoadingFields("", "45", "10", "5", "5", "", "60")
            }
            WorkoutStyle.EMOM -> EmomFields("10", "3", "60")
            WorkoutStyle.FOLLOW_ALONG -> FollowAlongFields("15")
        }

        fun from(
            config: WorkoutStyleConfig,
            exercises: List<WorkoutExercise>,
            unit: WeightUnit = WeightUnit.KG,
        ): StyleFormFields = when (config) {
            is WorkoutStyleConfig.Tabata -> TabataFields(
                workSeconds = config.workSeconds.toString(),
                restSeconds = config.restSeconds.toString(),
                roundsPerCycle = config.roundsPerCycle.toString(),
                cycles = config.cycles.toString(),
                restBetweenCyclesSeconds = config.restBetweenCyclesSeconds.toString(),
                countdownSoundEnabled = config.countdownSoundEnabled,
            )
            is WorkoutStyleConfig.GreaseTheGroove -> GtgFields(
                exerciseName = config.exerciseName,
                exerciseId = exercises.firstOrNull()?.exerciseId,
                repsPerSet = config.repsPerSet.toString(),
                targetSetsPerDay = config.targetSetsPerDay.toString(),
                minRestMinutesBetweenSets = config.minRestMinutesBetweenSets.toString(),
            )
            is WorkoutStyleConfig.Pyramid -> PyramidFields(
                exerciseName = exercises.firstOrNull()?.name.orEmpty(),
                exerciseId = exercises.firstOrNull()?.exerciseId,
                direction = config.direction,
                startReps = config.startReps.toString(),
                stepReps = config.stepReps.toString(),
                peakReps = config.peakReps.toString(),
                restSeconds = config.restSeconds.toString(),
            )
            is WorkoutStyleConfig.Density -> DensityFields(
                durationMinutes = config.durationMinutes.toString(),
                targetRounds = config.targetRounds?.toString().orEmpty(),
            )
            is WorkoutStyleConfig.StepLoading -> StepLoadingFields(
                exerciseName = exercises.firstOrNull()?.name.orEmpty(),
                exerciseId = exercises.firstOrNull()?.exerciseId,
                startWeight = unit.formatValue(config.startWeightKg),
                stepWeight = unit.formatValue(config.stepWeightKg),
                setCount = config.setCount.toString(),
                repsPerSet = config.repsPerSet.toString(),
                deloadEverySessions = config.deloadEverySessions?.toString().orEmpty(),
                restSeconds = config.restSeconds.toString(),
            )
            is WorkoutStyleConfig.Emom -> EmomFields(
                repGoal = config.repGoal.toString(),
                rounds = config.rounds.toString(),
                restBetweenRoundsSeconds = config.restBetweenRoundsSeconds.toString(),
            )
            is WorkoutStyleConfig.FollowAlong -> FollowAlongFields(
                defaultRestSeconds = config.defaultRestSeconds.toString(),
            )
        }
    }
}

fun StyleFormFields.toStyleConfig(unit: WeightUnit = WeightUnit.KG): WorkoutStyleConfig = when (this) {
    is StyleFormFields.TabataFields -> toConfig()
    is StyleFormFields.GtgFields -> toConfig()
    is StyleFormFields.PyramidFields -> toConfig()
    is StyleFormFields.DensityFields -> toConfig()
    is StyleFormFields.StepLoadingFields -> toConfig(unit)
    is StyleFormFields.EmomFields -> toConfig()
    is StyleFormFields.FollowAlongFields -> toConfig()
}

private fun StyleFormFields.TabataFields.toConfig() = WorkoutStyleConfig.Tabata(
    workSeconds = workSeconds.toIntOrNull() ?: 20,
    restSeconds = restSeconds.toIntOrNull() ?: 10,
    roundsPerCycle = roundsPerCycle.toIntOrNull() ?: 8,
    cycles = cycles.toIntOrNull() ?: 1,
    restBetweenCyclesSeconds = restBetweenCyclesSeconds.toIntOrNull() ?: 60,
    countdownSoundEnabled = countdownSoundEnabled,
)

private fun StyleFormFields.GtgFields.toConfig() = WorkoutStyleConfig.GreaseTheGroove(
    exerciseName = exerciseName,
    repsPerSet = repsPerSet.toIntOrNull() ?: 5,
    targetSetsPerDay = targetSetsPerDay.toIntOrNull() ?: 10,
    minRestMinutesBetweenSets = minRestMinutesBetweenSets.toIntOrNull() ?: 30,
)

private fun StyleFormFields.PyramidFields.toConfig() = WorkoutStyleConfig.Pyramid(
    direction = direction,
    startReps = startReps.toIntOrNull() ?: 2,
    stepReps = stepReps.toIntOrNull() ?: 2,
    peakReps = peakReps.toIntOrNull() ?: 10,
    restSeconds = restSeconds.toIntOrNull() ?: 60,
)

private fun StyleFormFields.DensityFields.toConfig() = WorkoutStyleConfig.Density(
    durationMinutes = durationMinutes.toIntOrNull() ?: 15,
    targetRounds = targetRounds.toIntOrNull(),
)

private fun StyleFormFields.StepLoadingFields.toConfig(unit: WeightUnit) = WorkoutStyleConfig.StepLoading(
    startWeightKg = startWeight.toDoubleOrNull()?.let(unit::toKg) ?: 20.0,
    stepWeightKg = stepWeight.toDoubleOrNull()?.let(unit::toKg) ?: 5.0,
    setCount = setCount.toIntOrNull() ?: 5,
    repsPerSet = repsPerSet.toIntOrNull() ?: 5,
    deloadEverySessions = deloadEverySessions.toIntOrNull(),
    restSeconds = restSeconds.toIntOrNull() ?: 60,
)

private fun StyleFormFields.EmomFields.toConfig() = WorkoutStyleConfig.Emom(
    repGoal = repGoal.toIntOrNull() ?: 10,
    rounds = rounds.toIntOrNull() ?: 3,
    restBetweenRoundsSeconds = restBetweenRoundsSeconds.toIntOrNull() ?: 60,
)

private fun StyleFormFields.FollowAlongFields.toConfig() = WorkoutStyleConfig.FollowAlong(
    defaultRestSeconds = defaultRestSeconds.toIntOrNull() ?: 15,
)

/** Applies a library-picked exercise to the styles that target a single named exercise. */
fun StyleFormFields.withPickedExercise(name: String, exerciseId: Long?): StyleFormFields = when (this) {
    is StyleFormFields.GtgFields -> copy(exerciseName = name, exerciseId = exerciseId)
    is StyleFormFields.PyramidFields -> copy(exerciseName = name, exerciseId = exerciseId)
    is StyleFormFields.StepLoadingFields -> copy(exerciseName = name, exerciseId = exerciseId)
    else -> this
}

fun StyleFormFields.singleExerciseName(): String? = when (this) {
    is StyleFormFields.GtgFields -> exerciseName
    is StyleFormFields.PyramidFields -> exerciseName
    is StyleFormFields.StepLoadingFields -> exerciseName
    else -> null
}

fun StyleFormFields.toExercises(
    circuitExercises: List<CircuitExerciseField>,
    unit: WeightUnit = WeightUnit.KG,
): List<WorkoutExercise> = when (this) {
    // The styles made of a circuit of exercises.
    is StyleFormFields.TabataFields, is StyleFormFields.DensityFields, is StyleFormFields.EmomFields ->
        circuitExercises.mapIndexed { i, ex ->
            WorkoutExercise(order = i, name = ex.name, exerciseId = ex.exerciseId)
        }
    is StyleFormFields.GtgFields -> listOf(
        WorkoutExercise(order = 0, name = exerciseName, exerciseId = exerciseId, targetReps = repsPerSet.toIntOrNull()),
    )
    is StyleFormFields.PyramidFields -> listOf(WorkoutExercise(order = 0, name = exerciseName, exerciseId = exerciseId))
    is StyleFormFields.StepLoadingFields -> listOf(
        WorkoutExercise(
            order = 0,
            name = exerciseName,
            exerciseId = exerciseId,
            targetReps = repsPerSet.toIntOrNull(),
            targetWeightKg = startWeight.toDoubleOrNull()?.let(unit::toKg),
        ),
    )
    // Follow Along's real exercises come from WorkoutBuilderUiState.Loaded.followAlongSteps
    // (via List<FollowAlongStepField>.toWorkoutExercises()), not this generic circuit path.
    is StyleFormFields.FollowAlongFields -> emptyList()
}
