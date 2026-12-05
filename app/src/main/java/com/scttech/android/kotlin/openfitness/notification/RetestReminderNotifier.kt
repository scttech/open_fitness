package com.scttech.android.kotlin.openfitness.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.AlertDestinationType
import com.scttech.android.kotlin.openfitness.domain.model.Program
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Posts "time to retest" notifications for programs, one per program id so each can be dismissed independently. */
@Singleton
class RetestReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alertPoster: AlertPoster,
) {

    fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_retest_reminders),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_retest_reminders_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    suspend fun showRetestDue(program: Program, date: LocalDate) = alertPoster.post(
        channelId = CHANNEL_ID,
        notificationTag = "retest",
        profileId = program.profileId,
        dedupeKey = "retest:${program.id}:${date.toEpochDays()}",
        title = context.getString(R.string.retest_title, program.name),
        body = context.getString(R.string.retest_body),
        destinationType = AlertDestinationType.PROGRAM_TEST,
        destinationId = program.id,
    )

    companion object {
        const val CHANNEL_ID = "retest_reminders"
    }
}
