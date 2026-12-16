package com.scttech.android.kotlin.openfitness

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.scttech.android.kotlin.openfitness.data.badge.BadgeAwarder
import com.scttech.android.kotlin.openfitness.data.repository.ExerciseRepository
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepository
import com.scttech.android.kotlin.openfitness.data.running.RunLogger
import com.scttech.android.kotlin.openfitness.di.ApplicationScope
import com.scttech.android.kotlin.openfitness.notification.ProgramDayAlertWorker
import com.scttech.android.kotlin.openfitness.notification.RetestReminderWorker
import com.scttech.android.kotlin.openfitness.notification.ScheduleReminderWorker
import com.scttech.android.kotlin.openfitness.notification.WeeklyGoalReminderWorker
import com.scttech.android.kotlin.openfitness.widget.TodayWidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import androidx.work.Constraints
import androidx.work.NetworkType
import com.scttech.android.kotlin.openfitness.data.garmin.GarminSyncWorker

@HiltAndroidApp
class OpenFitnessApplication : Application(), Configuration.Provider {

    @Inject lateinit var workoutRepository: WorkoutRepository

    @Inject lateinit var exerciseRepository: ExerciseRepository

    @Inject lateinit var badgeAwarder: BadgeAwarder

    @Inject lateinit var runLogger: RunLogger

    @Inject lateinit var todayWidgetUpdater: TodayWidgetUpdater

    @Inject lateinit var hiltWorkerFactory: HiltWorkerFactory

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(hiltWorkerFactory).build()

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            workoutRepository.seedTemplatesIfNeeded()
            exerciseRepository.seedExercisesIfNeeded()
        }
        badgeAwarder.start()
        runLogger.start()
        todayWidgetUpdater.start()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            RETEST_REMINDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RetestReminderWorker>(1, TimeUnit.DAYS).build(),
        )
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            PROGRAM_DAY_ALERT_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ProgramDayAlertWorker>(1, TimeUnit.DAYS).build(),
        )
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            SCHEDULE_REMINDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ScheduleReminderWorker>(15, TimeUnit.MINUTES).build(),
        )
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            WEEKLY_GOAL_REMINDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeeklyGoalReminderWorker>(6, TimeUnit.HOURS).build(),
        )
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            GARMIN_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<GarminSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build(),
        )
    }

    private companion object {
        const val GARMIN_SYNC_WORK_NAME = "garmin_sync"
        const val RETEST_REMINDER_WORK_NAME = "retest_reminder"
        const val PROGRAM_DAY_ALERT_WORK_NAME = "program_day_alert"
        const val SCHEDULE_REMINDER_WORK_NAME = "schedule_reminder"
        const val WEEKLY_GOAL_REMINDER_WORK_NAME = "weekly_goal_reminder"
    }
}
