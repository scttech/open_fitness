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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
                    "This week",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onEditGoal) { Text(if (progress.goal == null) "Set goal" else "Edit goal") }
            }
            val goal = progress.goal
            if (goal == null) {
                Text(sessionsText(progress.sessionsThisWeek), style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Set a weekly goal to track your progress and get a reminder when you fall behind.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("${progress.sessionsThisWeek} of $goal sessions", style = MaterialTheme.typography.headlineSmall)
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
                            label = { Text("${progress.dayStreak}-day streak") },
                            leadingIcon = { Icon(Icons.Filled.LocalFireDepartment, contentDescription = null) },
                        )
                    }
                    if (progress.goalWeekStreak > 0) {
                        AssistChip(
                            onClick = {},
                            label = { Text(if (progress.goalWeekStreak == 1) "Goal met 1 week" else "Goal met ${progress.goalWeekStreak} weeks running") },
                            leadingIcon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null) },
                        )
                    }
                }
            }
        }
    }
}

internal fun statusText(progress: WeeklyProgress): String {
    val toGo = progress.sessionsToGo
    val days = if (progress.daysLeft == 1) "today is the last day" else "${progress.daysLeft} days left"
    return when {
        progress.isGoalMet -> "Goal met for this week."
        progress.isBehind -> "Behind: ${sessionsText(toGo)} to go and $days."
        else -> "${sessionsText(toGo)} to go, $days."
    }
}

private fun sessionsText(count: Int) = if (count == 1) "1 session" else "$count sessions"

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
        title = { Text("Weekly goal") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Sessions to complete each week, Monday to Sunday.")
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                    IconButton(onClick = { goal-- }, enabled = goal > MIN_WEEKLY_SESSION_GOAL) {
                        Icon(Icons.Filled.Remove, contentDescription = "Fewer sessions")
                    }
                    Text(
                        goal.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 48.dp),
                    )
                    IconButton(onClick = { goal++ }, enabled = goal < MAX_WEEKLY_SESSION_GOAL) {
                        Icon(Icons.Filled.Add, contentDescription = "More sessions")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(goal) }) { Text("Save") } },
        dismissButton = {
            Row {
                if (currentGoal != null) TextButton(onClick = { onSave(null) }) { Text("Turn off") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
