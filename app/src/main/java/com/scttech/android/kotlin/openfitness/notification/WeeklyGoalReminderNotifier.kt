package com.scttech.android.kotlin.openfitness.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.scttech.android.kotlin.openfitness.R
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
            context.getString(R.string.channel_weekly_goal),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_weekly_goal_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    suspend fun showBehindReminder(profile: Profile, progress: WeeklyProgress) {
        val goal = progress.goal ?: return
        val toGo = progress.sessionsToGo
        val resources = context.resources
        val sessions = resources.getQuantityString(R.plurals.more_sessions_count, toGo, toGo)
        val days = progress.daysLeft
        val body = if (days == 1) {
            resources.getString(R.string.weekly_goal_body_last_day, profile.name, sessions)
        } else {
            resources.getQuantityString(R.plurals.weekly_goal_body_days_left, days, days, profile.name, sessions)
        }
        alertPoster.post(
            channelId = CHANNEL_ID,
            notificationTag = TAG,
            profileId = profile.id,
            dedupeKey = "weekly_goal_behind:${profile.id}:${progress.weekStart.toEpochDays()}",
            title = resources.getString(R.string.weekly_goal_title, progress.sessionsThisWeek, goal),
            body = body,
            destinationType = AlertDestinationType.STATS,
            destinationId = null,
        )
    }

    companion object {
        const val CHANNEL_ID = "weekly_goal_reminders"
        private const val TAG = "weekly_goal_behind"
    }
}
