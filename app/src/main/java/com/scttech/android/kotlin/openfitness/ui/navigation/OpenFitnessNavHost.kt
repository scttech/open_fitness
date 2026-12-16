package com.scttech.android.kotlin.openfitness.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.scttech.android.kotlin.openfitness.ui.badges.BadgesRoute as BadgesRouteScreen
import com.scttech.android.kotlin.openfitness.ui.bloodpressure.BloodPressureRoute as BloodPressureRouteScreen
import com.scttech.android.kotlin.openfitness.ui.calendar.CalendarRoute as CalendarRouteScreen
import com.scttech.android.kotlin.openfitness.ui.calendar.ScheduleEditorRoute as ScheduleEditorRouteScreen
import com.scttech.android.kotlin.openfitness.ui.exercise.builder.ExerciseBuilderRoute as ExerciseBuilderRouteScreen
import com.scttech.android.kotlin.openfitness.ui.exercise.detail.ExerciseDetailRoute as ExerciseDetailRouteScreen
import com.scttech.android.kotlin.openfitness.ui.exercise.list.ExerciseListRoute as ExerciseListRouteScreen
import com.scttech.android.kotlin.openfitness.ui.history.HistoryRoute as HistoryRouteScreen
import com.scttech.android.kotlin.openfitness.ui.messages.MessageCenterRoute as MessageCenterRouteScreen
import com.scttech.android.kotlin.openfitness.ui.profile.ProfileRoute as ProfileRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.builder.ProgramBuilderRoute as ProgramBuilderRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.detail.ProgramDetailRoute as ProgramDetailRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.history.ProgramHistoryRoute as ProgramHistoryRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.list.ProgramListRoute as ProgramListRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.list.SelectProgramTypeRoute as SelectProgramTypeRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.session.ActiveProgramSessionRoute as ActiveProgramSessionRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.starter.StarterProgramsRoute as StarterProgramsRouteScreen
import com.scttech.android.kotlin.openfitness.ui.program.testcheckin.ProgramTestCheckInRoute as ProgramTestCheckInRouteScreen
import com.scttech.android.kotlin.openfitness.ui.running.RunPlanRoute as RunPlanRouteScreen
import com.scttech.android.kotlin.openfitness.ui.running.RunStatsRoute as RunStatsRouteScreen
import com.scttech.android.kotlin.openfitness.ui.running.RunWorkoutRoute as RunWorkoutRouteScreen
import com.scttech.android.kotlin.openfitness.ui.session.ActiveSessionRoute as ActiveSessionRouteScreen
import com.scttech.android.kotlin.openfitness.ui.settings.ProfileHomeRoute as ProfileHomeRouteScreen
import com.scttech.android.kotlin.openfitness.ui.settings.SettingsRoute as SettingsRouteScreen
import com.scttech.android.kotlin.openfitness.ui.stats.StatsRoute as StatsRouteScreen
import com.scttech.android.kotlin.openfitness.ui.weight.WeightRoute as WeightRouteScreen
import com.scttech.android.kotlin.openfitness.ui.workout.builder.WorkoutBuilderRoute as WorkoutBuilderRouteScreen
import com.scttech.android.kotlin.openfitness.ui.workout.detail.WorkoutDetailRoute as WorkoutDetailRouteScreen
import com.scttech.android.kotlin.openfitness.ui.workout.list.SelectWorkoutStyleRoute as SelectWorkoutStyleRouteScreen
import com.scttech.android.kotlin.openfitness.ui.workout.list.WorkoutListRoute as WorkoutListRouteScreen
import com.scttech.android.kotlin.openfitness.ui.workout.templates.TemplateBrowserRoute as TemplateBrowserRouteScreen
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun OpenFitnessNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    ) {
    NavHost(
        navController = navController,
        startDestination = ProfilePickerRoute,
        modifier = modifier,
    ) {
        composable<ProfilePickerRoute> {
            ProfileRouteScreen(
                onProfileSelected = {
                    navController.navigate(WorkoutsRoute) {
                        popUpTo(ProfilePickerRoute) { inclusive = true }
                    }
                },
            )
        }

        composable<WorkoutsRoute> {
            WorkoutListRouteScreen(
                onWorkoutClick = { id -> navController.navigate(WorkoutDetailRoute(id)) },
                onNewWorkout = { navController.navigate(SelectWorkoutStyleRoute) },
                onBrowseTemplates = { navController.navigate(TemplateBrowserRoute) },
                onRunWorkoutClick = { navController.navigate(RunWorkoutRoute(it)) },
            )
        }

        composable<SelectWorkoutStyleRoute> {
            SelectWorkoutStyleRouteScreen(
                onStyleSelected = { style ->
                    navController.popBackStack()
                    navController.navigate(WorkoutBuilderRoute(newWorkoutStyle = style.name))
                },
                onRunningSelected = {
                    navController.popBackStack()
                    navController.navigate(RunWorkoutRoute())
                },
                onBackClick = { navController.popBackStack() },
            )
        }

        composable<HistoryRoute> { HistoryRouteScreen(
            onBackClick = { navController.popBackStack() },
        ) }
        composable<WeightRoute> { WeightRouteScreen(
            onBackClick = { navController.popBackStack() },
        ) }
        composable<BloodPressureRoute> { BloodPressureRouteScreen(
            onBackClick = { navController.popBackStack() },
        ) }
        composable<StatsRoute> { StatsRouteScreen(
            onRunningStats = { navController.navigate(RunStatsRoute) },
            onBackClick = { navController.popBackStack() },
        ) }

        composable<TemplateBrowserRoute> {
            TemplateBrowserRouteScreen(
                onBackClick = { navController.popBackStack() },
                onWorkoutAdded = { id ->
                    navController.popBackStack()
                    navController.navigate(WorkoutDetailRoute(id))
                },
            )
        }

        composable<WorkoutBuilderRoute> {
            WorkoutBuilderRouteScreen(
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<WorkoutDetailRoute> {
            WorkoutDetailRouteScreen(
                onBackClick = { navController.popBackStack() },
                onEditClick = { id -> navController.navigate(WorkoutBuilderRoute(workoutId = id)) },
                onStartSession = { id -> navController.navigate(ActiveSessionRoute(id)) },
                onScheduleClick = { id ->
                    navController.navigate(
                        ScheduleEditorRoute(
                            epochDay = Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays(),
                            workoutId = id,
                        ),
                    )
                },
                onExerciseClick = { id -> navController.navigate(ExerciseDetailRoute(id)) },
                onDeleted = { navController.popBackStack() },
            )
        }

        composable<ActiveSessionRoute> {
            ActiveSessionRouteScreen(
                onBackClick = { navController.popBackStack() },
                onFinished = { navController.popBackStack() },
                onExerciseClick = { id -> navController.navigate(ExerciseDetailRoute(id)) },
            )
        }

        composable<ExercisesRoute> {
            ExerciseListRouteScreen(
                onExerciseClick = { id -> navController.navigate(ExerciseDetailRoute(id)) },
                onNewExercise = { navController.navigate(ExerciseBuilderRoute()) },
                onBackClick = { navController.popBackStack() },
            )
        }

        composable<ExerciseDetailRoute> {
            ExerciseDetailRouteScreen(
                onBackClick = { navController.popBackStack() },
                onEditClick = { id -> navController.navigate(ExerciseBuilderRoute(exerciseId = id)) },
                onDeleted = { navController.popBackStack() },
            )
        }

        composable<ExerciseBuilderRoute> {
            ExerciseBuilderRouteScreen(
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<ProgramsRoute> {
            ProgramListRouteScreen(
                onProgramClick = { id -> navController.navigate(ProgramDetailRoute(id)) },
                onNewProgram = { navController.navigate(SelectProgramTypeRoute) },
                onBrowseStarters = { navController.navigate(StarterProgramsRoute) },
                onRunningClick = { navController.navigate(RunPlanRoute) },
            )
        }

        composable<SelectProgramTypeRoute> {
            SelectProgramTypeRouteScreen(
                onWorkoutSelected = {
                    navController.popBackStack()
                    navController.navigate(ProgramBuilderRoute())
                },
                onRunningSelected = {
                    navController.popBackStack()
                    navController.navigate(RunPlanRoute)
                },
                onBackClick = { navController.popBackStack() },
            )
        }

        composable<RunWorkoutRoute> {
            RunWorkoutRouteScreen(onDone = { navController.popBackStack() })
        }
        composable<RunStatsRoute> {
            RunStatsRouteScreen(onBackClick = { navController.popBackStack() })
        }
        composable<RunPlanRoute> {
            RunPlanRouteScreen(
                onBackClick = { navController.popBackStack() },
                onStatsClick = { navController.navigate(RunStatsRoute) },
            )
        }

        composable<StarterProgramsRoute> {
            StarterProgramsRouteScreen(
                onBackClick = { navController.popBackStack() },
                onProgramAdded = { id ->
                    navController.popBackStack()
                    navController.navigate(ProgramDetailRoute(id))
                },
            )
        }

        composable<ProgramBuilderRoute> {
            ProgramBuilderRouteScreen(
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<ProgramDetailRoute> {
            ProgramDetailRouteScreen(
                onBackClick = { navController.popBackStack() },
                onEditClick = { id -> navController.navigate(ProgramBuilderRoute(programId = id)) },
                onRecordTest = { id -> navController.navigate(ProgramTestCheckInRoute(id)) },
                onHistoryClick = { id -> navController.navigate(ProgramHistoryRoute(id)) },
                onStartSession = { id -> navController.navigate(ActiveProgramSessionRoute(id)) },
                onDeleted = { navController.popBackStack() },
            )
        }

        composable<ProgramHistoryRoute> {
            ProgramHistoryRouteScreen(onBackClick = { navController.popBackStack() })
        }

        composable<ProgramTestCheckInRoute> {
            ProgramTestCheckInRouteScreen(
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<ActiveProgramSessionRoute> {
            ActiveProgramSessionRouteScreen(
                onBackClick = { navController.popBackStack() },
                onFinished = { navController.popBackStack() },
                onExerciseClick = { id -> navController.navigate(ExerciseDetailRoute(id)) },
            )
        }

        composable<CalendarRoute> {
            CalendarRouteScreen(
                onStartWorkout = { id -> navController.navigate(ActiveSessionRoute(id)) },
                onStartProgramSession = { id -> navController.navigate(ActiveProgramSessionRoute(id)) },
                onRecordTest = { id -> navController.navigate(ProgramTestCheckInRoute(id)) },
                onAddEvent = { date -> navController.navigate(ScheduleEditorRoute(epochDay = date.toEpochDays())) },
                onEditEvent = { id, date -> navController.navigate(ScheduleEditorRoute(eventId = id, epochDay = date.toEpochDays())) },
            )
        }

        composable<ScheduleEditorRoute> {
            ScheduleEditorRouteScreen(
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<ProfileTabRoute> {
            ProfileHomeRouteScreen(
                onSwitchProfile = {
                    navController.navigate(ProfilePickerRoute) { popUpTo(0) }
                },
                onMessagesClick = { navController.navigate(MessageCenterRoute) },
                onSettingsClick = { navController.navigate(SettingsRoute) },
                onHistoryClick = { navController.navigate(HistoryRoute) },
                onWeightClick = { navController.navigate(WeightRoute) },
                onBloodPressureClick = { navController.navigate(BloodPressureRoute) },
                onStatsClick = { navController.navigate(StatsRoute) },
                onBadgesClick = { navController.navigate(BadgesRoute) },
            )
        }

        composable<SettingsRoute> {
            SettingsRouteScreen(
                onBackClick = { navController.popBackStack() },
                onRestored = { navController.navigate(ProfilePickerRoute) { popUpTo(0) } },
            )
        }

        composable<MessageCenterRoute> {
            MessageCenterRouteScreen(
                onBackClick = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) },
            )
        }

        composable<BadgesRoute> { BadgesRouteScreen(onBackClick = { navController.popBackStack() }) }
    }
}
