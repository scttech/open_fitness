package com.scttech.android.kotlin.openfitness.ui.common

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.Badge
import com.scttech.android.kotlin.openfitness.domain.model.BadgeCategory
import com.scttech.android.kotlin.openfitness.domain.model.ExerciseCategory
import com.scttech.android.kotlin.openfitness.domain.model.ExerciseEquipment
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.model.ProgramGoalType
import com.scttech.android.kotlin.openfitness.domain.model.RepStrategy
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import com.scttech.android.kotlin.openfitness.domain.model.SkinTone
import com.scttech.android.kotlin.openfitness.domain.model.SpeechCue
import com.scttech.android.kotlin.openfitness.domain.model.TemplateCategory
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyle
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyleConfig
import com.scttech.android.kotlin.openfitness.domain.record.ProgressMetric
import com.scttech.android.kotlin.openfitness.domain.record.RecordKind

// Display text for domain types. The domain layer holds no user-facing text; these map each value to its
// string resource, so screens, notifications and the widget all show the same, translatable label.

private val exerciseCategoryLabelResTable = mapOf(
    ExerciseCategory.CHEST to R.string.exercise_category_chest,
    ExerciseCategory.BACK to R.string.exercise_category_back,
    ExerciseCategory.SHOULDERS to R.string.exercise_category_shoulders,
    ExerciseCategory.ARMS to R.string.exercise_category_arms,
    ExerciseCategory.LEGS to R.string.exercise_category_legs,
    ExerciseCategory.CORE to R.string.exercise_category_core,
    ExerciseCategory.FULL_BODY to R.string.exercise_category_full_body,
    ExerciseCategory.CARDIO to R.string.exercise_category_cardio,
    ExerciseCategory.MOBILITY to R.string.exercise_category_mobility,
    ExerciseCategory.MARTIAL_ARTS to R.string.exercise_category_martial_arts,
)

@get:StringRes
val ExerciseCategory.labelRes: Int
    get() = exerciseCategoryLabelResTable.getValue(this)

private val exerciseEquipmentLabelResTable = mapOf(
    ExerciseEquipment.BODYWEIGHT to R.string.equipment_bodyweight,
    ExerciseEquipment.BARBELL to R.string.equipment_barbell,
    ExerciseEquipment.DUMBBELL to R.string.equipment_dumbbell,
    ExerciseEquipment.KETTLEBELL to R.string.equipment_kettlebell,
    ExerciseEquipment.MACE to R.string.equipment_mace,
    ExerciseEquipment.MACHINE to R.string.equipment_machine,
    ExerciseEquipment.BAND to R.string.equipment_band,
    ExerciseEquipment.GRAPPLING_DUMMY to R.string.equipment_grappling_dummy,
    ExerciseEquipment.CARDIO_MACHINE to R.string.equipment_cardio_machine,
    ExerciseEquipment.OTHER to R.string.equipment_other,
)

@get:StringRes
val ExerciseEquipment.labelRes: Int
    get() = exerciseEquipmentLabelResTable.getValue(this)

@get:StringRes
val BadgeCategory.labelRes: Int
    get() = when (this) {
        BadgeCategory.WORKOUTS -> R.string.badge_category_workouts
        BadgeCategory.PROGRAMS -> R.string.badge_category_programs
        BadgeCategory.BODY -> R.string.badge_category_body
        BadgeCategory.STREAKS -> R.string.badge_category_streaks
        BadgeCategory.RECORDS -> R.string.badge_category_records
        BadgeCategory.RUNNING_BESTS -> R.string.badge_category_running_bests
        BadgeCategory.RUNNING_CONSISTENCY -> R.string.badge_category_running_consistency
        BadgeCategory.RUNNING_TRAINING -> R.string.badge_category_running_training
        BadgeCategory.RUNNING_DISTANCE -> R.string.badge_category_running_distance
    }

private val badgeLabelResTable = mapOf(
    Badge.FIRST_WORKOUT to R.string.badge_first_workout,
    Badge.WORKOUTS_10 to R.string.badge_workouts_10,
    Badge.WORKOUTS_25 to R.string.badge_workouts_25,
    Badge.WORKOUTS_50 to R.string.badge_workouts_50,
    Badge.WORKOUTS_100 to R.string.badge_workouts_100,
    Badge.STYLE_SAMPLER to R.string.badge_style_sampler,
    Badge.FIRST_PROGRAM to R.string.badge_first_program,
    Badge.FIRST_TEST to R.string.badge_first_test,
    Badge.FIRST_PROGRAM_SESSION to R.string.badge_first_program_session,
    Badge.PROGRAM_SESSIONS_10 to R.string.badge_program_sessions_10,
    Badge.PROGRAM_SESSIONS_25 to R.string.badge_program_sessions_25,
    Badge.PROGRAM_COMPLETE_1 to R.string.badge_program_complete_1,
    Badge.PROGRAM_COMPLETE_3 to R.string.badge_program_complete_3,
    Badge.FIRST_WEIGHT_ENTRY to R.string.badge_first_weight_entry,
    Badge.FIRST_BLOOD_PRESSURE_ENTRY to R.string.badge_first_blood_pressure_entry,
    Badge.BLOOD_PRESSURE_DAYS_7 to R.string.badge_blood_pressure_days_7,
    Badge.BLOOD_PRESSURE_DAYS_30 to R.string.badge_blood_pressure_days_30,
    Badge.DAY_STREAK_3 to R.string.badge_day_streak_3,
    Badge.DAY_STREAK_7 to R.string.badge_day_streak_7,
    Badge.WEEK_STREAK_4 to R.string.badge_week_streak_4,
    Badge.WEEK_STREAK_8 to R.string.badge_week_streak_8,
    Badge.WEEK_STREAK_12 to R.string.badge_week_streak_12,
    Badge.FIRST_PERSONAL_RECORD to R.string.badge_first_personal_record,
    Badge.PERSONAL_RECORDS_10 to R.string.badge_personal_records_10,
    Badge.PERSONAL_RECORDS_25 to R.string.badge_personal_records_25,
    Badge.FASTEST_MILE to R.string.badge_fastest_mile,
    Badge.FASTEST_FIVE_K to R.string.badge_fastest_five_k,
    Badge.FASTEST_TEN_K to R.string.badge_fastest_ten_k,
    Badge.FASTEST_HALF_MARATHON to R.string.badge_fastest_half_marathon,
    Badge.FASTEST_MARATHON to R.string.badge_fastest_marathon,
    Badge.RUN_WEEK_STREAK_4 to R.string.badge_run_week_streak_4,
    Badge.RUN_WEEK_STREAK_12 to R.string.badge_run_week_streak_12,
    Badge.RUN_WEEK_STREAK_26 to R.string.badge_run_week_streak_26,
    Badge.FIRST_RUN to R.string.badge_first_run,
    Badge.RUNS_10 to R.string.badge_runs_10,
    Badge.RUNS_50 to R.string.badge_runs_50,
    Badge.RUNS_100 to R.string.badge_runs_100,
    Badge.RUN_MILES_50 to R.string.badge_run_miles_50,
    Badge.RUN_MILES_100 to R.string.badge_run_miles_100,
    Badge.RUN_MILES_500 to R.string.badge_run_miles_500,
    Badge.RUN_MILES_1000 to R.string.badge_run_miles_1000,
    Badge.LONG_RUN_10 to R.string.badge_long_run_10,
    Badge.LONG_RUN_20 to R.string.badge_long_run_20,
)

@get:StringRes
val Badge.labelRes: Int
    get() = badgeLabelResTable.getValue(this)

private val badgeDescriptionResTable = mapOf(
    Badge.FIRST_WORKOUT to R.string.badge_first_workout_description,
    Badge.WORKOUTS_10 to R.string.badge_workouts_10_description,
    Badge.WORKOUTS_25 to R.string.badge_workouts_25_description,
    Badge.WORKOUTS_50 to R.string.badge_workouts_50_description,
    Badge.WORKOUTS_100 to R.string.badge_workouts_100_description,
    Badge.STYLE_SAMPLER to R.string.badge_style_sampler_description,
    Badge.FIRST_PROGRAM to R.string.badge_first_program_description,
    Badge.FIRST_TEST to R.string.badge_first_test_description,
    Badge.FIRST_PROGRAM_SESSION to R.string.badge_first_program_session_description,
    Badge.PROGRAM_SESSIONS_10 to R.string.badge_program_sessions_10_description,
    Badge.PROGRAM_SESSIONS_25 to R.string.badge_program_sessions_25_description,
    Badge.PROGRAM_COMPLETE_1 to R.string.badge_program_complete_1_description,
    Badge.PROGRAM_COMPLETE_3 to R.string.badge_program_complete_3_description,
    Badge.FIRST_WEIGHT_ENTRY to R.string.badge_first_weight_entry_description,
    Badge.FIRST_BLOOD_PRESSURE_ENTRY to R.string.badge_first_blood_pressure_entry_description,
    Badge.BLOOD_PRESSURE_DAYS_7 to R.string.badge_blood_pressure_days_7_description,
    Badge.BLOOD_PRESSURE_DAYS_30 to R.string.badge_blood_pressure_days_30_description,
    Badge.DAY_STREAK_3 to R.string.badge_day_streak_3_description,
    Badge.DAY_STREAK_7 to R.string.badge_day_streak_7_description,
    Badge.WEEK_STREAK_4 to R.string.badge_week_streak_4_description,
    Badge.WEEK_STREAK_8 to R.string.badge_week_streak_8_description,
    Badge.WEEK_STREAK_12 to R.string.badge_week_streak_12_description,
    Badge.FIRST_PERSONAL_RECORD to R.string.badge_first_personal_record_description,
    Badge.PERSONAL_RECORDS_10 to R.string.badge_personal_records_10_description,
    Badge.PERSONAL_RECORDS_25 to R.string.badge_personal_records_25_description,
    Badge.FASTEST_MILE to R.string.badge_fastest_mile_description,
    Badge.FASTEST_FIVE_K to R.string.badge_fastest_five_k_description,
    Badge.FASTEST_TEN_K to R.string.badge_fastest_ten_k_description,
    Badge.FASTEST_HALF_MARATHON to R.string.badge_fastest_half_marathon_description,
    Badge.FASTEST_MARATHON to R.string.badge_fastest_marathon_description,
    Badge.RUN_WEEK_STREAK_4 to R.string.badge_run_week_streak_4_description,
    Badge.RUN_WEEK_STREAK_12 to R.string.badge_run_week_streak_12_description,
    Badge.RUN_WEEK_STREAK_26 to R.string.badge_run_week_streak_26_description,
    Badge.FIRST_RUN to R.string.badge_first_run_description,
    Badge.RUNS_10 to R.string.badge_runs_10_description,
    Badge.RUNS_50 to R.string.badge_runs_50_description,
    Badge.RUNS_100 to R.string.badge_runs_100_description,
    Badge.RUN_MILES_50 to R.string.badge_run_miles_50_description,
    Badge.RUN_MILES_100 to R.string.badge_run_miles_100_description,
    Badge.RUN_MILES_500 to R.string.badge_run_miles_500_description,
    Badge.RUN_MILES_1000 to R.string.badge_run_miles_1000_description,
    Badge.LONG_RUN_10 to R.string.badge_long_run_10_description,
    Badge.LONG_RUN_20 to R.string.badge_long_run_20_description,
)

@get:StringRes
val Badge.descriptionRes: Int
    get() = badgeDescriptionResTable.getValue(this)

@get:StringRes
val SpeechCue.labelRes: Int
    get() = when (this) {
        SpeechCue.EXERCISE -> R.string.speech_cue_exercise
        SpeechCue.REST -> R.string.speech_cue_rest
        SpeechCue.HALFWAY -> R.string.speech_cue_halfway
        SpeechCue.ALMOST_THERE -> R.string.speech_cue_almost_there
        SpeechCue.WORKOUT_COMPLETE -> R.string.speech_cue_workout_complete
    }

@get:StringRes
val WorkoutStyle.labelRes: Int
    get() = when (this) {
        WorkoutStyle.TABATA -> R.string.workout_style_tabata
        WorkoutStyle.GREASE_THE_GROOVE -> R.string.workout_style_grease_the_groove
        WorkoutStyle.PYRAMID -> R.string.workout_style_pyramid
        WorkoutStyle.DENSITY -> R.string.workout_style_density
        WorkoutStyle.STEP_LOADING -> R.string.workout_style_step_loading
        WorkoutStyle.EMOM -> R.string.workout_style_emom
        WorkoutStyle.FOLLOW_ALONG -> R.string.workout_style_follow_along
    }

@get:StringRes
val WorkoutStyle.descriptionRes: Int
    get() = when (this) {
        WorkoutStyle.TABATA -> R.string.workout_style_tabata_description
        WorkoutStyle.GREASE_THE_GROOVE -> R.string.workout_style_grease_the_groove_description
        WorkoutStyle.PYRAMID -> R.string.workout_style_pyramid_description
        WorkoutStyle.DENSITY -> R.string.workout_style_density_description
        WorkoutStyle.STEP_LOADING -> R.string.workout_style_step_loading_description
        WorkoutStyle.EMOM -> R.string.workout_style_emom_description
        WorkoutStyle.FOLLOW_ALONG -> R.string.workout_style_follow_along_description
    }

private val templateCategoryLabelResTable = mapOf(
    TemplateCategory.BONE_HEALTH to R.string.template_category_bone_health,
    TemplateCategory.FAT_LOSS to R.string.template_category_fat_loss,
    TemplateCategory.MUSCLE_GAIN to R.string.template_category_muscle_gain,
    TemplateCategory.STRENGTH to R.string.template_category_strength,
    TemplateCategory.CONDITIONING to R.string.template_category_conditioning,
    TemplateCategory.MARTIAL_ARTS to R.string.template_category_martial_arts,
    TemplateCategory.MOBILITY to R.string.template_category_mobility,
    TemplateCategory.BACK_POSTURE to R.string.template_category_back_posture,
    TemplateCategory.BALANCE_AGING to R.string.template_category_balance_aging,
    TemplateCategory.GENERAL to R.string.template_category_general,
)

@get:StringRes
val TemplateCategory.labelRes: Int
    get() = templateCategoryLabelResTable.getValue(this)

private val templateCategoryDescriptionResTable = mapOf(
    TemplateCategory.BONE_HEALTH to R.string.template_category_bone_health_description,
    TemplateCategory.FAT_LOSS to R.string.template_category_fat_loss_description,
    TemplateCategory.MUSCLE_GAIN to R.string.template_category_muscle_gain_description,
    TemplateCategory.STRENGTH to R.string.template_category_strength_description,
    TemplateCategory.CONDITIONING to R.string.template_category_conditioning_description,
    TemplateCategory.MARTIAL_ARTS to R.string.template_category_martial_arts_description,
    TemplateCategory.MOBILITY to R.string.template_category_mobility_description,
    TemplateCategory.BACK_POSTURE to R.string.template_category_back_posture_description,
    TemplateCategory.BALANCE_AGING to R.string.template_category_balance_aging_description,
    TemplateCategory.GENERAL to R.string.template_category_general_description,
)

@get:StringRes
val TemplateCategory.descriptionRes: Int
    get() = templateCategoryDescriptionResTable.getValue(this)

@get:StringRes
val RepStrategy.labelRes: Int
    get() = when (this) {
        RepStrategy.PERCENTAGE_LADDER -> R.string.rep_strategy_percentage_ladder
        RepStrategy.STRAIGHT_SETS -> R.string.rep_strategy_straight_sets
        RepStrategy.AMRAP_FINISHER -> R.string.rep_strategy_amrap_finisher
        RepStrategy.CUSTOM_MANUAL -> R.string.rep_strategy_custom_manual
    }

@get:StringRes
val RepStrategy.descriptionRes: Int
    get() = when (this) {
        RepStrategy.PERCENTAGE_LADDER -> R.string.rep_strategy_percentage_ladder_description
        RepStrategy.STRAIGHT_SETS -> R.string.rep_strategy_straight_sets_description
        RepStrategy.AMRAP_FINISHER -> R.string.rep_strategy_amrap_finisher_description
        RepStrategy.CUSTOM_MANUAL -> R.string.rep_strategy_custom_manual_description
    }

@get:StringRes
val SkinTone.labelRes: Int
    get() = when (this) {
        SkinTone.ORIGINAL -> R.string.skin_tone_original
        SkinTone.LIGHT -> R.string.skin_tone_light
        SkinTone.FAIR -> R.string.skin_tone_fair
        SkinTone.MEDIUM -> R.string.skin_tone_medium
        SkinTone.TAN -> R.string.skin_tone_tan
        SkinTone.BROWN -> R.string.skin_tone_brown
        SkinTone.DARK -> R.string.skin_tone_dark
    }

@get:StringRes
val ModelGender.labelRes: Int
    get() = when (this) {
        ModelGender.MALE -> R.string.model_gender_male
        ModelGender.FEMALE -> R.string.model_gender_female
    }

@get:StringRes
val ScheduledEventKind.labelRes: Int
    get() = when (this) {
        ScheduledEventKind.WORKOUT -> R.string.event_kind_workout
        ScheduledEventKind.PROGRAM_SESSION -> R.string.event_kind_program_session
        ScheduledEventKind.PROGRAM_TEST -> R.string.event_kind_program_test
        ScheduledEventKind.CUSTOM -> R.string.event_kind_custom
    }

@get:StringRes
val WeightUnit.nameRes: Int
    get() = when (this) {
        WeightUnit.KG -> R.string.weight_unit_kg
        WeightUnit.LBS -> R.string.weight_unit_lbs
    }

@get:StringRes
val RecordKind.labelRes: Int
    get() = when (this) {
        RecordKind.MOST_REPS -> R.string.record_kind_most_reps
        RecordKind.HEAVIEST_WEIGHT -> R.string.record_kind_heaviest_weight
        RecordKind.ESTIMATED_ONE_REP_MAX -> R.string.record_kind_estimated_one_rep_max
    }

@get:StringRes
val ProgressMetric.labelRes: Int
    get() = when (this) {
        ProgressMetric.BEST_SET_REPS -> R.string.progress_metric_best_set_reps
        ProgressMetric.TOTAL_REPS -> R.string.progress_metric_total_reps
        ProgressMetric.ESTIMATED_ONE_REP_MAX -> R.string.progress_metric_estimated_one_rep_max
        ProgressMetric.TOP_WEIGHT -> R.string.progress_metric_top_weight
        ProgressMetric.VOLUME -> R.string.progress_metric_volume
    }

/** The goal's unit on its own, for headings and field labels: "reps", "seconds". */
@get:StringRes
val ProgramGoalType.unitRes: Int
    get() = when (this) {
        ProgramGoalType.REPS -> R.string.goal_unit_reps
        ProgramGoalType.DURATION_SECONDS -> R.string.goal_unit_seconds
        ProgramGoalType.DISTANCE_METERS -> R.string.goal_unit_meters
    }

/** An amount of the goal's unit, "1 rep" or "12 reps"; format with the amount as both count and argument. */
@get:PluralsRes
val ProgramGoalType.amountRes: Int
    get() = when (this) {
        ProgramGoalType.REPS -> R.plurals.goal_amount_reps
        ProgramGoalType.DURATION_SECONDS -> R.plurals.goal_amount_seconds
        ProgramGoalType.DISTANCE_METERS -> R.plurals.goal_amount_meters
    }

/** [amount] of this goal's unit, e.g. "12 reps". */
@Composable
@ReadOnlyComposable
fun ProgramGoalType.amount(amount: Int): String = pluralStringResource(amountRes, amount, amount)

/** "Chest · Barbell": an exercise's category and equipment, as shown under its name. */
@Composable
@ReadOnlyComposable
fun categoryAndEquipment(category: ExerciseCategory, equipment: ExerciseEquipment): String =
    stringResource(R.string.dot_separated, stringResource(category.labelRes), stringResource(equipment.labelRes))

@get:StringRes
val WorkoutStyleConfig.PyramidDirection.labelRes: Int
    get() = when (this) {
        WorkoutStyleConfig.PyramidDirection.UP -> R.string.pyramid_up
        WorkoutStyleConfig.PyramidDirection.DOWN -> R.string.pyramid_down
        WorkoutStyleConfig.PyramidDirection.UP_DOWN -> R.string.pyramid_up_down
    }
