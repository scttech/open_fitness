package com.scttech.android.kotlin.openfitness.ui.program.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.rememberLatestFirstScrollState
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.amount
import com.scttech.android.kotlin.openfitness.ui.common.formattedMonthDay
import com.scttech.android.kotlin.openfitness.ui.common.unitRes

@Composable
internal fun ProgramHistoryRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgramHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProgramHistoryScreen(uiState = uiState, onBackClick = onBackClick, modifier = modifier)
}

@Composable
internal fun ProgramHistoryScreen(
    uiState: ProgramHistoryUiState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.program_history)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            ProgramHistoryUiState.Loading, ProgramHistoryUiState.NotFound ->
                FullScreenLoading(Modifier.padding(padding))
            is ProgramHistoryUiState.Success -> {
                val goalType = uiState.program.goalType
                val unit = stringResource(goalType.unitRes)
                val none = stringResource(R.string.no_value)
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(uiState.program.name, style = MaterialTheme.typography.headlineSmall)

                    Text(stringResource(R.string.personal_bests), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.highest_session_total, uiState.bestSessionTotal?.let { goalType.amount(it) } ?: none))
                    Text(stringResource(R.string.highest_single_set, uiState.bestSingleSet?.let { goalType.amount(it) } ?: none))

                    Text(stringResource(R.string.test_results_with_unit, unit), style = MaterialTheme.typography.titleLarge)
                    if (uiState.tests.isEmpty()) {
                        Text(
                            stringResource(R.string.test_chart_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        HistoryChart(
                            labels = uiState.tests.map { it.date.formattedMonthDay() },
                            values = uiState.tests.map { it.result },
                            asColumns = false,
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                        )
                    }

                    Text(stringResource(R.string.total_per_session, uiState.program.exerciseName, unit), style = MaterialTheme.typography.titleLarge)
                    if (uiState.sessionTotals.isEmpty()) {
                        Text(
                            stringResource(R.string.session_chart_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        HistoryChart(
                            labels = uiState.sessionTotals.map { it.date.formattedMonthDay() },
                            values = uiState.sessionTotals.map { it.total },
                            asColumns = true,
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                        )
                    }
                }
            }
        }
    }
}

/** A line (for a trend over time) or column (for per-session totals) chart over evenly spaced points. */
@Composable
private fun HistoryChart(
    labels: List<String>,
    values: List<Int>,
    asColumns: Boolean,
    modifier: Modifier = Modifier,
) {
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(values, asColumns) {
        modelProducer.runTransaction {
            if (asColumns) {
                columnModel { series(y = values) }
            } else {
                lineModel { series(x = values.indices.toList(), y = values) }
            }
        }
    }

    val bottomFormatter = remember(labels) {
        CartesianValueFormatter { _, value, _ -> labels.getOrNull(value.toInt()).orEmpty() }
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                if (asColumns) rememberColumnCartesianLayer() else rememberLineCartesianLayer(),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottomFormatter),
            ),
            modelProducer = modelProducer,
            scrollState = rememberLatestFirstScrollState(),
            modifier = modifier,
        )
    }
}
