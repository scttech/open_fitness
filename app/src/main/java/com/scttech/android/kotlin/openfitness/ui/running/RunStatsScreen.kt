package com.scttech.android.kotlin.openfitness.ui.running

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.RunningStats
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.common.formattedMonthDay
import com.scttech.android.kotlin.openfitness.ui.common.formattedMonthYear
import com.scttech.android.kotlin.openfitness.ui.common.rememberLatestFirstScrollState
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
internal fun RunStatsRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RunStatsViewModel = hiltViewModel(),
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val importResult by viewModel.importResult.collectAsStateWithLifecycle()
    val garminKey by viewModel.garminKey.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    // Any file type: apps that hand over files do not agree on what a CSV is.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file ->
        file?.let(viewModel::import)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.run_stats)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val current = stats
        if (current == null) {
            FullScreenLoading(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                GarminSyncSection(
                    savedKey = garminKey,
                    state = syncState,
                    onSaveKey = viewModel::saveGarminKey,
                    onRemoveKey = viewModel::removeGarminKey,
                    onSync = viewModel::sync,
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.run_import_hint), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.run_import)) }
                    importResult?.let { result ->
                        val runs = result.runs
                        Text(
                            if (runs == null) {
                                stringResource(R.string.run_import_failed)
                            } else {
                                pluralStringResource(R.plurals.run_imported, runs, runs)
                            },
                            color = if (runs == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (current.runs > 0) {
                item { Summary(current) }
                item { Charts(current) }
            }
        }
    }
}

@Composable
private fun Summary(stats: RunningStats) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                pluralStringResource(R.plurals.run_total, stats.runs, stats.runs, formatMiles(stats.totalMiles)),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.run_recent_weekly, formatMiles(stats.recentWeeklyMiles)))
            Text(stringResource(R.string.run_longest_year, formatMiles(stats.longestMiles)))
            stats.maxHeartRate?.let { Text(stringResource(R.string.run_observed_max, it)) }
            stats.easyRuns?.let {
                Text(pluralStringResource(R.plurals.run_easy_share, it.total, it.easy, it.total, it.ceiling))
            }
            stats.bests.forEach { (distance, best) ->
                Text(
                    stringResource(
                        R.string.run_best,
                        stringResource(distance.labelRes),
                        RunSetupForm.formatTime(best.seconds),
                        best.date.formatted(),
                    ),
                )
            }
        }
    }
}

@Composable
private fun Charts(stats: RunningStats) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunChart(
            title = R.string.run_chart_weekly,
            labels = stats.weeks.map { it.weekStart.formattedMonthDay() },
            values = stats.weeks.map { it.miles },
            columns = true,
            format = { formatMiles(it) },
        )
        if (stats.months.size > 1) {
            val months = stats.months.map { it.month.formattedMonthYear() }
            RunChart(
                title = R.string.run_chart_pace,
                labels = months,
                values = stats.months.map { it.secondsPerMile.toDouble() },
                format = { RunSetupForm.formatTime(it.roundToInt()) },
            )
        }
        val withRate = stats.months.filter { it.avgHeartRate != null }
        if (withRate.size > 1) {
            RunChart(
                title = R.string.run_chart_heart_rate,
                labels = withRate.map { it.month.formattedMonthYear() },
                values = withRate.map { (it.avgHeartRate ?: 0).toDouble() },
                format = { it.roundToInt().toString() },
            )
            Text(stringResource(R.string.run_chart_fitness_hint), style = MaterialTheme.typography.bodySmall)
        }
        val measured = stats.months.filter { it.metersPerBeat != null }
        if (measured.size > 1) {
            RunChart(
                title = R.string.run_chart_per_beat,
                labels = measured.map { it.month.formattedMonthYear() },
                values = measured.map { it.metersPerBeat ?: 0.0 },
                format = { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(it) },
            )
            Text(stringResource(R.string.run_chart_per_beat_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RunChart(
    title: Int,
    labels: List<String>,
    values: List<Double>,
    format: (Double) -> String,
    columns: Boolean = false,
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(values, columns) {
        modelProducer.runTransaction {
            if (columns) {
                columnModel { series(y = values) }
            } else {
                lineModel { series(x = values.indices.toList(), y = values) }
            }
        }
    }
    val bottom = remember(labels) { CartesianValueFormatter { _, value, _ -> labels.getOrNull(value.toInt()).orEmpty() } }
    val side = CartesianValueFormatter { _, value, _ -> format(value) }
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        ProvideVicoTheme(rememberM3VicoTheme()) {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    // Columns start at zero; a line is drawn close around its values so changes show.
                    if (columns) {
                        rememberColumnCartesianLayer()
                    } else {
                        rememberLineCartesianLayer(
                            rangeProvider = CartesianLayerRangeProvider.fixed(
                                minY = values.min() * 0.95,
                                maxY = values.max() * 1.05,
                            ),
                        )
                    },
                    startAxis = VerticalAxis.rememberStart(valueFormatter = side),
                    bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottom),
                ),
                modelProducer = modelProducer,
                scrollState = rememberLatestFirstScrollState(),
                modifier = Modifier.fillMaxWidth().height(200.dp).padding(top = 8.dp),
            )
        }
    }
}
