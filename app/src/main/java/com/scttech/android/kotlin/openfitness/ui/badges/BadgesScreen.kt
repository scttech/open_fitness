package com.scttech.android.kotlin.openfitness.ui.badges

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.Badge
import com.scttech.android.kotlin.openfitness.domain.model.BadgeCategory
import com.scttech.android.kotlin.openfitness.domain.model.EarnedBadge
import com.scttech.android.kotlin.openfitness.domain.running.RunBest
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.descriptionRes
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import com.scttech.android.kotlin.openfitness.ui.common.localDate
import com.scttech.android.kotlin.openfitness.ui.running.RunSetupForm
import kotlin.math.roundToInt

@Composable
internal fun BadgesRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BadgesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BadgesScreen(uiState = uiState, onBackClick = onBackClick, modifier = modifier)
}

@Composable
internal fun BadgesScreen(
    uiState: BadgesUiState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.badges)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            BadgesUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is BadgesUiState.Success -> {
                val earnedAt = uiState.earned.associateBy { it.badge }
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            stringResource(R.string.badges_earned_count, earnedAt.size, Badge.entries.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BadgeCategory.entries.forEach { category ->
                        item(key = category.name) {
                            Text(
                                stringResource(category.labelRes),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(Badge.entries.filter { it.category == category }, key = { it.name }) { badge ->
                            BadgeRow(badge = badge, earned = earnedAt[badge], best = badge.record?.let(uiState.records::get))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeRow(badge: Badge, earned: EarnedBadge?, best: RunBest?, modifier: Modifier = Modifier) {
    val isEarned = earned != null
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isEarned) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = if (isEarned) badge.category.icon() else Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = if (isEarned) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.outline,
            )
            Column {
                Text(
                    stringResource(badge.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEarned) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(badge.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isEarned) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (best != null) {
                    Text(
                        stringResource(
                            R.string.badge_run_best,
                            RunSetupForm.formatTime(best.seconds),
                            RunSetupForm.formatTime(best.secondsPerMile.roundToInt()),
                            best.date.formatted(),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                // A best has its own date, that of the run.
                if (earned != null && badge.record == null) {
                    Text(
                        stringResource(R.string.earned_on, earned.earnedAt.localDate().formatted()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

private fun BadgeCategory.icon(): ImageVector = when (this) {
    BadgeCategory.WORKOUTS -> Icons.Filled.FitnessCenter
    BadgeCategory.PROGRAMS -> Icons.Filled.EmojiEvents
    BadgeCategory.BODY -> Icons.Filled.MonitorWeight
    BadgeCategory.STREAKS -> Icons.Filled.LocalFireDepartment
    BadgeCategory.RECORDS -> Icons.Filled.MilitaryTech
    BadgeCategory.RUNNING_BESTS -> Icons.Filled.Timer
    BadgeCategory.RUNNING_CONSISTENCY -> Icons.Filled.EventRepeat
    BadgeCategory.RUNNING_TRAINING -> Icons.AutoMirrored.Filled.DirectionsRun
    BadgeCategory.RUNNING_DISTANCE -> Icons.Filled.Route
}
