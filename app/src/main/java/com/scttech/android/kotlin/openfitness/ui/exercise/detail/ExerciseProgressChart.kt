package com.scttech.android.kotlin.openfitness.ui.exercise.detail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.domain.record.ProgressMetric
import com.scttech.android.kotlin.openfitness.domain.record.ProgressPoint
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/** Labels along the bottom; more would crowd a phone-width chart. */
private const val DATE_LABELS = 4

/**
 * The progress section of the exercise detail screen: a chip per metric the history has, and a line of that
 * metric by day. One day of history gets a prompt instead of a chart, since a single point shows no trend.
 */
@Composable
fun ExerciseProgressSection(
    series: Map<ProgressMetric, List<ProgressPoint>>,
    unit: WeightUnit,
    modifier: Modifier = Modifier,
) {
    val metrics = series.keys.toList()
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = metrics.firstOrNull { it.name == selectedName } ?: metrics.first()
    val points = series.getValue(selected)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (metrics.size > 1) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                metrics.forEach { metric ->
                    FilterChip(
                        selected = metric == selected,
                        onClick = { selectedName = metric.name },
                        label = { Text(stringResource(metric.labelRes)) },
                    )
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProgressSummary(selected, points, unit)
                if (points.size >= 2) {
                    ProgressLineChart(
                        points = points,
                        toDisplay = { if (selected.isWeight) unit.fromKg(it) else it },
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                    )
                } else {
                    Text(
                        stringResource(R.string.progress_needs_more_sessions),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** "Latest 112.5 kg" and, with history, how far it has moved since the first day: "+12.5 kg since Oct 3". */
@Composable
private fun ProgressSummary(metric: ProgressMetric, points: List<ProgressPoint>, unit: WeightUnit) {
    @Composable
    fun format(value: Double): String = if (metric.isWeight) {
        unit.format(value)
    } else {
        val reps = value.roundToLong().toInt()
        pluralStringResource(R.plurals.reps_count, reps, reps)
    }
    val locale = currentLocale()
    val latest = points.last()
    Text(stringResource(R.string.latest_value, format(latest.value)), style = MaterialTheme.typography.titleMedium)
    if (points.size >= 2) {
        val first = points.first()
        val change = latest.value - first.value
        val sign = if (change >= 0) "+" else "−"
        Text(
            stringResource(R.string.change_since, sign, format(kotlin.math.abs(change)), first.date.shortLabel(locale)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProgressLineChart(points: List<ProgressPoint>, toDisplay: (Double) -> Double, modifier: Modifier = Modifier) {
    val modelProducer = remember { CartesianChartModelProducer() }
    // x is the day number, so time between sessions shows as distance on the chart.
    val days = points.map { it.date.toEpochDays().toLong() }
    LaunchedEffect(points) {
        modelProducer.runTransaction {
            lineModel { series(x = days, y = points.map { toDisplay(it.value) }) }
        }
    }
    val spanDays = (days.last() - days.first()).coerceAtLeast(1)
    val labelSpacing = (spanDays / (DATE_LABELS - 1)).toInt().coerceAtLeast(1)
    val locale = currentLocale()
    val dateFormatter = remember(locale) {
        CartesianValueFormatter { _, value, _ -> LocalDate.fromEpochDays(value.toInt()).shortLabel(locale) }
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(
                    valueFormatter = dateFormatter,
                    itemPlacer = remember(labelSpacing) { HorizontalAxis.ItemPlacer.aligned(spacing = { labelSpacing }) },
                ),
                getXStep = { _, _, _ -> 1.0 },
            ),
            modelProducer = modelProducer,
            modifier = modifier,
            // The whole history fits the card: no sideways scrolling inside a scrolling screen.
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
        )
    }
}

private fun LocalDate.shortLabel(locale: Locale): String =
    toJavaLocalDate().format(DateTimeFormatter.ofPattern("MMM d", locale))
