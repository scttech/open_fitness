package com.scttech.android.kotlin.openfitness.domain.template

import com.scttech.android.kotlin.openfitness.domain.model.TemplateCategory
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutExercise
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyle
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyleConfig
import kotlinx.datetime.Instant

/**
 * Ready-to-use example workouts seeded on first launch: a few per training style, plus
 * goal-focused routines. Each is filed under a [TemplateCategory] for the template browser.
 */
object StarterTemplates {

    fun all(): List<Workout> = protocolTemplates() + StarterGoalTemplates.all()

    /** The browser category for a template [name]; anything unrecognised falls under General. */
    fun categoryOf(name: String): TemplateCategory = CATEGORY_BY_NAME[name] ?: TemplateCategory.GENERAL

    private val CATEGORY_BY_NAME: Map<String, TemplateCategory> by lazy {
        buildMap {
            put("Classic Tabata Squats", TemplateCategory.CONDITIONING)
            put("Tabata Full-Body Circuit", TemplateCategory.FAT_LOSS)
            put("Daily Pull-Up Grease", TemplateCategory.STRENGTH)
            put("Push-Up Endurance Grease", TemplateCategory.STRENGTH)
            put("Kettlebell Swing Pyramid", TemplateCategory.CONDITIONING)
            put("Burpee Ascending Pyramid", TemplateCategory.CONDITIONING)
            put("15-Minute Density Circuit", TemplateCategory.FAT_LOSS)
            put("20-Minute Density Row & Carry", TemplateCategory.CONDITIONING)
            put("Barbell Squat Step-Loading", TemplateCategory.STRENGTH)
            put("Deadlift Step-Loading", TemplateCategory.STRENGTH)
            put("Full-Body EMOM", TemplateCategory.FAT_LOSS)
            putAll(StarterGoalTemplates.categories())
        }
    }

    private fun protocolTemplates(): List<Workout> = listOf(
        Workout(
            profileId = null,
            name = "Classic Tabata Squats",
            style = WorkoutStyle.TABATA,
            styleConfig = WorkoutStyleConfig.Tabata(
                workSeconds = 20,
                restSeconds = 10,
                roundsPerCycle = 8,
                cycles = 1,
                restBetweenCyclesSeconds = 10,
            ),
            exercises = listOf(WorkoutExercise(order = 0, name = "Bodyweight Squat")),
            notes = "The original Tabata protocol: 20s all-out, 10s rest, 8 rounds.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Tabata Full-Body Circuit",
            style = WorkoutStyle.TABATA,
            styleConfig = WorkoutStyleConfig.Tabata(
                workSeconds = 20,
                restSeconds = 10,
                roundsPerCycle = 4,
                cycles = 1,
                restBetweenCyclesSeconds = 60,
            ),
            exercises = listOf(
                WorkoutExercise(order = 0, name = ExerciseNames.PUSH_UP),
                WorkoutExercise(order = 1, name = ExerciseNames.AIR_SQUAT),
                WorkoutExercise(order = 2, name = "Mountain Climber"),
                WorkoutExercise(order = 3, name = ExerciseNames.PLANK),
            ),
            notes = "4 exercises per round, 20s work / 10s rest between exercises, 60s rest between rounds, 4 rounds.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Daily Pull-Up Grease",
            style = WorkoutStyle.GREASE_THE_GROOVE,
            styleConfig = WorkoutStyleConfig.GreaseTheGroove(
                exerciseName = "Pull-Up",
                repsPerSet = 5,
                targetSetsPerDay = 10,
                minRestMinutesBetweenSets = 30,
            ),
            exercises = listOf(WorkoutExercise(order = 0, name = "Pull-Up", targetReps = 5)),
            notes = "5 easy reps, ~10 times a day, well short of failure.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Push-Up Endurance Grease",
            style = WorkoutStyle.GREASE_THE_GROOVE,
            styleConfig = WorkoutStyleConfig.GreaseTheGroove(
                exerciseName = ExerciseNames.PUSH_UP,
                repsPerSet = 10,
                targetSetsPerDay = 8,
                minRestMinutesBetweenSets = 20,
            ),
            exercises = listOf(WorkoutExercise(order = 0, name = ExerciseNames.PUSH_UP, targetReps = 10)),
            notes = "10 submaximal reps spread across the day.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Kettlebell Swing Pyramid",
            style = WorkoutStyle.PYRAMID,
            styleConfig = WorkoutStyleConfig.Pyramid(
                direction = WorkoutStyleConfig.PyramidDirection.UP_DOWN,
                startReps = 2,
                stepReps = 2,
                peakReps = 10,
            ),
            exercises = listOf(WorkoutExercise(order = 0, name = ExerciseNames.KETTLEBELL_SWING)),
            notes = "2-4-6-8-10-8-6-4-2 reps, resting as needed between sets.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Burpee Ascending Pyramid",
            style = WorkoutStyle.PYRAMID,
            styleConfig = WorkoutStyleConfig.Pyramid(
                direction = WorkoutStyleConfig.PyramidDirection.UP,
                startReps = 1,
                stepReps = 1,
                peakReps = 10,
            ),
            exercises = listOf(WorkoutExercise(order = 0, name = ExerciseNames.BURPEE)),
            notes = "Climb 1 rep at a time up to 10.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "15-Minute Density Circuit",
            style = WorkoutStyle.DENSITY,
            styleConfig = WorkoutStyleConfig.Density(durationMinutes = 15, targetRounds = null),
            exercises = listOf(
                WorkoutExercise(order = 0, name = ExerciseNames.AIR_SQUAT, targetReps = 10),
                WorkoutExercise(order = 1, name = ExerciseNames.PUSH_UP, targetReps = 10),
                WorkoutExercise(order = 2, name = "Sit-Up", targetReps = 10),
            ),
            notes = "As many quality rounds as possible in 15 minutes.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "20-Minute Density Row & Carry",
            style = WorkoutStyle.DENSITY,
            styleConfig = WorkoutStyleConfig.Density(durationMinutes = 20, targetRounds = 8),
            exercises = listOf(
                WorkoutExercise(order = 0, name = "Row (Erg/Rower)", targetReps = 10),
                WorkoutExercise(order = 1, name = "Farmer's Carry", targetDistanceMeters = 40.0),
            ),
            notes = "Target 8 rounds in 20 minutes.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Barbell Squat Step-Loading",
            style = WorkoutStyle.STEP_LOADING,
            styleConfig = WorkoutStyleConfig.StepLoading(
                startWeightKg = 40.0,
                stepWeightKg = 10.0,
                setCount = 5,
                repsPerSet = 5,
                deloadEverySessions = 4,
            ),
            exercises = listOf(WorkoutExercise(order = 0, name = "Back Squat", targetReps = 5)),
            notes = "5 sets of 5, adding 10kg each set; deload every 4th session.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Deadlift Step-Loading",
            style = WorkoutStyle.STEP_LOADING,
            styleConfig = WorkoutStyleConfig.StepLoading(
                startWeightKg = 60.0,
                stepWeightKg = 15.0,
                setCount = 4,
                repsPerSet = 3,
                deloadEverySessions = null,
            ),
            exercises = listOf(WorkoutExercise(order = 0, name = ExerciseNames.DEADLIFT, targetReps = 3)),
            notes = "4 sets of 3, adding 15kg each set.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Full-Body EMOM",
            style = WorkoutStyle.EMOM,
            styleConfig = WorkoutStyleConfig.Emom(repGoal = 12, rounds = 4, restBetweenRoundsSeconds = 30),
            exercises = listOf(
                WorkoutExercise(order = 0, name = ExerciseNames.KETTLEBELL_SWING),
                WorkoutExercise(order = 1, name = ExerciseNames.PUSH_UP),
                WorkoutExercise(order = 2, name = ExerciseNames.AIR_SQUAT),
            ),
            notes = "Every minute on the minute: hit 12 reps of each exercise, rest what's left, 4 rounds through.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Bodyweight Follow Along",
            style = WorkoutStyle.FOLLOW_ALONG,
            styleConfig = WorkoutStyleConfig.FollowAlong(defaultRestSeconds = 15),
            exercises = followAlongSequence(
                "Jumping Jack" to 40, REST to 15,
                ExerciseNames.PUSH_UP to 40, REST to 15,
                ExerciseNames.AIR_SQUAT to 40, REST to 15,
                "Mountain Climber" to 40, REST to 15,
                ExerciseNames.PLANK to 40, REST to 15,
                ExerciseNames.BURPEE to 40, REST to 20,
                ExerciseNames.LUNGE to 40, REST to 15,
                "Bicycle Crunch" to 40,
            ),
            notes = "No equipment needed - work through each move for 40s, with rest wherever it's placed.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Dumbbell Follow Along",
            style = WorkoutStyle.FOLLOW_ALONG,
            styleConfig = WorkoutStyleConfig.FollowAlong(defaultRestSeconds = 15),
            exercises = followAlongSequence(
                ExerciseNames.GOBLET_SQUAT to 40, REST to 15,
                ExerciseNames.DUMBBELL_SHOULDER_PRESS to 40, REST to 15,
                "Single-Arm Dumbbell Row" to 40, REST to 15,
                "Dumbbell Bicep Curl" to 40, REST to 15,
                "Dumbbell Fly" to 40, REST to 15,
                "Dumbbell Shrug" to 40,
            ),
            notes = "A pair of dumbbells, one move at a time.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Single Kettlebell Follow Along",
            style = WorkoutStyle.FOLLOW_ALONG,
            styleConfig = WorkoutStyleConfig.FollowAlong(defaultRestSeconds = 15),
            exercises = followAlongSequence(
                ExerciseNames.KETTLEBELL_SWING to 40, REST to 15,
                ExerciseNames.GOBLET_SQUAT to 40, REST to 15,
                "Kettlebell Clean" to 40, REST to 15,
                "Turkish Get-Up" to 60, REST to 20,
                "Kettlebell Snatch" to 40, REST to 15,
                "Clean and Press" to 40,
            ),
            notes = "Just one kettlebell - Turkish Get-Up runs longer since it's a slower, more technical move.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
        Workout(
            profileId = null,
            name = "Steel Mace Follow Along",
            style = WorkoutStyle.FOLLOW_ALONG,
            styleConfig = WorkoutStyleConfig.FollowAlong(defaultRestSeconds = 15),
            exercises = followAlongSequence(
                "Mace 360 Swing" to 40, REST to 15,
                "Mace 10-to-2 Swing" to 40, REST to 15,
                "Mace Squat" to 40, REST to 15,
                "Mace Front Raise (Around the World)" to 40, REST to 15,
                "Mace 360 Swing" to 40, REST to 15,
                "Mace 10-to-2 Swing" to 40,
            ),
            notes = "One mace, both sides - the swings repeat a second time to cover the other side.",
            isTemplate = true,
            createdAt = TEMPLATE_EPOCH,
        ),
    )

    /** Builds an ordered Follow Along exercise list from (name, seconds) pairs - "Rest" names become rest steps. */
    internal fun followAlongSequence(vararg steps: Pair<String, Int>): List<WorkoutExercise> =
        steps.mapIndexed { index, (name, seconds) ->
            val isRest = name == REST
            WorkoutExercise(order = index, name = name, targetDurationSeconds = seconds, isRest = isRest)
        }

    private val TEMPLATE_EPOCH = Instant.fromEpochMilliseconds(0L)
}

/** Marks a rest step in [StarterTemplates.followAlongSequence]: `ExerciseNames.PUSH_UP to 40, REST to 15`. */
internal const val REST = WorkoutExercise.REST_STEP_NAME
