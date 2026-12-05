package com.scttech.android.kotlin.openfitness.widget

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.scttech.android.kotlin.openfitness.MainActivity
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.schedule.ScheduleInputsSource
import com.scttech.android.kotlin.openfitness.domain.model.AlertDestinationType
import com.scttech.android.kotlin.openfitness.domain.model.CalendarItem
import com.scttech.android.kotlin.openfitness.domain.model.CalendarItemType
import com.scttech.android.kotlin.openfitness.domain.widget.TodaySummary
import com.scttech.android.kotlin.openfitness.notification.AlertExtras
import com.scttech.android.kotlin.openfitness.ui.common.displayTitle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.todayIn
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Today's rows that fit a 2-row widget; the rest is summarised as "+N more". */
private const val MAX_ITEMS = 3

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TodayWidgetEntryPoint {
    fun profileRepository(): ProfileRepository
    fun scheduleInputsSource(): ScheduleInputsSource
}

/**
 * Home-screen widget for the active profile: today's scheduled workouts and program days, and how many
 * sessions this week. A row opens what it names; anywhere else opens the calendar.
 */
class TodayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = loadSummary(context)
        provideContent {
            GlanceTheme {
                if (summary == null) NoProfileContent(context) else SummaryContent(context, summary)
            }
        }
    }

    /** Null while no profile is active, which is the case until someone picks one in the app. */
    private suspend fun loadSummary(context: Context): TodaySummary? {
        val deps = EntryPointAccessors.fromApplication(context, TodayWidgetEntryPoint::class.java)
        val profileId = deps.profileRepository().currentProfileId.first() ?: return null
        val profile = deps.profileRepository().observeProfile(profileId).first() ?: return null
        val timeZone = TimeZone.currentSystemDefault()
        return TodaySummary.from(
            profileId = profileId,
            profileName = profile.name,
            inputs = deps.scheduleInputsSource().observe(profileId).first(),
            today = Clock.System.todayIn(timeZone),
            timeZone = timeZone,
            weeklyGoal = profile.weeklySessionGoal,
        )
    }
}

@Composable
private fun NoProfileContent(context: Context) {
    Column(
        modifier = widgetModifier().clickable(openApp(context, profileId = null, destination = null)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(context.getString(R.string.app_name), style = TextStyle(fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface))
        Text(context.getString(R.string.widget_pick_profile), style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
    }
}

@Composable
private fun SummaryContent(context: Context, summary: TodaySummary) {
    val openCalendar = openApp(context, summary.profileId, AlertDestinationType.CALENDAR to null)
    Column(modifier = widgetModifier().clickable(openCalendar)) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                context.getString(R.string.today),
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(summary.profileName, style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        }
        Spacer(GlanceModifier.height(6.dp))
        if (summary.items.isEmpty()) {
            Text(context.getString(R.string.nothing_scheduled_short), style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
        } else {
            summary.items.take(MAX_ITEMS).forEach { item -> ItemRow(context, summary.profileId, item) }
            val more = summary.items.size - MAX_ITEMS
            if (more > 0) Text(context.getString(R.string.more_count, more), style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        }
        Spacer(GlanceModifier.defaultWeight())
        Text(
            weekLine(context.resources, summary),
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.primary),
        )
    }
}

@Composable
private fun ItemRow(context: Context, profileId: Long, item: CalendarItem) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp).clickable(openApp(context, profileId, item.destination())),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (item.isDone) "✓" else "•",
            style = TextStyle(fontWeight = FontWeight.Bold, color = GlanceTheme.colors.primary),
        )
        Spacer(GlanceModifier.width(6.dp))
        Text(
            item.displayTitle(context.resources),
            maxLines = 1,
            style = TextStyle(
                color = if (item.isDone) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
            ),
            modifier = GlanceModifier.defaultWeight(),
        )
        item.startMinutes?.let { minutes ->
            Text(formatTime(minutes), style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant))
        }
    }
}

@Composable
private fun widgetModifier() = GlanceModifier
    .fillMaxSize()
    .background(GlanceTheme.colors.widgetBackground)
    .cornerRadius(16.dp)
    .padding(12.dp)

/** Where a row leads: the workout or program itself where there is one, otherwise the calendar. */
private fun CalendarItem.destination(): Pair<AlertDestinationType, Long?> = when {
    type == CalendarItemType.WORKOUT && workoutId != null -> AlertDestinationType.WORKOUT to workoutId
    type == CalendarItemType.PROGRAM_SESSION && programId != null -> AlertDestinationType.PROGRAM to programId
    type == CalendarItemType.PROGRAM_TEST && programId != null -> AlertDestinationType.PROGRAM_TEST to programId
    else -> AlertDestinationType.CALENDAR to null
}

/**
 * Opens the app through the same extras a tapped notification uses, so the app switches to the widget's profile
 * and routes to the destination (falling back if it was deleted). The data URI keeps each row's intent distinct.
 */
private fun openApp(context: Context, profileId: Long?, destination: Pair<AlertDestinationType, Long?>?): Action =
    actionStartActivity(
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = "openfitness://widget/${destination?.first?.name ?: "home"}/${destination?.second ?: ""}".toUri()
            profileId?.let { putExtra(AlertExtras.PROFILE_ID, it) }
            destination?.let { (type, id) ->
                putExtra(AlertExtras.DESTINATION_TYPE, type.name)
                id?.let { putExtra(AlertExtras.DESTINATION_ID, it) }
            }
        },
    )

private fun formatTime(minutes: Int): String =
    LocalTime(minutes / 60, minutes % 60).toJavaLocalTime()
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()))

/** The footer line: progress toward the weekly goal, or just the count without one. */
private fun weekLine(resources: Resources, summary: TodaySummary): String {
    val count = summary.sessionsThisWeek
    val goal = summary.weeklyProgress.goal
    return when {
        goal == null -> resources.getQuantityString(R.plurals.sessions_this_week, count, count)
        summary.weeklyProgress.isGoalMet -> resources.getString(R.string.sessions_of_goal_met, count, goal)
        else -> resources.getString(R.string.sessions_of_goal_this_week, count, goal)
    }
}
