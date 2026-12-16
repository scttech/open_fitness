package com.scttech.android.kotlin.openfitness.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.scttech.android.kotlin.openfitness.R
import kotlinx.serialization.Serializable

@Serializable
data object ProfilePickerRoute

@Serializable
data object WorkoutsRoute

@Serializable
data object HistoryRoute

@Serializable
data object WeightRoute

@Serializable
data object BloodPressureRoute

@Serializable
data object StatsRoute

@Serializable
data object BadgesRoute

@Serializable
data object TemplateBrowserRoute

@Serializable
data object SelectWorkoutStyleRoute

@Serializable
data object SelectProgramTypeRoute

@Serializable
data class WorkoutBuilderRoute(val workoutId: Long = 0L, val newWorkoutStyle: String? = null)

@Serializable
data class WorkoutDetailRoute(val workoutId: Long)

@Serializable
data class ActiveSessionRoute(val workoutId: Long)

@Serializable
data class SessionDetailRoute(val sessionId: Long)

@Serializable
data object ExercisesRoute

@Serializable
data class ExerciseDetailRoute(val exerciseId: Long)

@Serializable
data class ExerciseBuilderRoute(val exerciseId: Long = 0L)

@Serializable
data object ProgramsRoute

@Serializable
data object StarterProgramsRoute

@Serializable
data object RunPlanRoute

@Serializable
data object RunStatsRoute

/** Builds a new running workout, or edits the saved one with [templateId]. */
@Serializable
data class RunWorkoutRoute(val templateId: Long = 0L)

@Serializable
data class ProgramBuilderRoute(val programId: Long = 0L)

@Serializable
data class ProgramDetailRoute(val programId: Long)

@Serializable
data class ProgramTestCheckInRoute(val programId: Long)

@Serializable
data class ProgramHistoryRoute(val programId: Long)

@Serializable
data class ActiveProgramSessionRoute(val programId: Long)

@Serializable
data object CalendarRoute

/**
 * [epochDay] is the day to pre-fill for a new event and [workoutId] a workout to pre-select (0 for
 * none); both are ignored when editing an existing [eventId].
 */
@Serializable
data class ScheduleEditorRoute(val eventId: Long = 0L, val epochDay: Int = 0, val workoutId: Long = 0L)

/** The Profile bottom-nav tab. */
@Serializable
data object ProfileTabRoute

@Serializable
data object MessageCenterRoute

/** Weight unit, appearance and timer preferences, nested under the Profile tab. */
@Serializable
data object SettingsRoute

enum class TopLevelDestination(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    PROGRAMS(R.string.programs, Icons.Filled.EmojiEvents),
    CALENDAR(R.string.calendar, Icons.Filled.CalendarMonth),
    WORKOUTS(R.string.workouts, Icons.Filled.FitnessCenter),
    EXERCISES(R.string.exercises, Icons.AutoMirrored.Filled.MenuBook),
    PROFILE(R.string.profile, Icons.Filled.Person),
}
