package com.scttech.android.kotlin.openfitness.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.scttech.android.kotlin.openfitness.domain.goal.WeeklyProgress
import com.scttech.android.kotlin.openfitness.domain.model.AlertDestinationType
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Posts "you're behind on your weekly goal", at most once per profile per week. */
@Singleton
class WeeklyGoalReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alertPoster: AlertPoster,
) {

    fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Weekly goal reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Lets you know when the week is running out before your weekly session goal is met."
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    suspend fun showBehindReminder(profile: Profile, progress: WeeklyProgress) {
        val goal = progress.goal ?: return
        val toGo = progress.sessionsToGo
        val sessions = if (toGo == 1) "1 more session" else "$toGo more sessions"
        val days = if (progress.daysLeft == 1) "today is the last day of the week" else "${progress.daysLeft} days are left this week"
        alertPoster.post(
            channelId = CHANNEL_ID,
            notificationTag = TAG,
            profileId = profile.id,
            dedupeKey = "weekly_goal_behind:${profile.id}:${progress.weekStart.toEpochDays()}",
            title = "Weekly goal: ${progress.sessionsThisWeek} of $goal done",
            body = "${profile.name}, $sessions to reach your goal, and $days.",
            destinationType = AlertDestinationType.STATS,
            destinationId = null,
        )
    }

    companion object {
        const val CHANNEL_ID = "weekly_goal_reminders"
        private const val TAG = "weekly_goal_behind"
    }
}
