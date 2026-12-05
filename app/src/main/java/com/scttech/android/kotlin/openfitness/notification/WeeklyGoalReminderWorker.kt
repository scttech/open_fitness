package com.scttech.android.kotlin.openfitness.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramSessionRepository
import com.scttech.android.kotlin.openfitness.data.repository.SessionRepository
import com.scttech.android.kotlin.openfitness.domain.goal.WeeklyProgress
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Runs a few times a day (see [OpenFitnessApplication][com.scttech.android.kotlin.openfitness.OpenFitnessApplication])
 * and reminds each profile with a weekly goal once the goal needs a session on nearly every day
 * left in the week ([WeeklyProgress.isBehind]). The alert is sent at most once per profile per week.
 */
@HiltWorker
class WeeklyGoalReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val profileRepository: ProfileRepository,
    private val sessionRepository: SessionRepository,
    private val programSessionRepository: ProgramSessionRepository,
    private val notifier: WeeklyGoalReminderNotifier,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        notifier.ensureChannel()
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(timeZone)
        profileRepository.observeProfiles().first()
            .filter { it.weeklySessionGoal != null }
            .forEach { profile ->
                val dates = WeeklyProgress.sessionDates(
                    sessionRepository.observeSessionsForProfile(profile.id).first(),
                    programSessionRepository.observeSessionsForProfile(profile.id).first(),
                    timeZone,
                )
                val progress = WeeklyProgress.from(dates, profile.weeklySessionGoal, today)
                if (progress.isBehind) notifier.showBehindReminder(profile, progress)
            }
        return Result.success()
    }
}
