package com.scttech.android.kotlin.openfitness.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.asString
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale
import com.scttech.android.kotlin.openfitness.ui.common.formattedMonthDay
import com.scttech.android.kotlin.openfitness.ui.common.rememberLatestFirstScrollState

@Composable
internal fun StatsRoute(
    onRunningStats: () -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatsScreen(uiState = uiState, onRunningStats = onRunningStats, modifier = modifier, onBackClick = onBackClick, onSetWeeklyGoal = viewModel::setWeeklyGoal)
}

@Composable
internal fun StatsScreen(
    uiState: StatsUiState,
    onBackClick: () -> Unit,
    onSetWeeklyGoal: (Int?) -> Unit,
    onRunningStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingGoal by rememberSaveable { mutableStateOf(false) }
    val success = uiState as? StatsUiState.Success
    if (editingGoal && success != null) {
        WeeklyGoalDialog(
            currentGoal = success.weeklyProgress.goal,
            onSave = { goal ->
                onSetWeeklyGoal(goal)
                editingGoal = false
            },
            onDismiss = { editingGoal = false },
        )
    }
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.stats)) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
            ) },
    ) { padding ->
        when (uiState) {
            StatsUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is StatsUiState.Success -> {
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        WeeklyGoalCard(
                            progress = uiState.weeklyProgress,
                            onEditGoal = { editingGoal = true },
                        )
                    }
                    item {
                        OutlinedButton(onClick = onRunningStats) { Text(stringResource(R.string.run_stats)) }
                    }
                    if (uiState.totalSessions == 0) {
                        item {
                            Text(
                                stringResource(R.string.stats_empty),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(stringResource(R.string.total_sessions), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(uiState.totalSessions.toString(), style = MaterialTheme.typography.headlineSmall)
                                }
                            }
                        }
                        item {
                            Text(stringResource(R.string.sessions_per_week), style = MaterialTheme.typography.titleLarge)
                            FrequencyChart(
                                buckets = uiState.weeklyBuckets,
                                modifier = Modifier.fillMaxWidth().height(200.dp).padding(top = 8.dp),
                            )
                        }
                        item { HorizontalDivider() }
                        item { Text(stringResource(R.string.by_style), style = MaterialTheme.typography.titleLarge) }
                        items(uiState.sessionsByStyle.entries.toList()) { (style, count) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(style.asString())
                                Text(count.toString())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrequencyChart(buckets: List<WeekBucket>, modifier: Modifier = Modifier) {
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(buckets) {
        modelProducer.runTransaction {
            columnModel {
                series(y = buckets.map { it.sessionCount })
            }
        }
    }

    val locale = currentLocale()
    val bottomFormatter = remember(buckets, locale) {
        CartesianValueFormatter { _, value, _ -> buckets.getOrNull(value.toInt())?.weekStart?.formattedMonthDay(locale).orEmpty() }
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottomFormatter),
            ),
            modelProducer = modelProducer,
            scrollState = rememberLatestFirstScrollState(),
            modifier = modifier,
        )
    }
}
