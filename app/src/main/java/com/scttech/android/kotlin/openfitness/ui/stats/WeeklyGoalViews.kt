package com.scttech.android.kotlin.openfitness.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.goal.WeeklyProgress
import com.scttech.android.kotlin.openfitness.domain.model.MAX_WEEKLY_SESSION_GOAL
import com.scttech.android.kotlin.openfitness.domain.model.MIN_WEEKLY_SESSION_GOAL

private const val DEFAULT_WEEKLY_GOAL = 3

/** This week's sessions against the goal, with the current day and goal-week streaks. */
@Composable
internal fun WeeklyGoalCard(
    progress: WeeklyProgress,
    onEditGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.this_week),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onEditGoal) { Text(stringResource(if (progress.goal == null) R.string.set_goal else R.string.edit_goal)) }
            }
            val goal = progress.goal
            if (goal == null) {
                Text(sessionsText(progress.sessionsThisWeek), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.weekly_goal_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(pluralStringResource(R.plurals.sessions_of_goal, goal, progress.sessionsThisWeek, goal), style = MaterialTheme.typography.headlineSmall)
                LinearProgressIndicator(
                    progress = { (progress.sessionsThisWeek.toFloat() / goal).coerceAtMost(1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    statusText(progress),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (progress.isBehind) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (progress.dayStreak > 0 || progress.goalWeekStreak > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (progress.dayStreak > 0) {
                        AssistChip(
                            onClick = {},
                            label = { Text(pluralStringResource(R.plurals.day_streak, progress.dayStreak, progress.dayStreak)) },
                            leadingIcon = { Icon(Icons.Filled.LocalFireDepartment, contentDescription = null) },
                        )
                    }
                    if (progress.goalWeekStreak > 0) {
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(pluralStringResource(R.plurals.goal_met_weeks, progress.goalWeekStreak, progress.goalWeekStreak))
                            },
                            leadingIcon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun statusText(progress: WeeklyProgress): String {
    val toGo = sessionsText(progress.sessionsToGo)
    val days = progress.daysLeft
    return when {
        progress.isGoalMet -> stringResource(R.string.goal_met_this_week)
        progress.isBehind && days == 1 -> stringResource(R.string.goal_behind_last_day, toGo)
        progress.isBehind -> pluralStringResource(R.plurals.goal_behind_days_left, days, days, toGo)
        days == 1 -> stringResource(R.string.goal_on_track_last_day, toGo)
        else -> pluralStringResource(R.plurals.goal_on_track_days_left, days, days, toGo)
    }
}

@Composable
@ReadOnlyComposable
private fun sessionsText(count: Int) = pluralStringResource(R.plurals.sessions_count, count, count)

/** Picks a goal of 1 to 14 sessions a week, or turns the goal off. */
@Composable
internal fun WeeklyGoalDialog(
    currentGoal: Int?,
    onSave: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var goal by rememberSaveable { mutableIntStateOf(currentGoal ?: DEFAULT_WEEKLY_GOAL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.weekly_goal)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.weekly_goal_description))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                    IconButton(onClick = { goal-- }, enabled = goal > MIN_WEEKLY_SESSION_GOAL) {
                        Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.fewer_sessions))
                    }
                    Text(
                        goal.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 48.dp),
                    )
                    IconButton(onClick = { goal++ }, enabled = goal < MAX_WEEKLY_SESSION_GOAL) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.more_sessions))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(goal) }) { Text(stringResource(R.string.save)) } },
        dismissButton = {
            Row {
                if (currentGoal != null) TextButton(onClick = { onSave(null) }) { Text(stringResource(R.string.turn_off)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}
