package com.scttech.android.kotlin.openfitness.ui.running

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.RunComparison
import com.scttech.android.kotlin.openfitness.domain.running.RunGroup
import com.scttech.android.kotlin.openfitness.domain.running.Verdict
import com.scttech.android.kotlin.openfitness.domain.running.group
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale
import com.scttech.android.kotlin.openfitness.ui.common.formattedMonthDay
import com.scttech.android.kotlin.openfitness.ui.common.rememberLatestFirstScrollState
import kotlin.math.roundToInt

private enum class Measure(@param:StringRes val label: Int) {
    PACE(R.string.run_compare_pace),
    HEART_RATE(R.string.run_compare_heart_rate),
    DISTANCE(R.string.run_compare_distance),
}

private val RunGroup.labelRes: Int
    @StringRes get() = when (this) {
        RunGroup.EASY -> R.string.run_compare_easy
        RunGroup.LONG -> R.string.run_compare_long
        RunGroup.SPEED -> R.string.run_compare_speed
    }

private fun RunComparison.plannedValue(measure: Measure): Double? = when (measure) {
    Measure.PACE -> plannedPace?.middle?.toDouble()
    Measure.HEART_RATE -> plannedHeartRate?.let { (it.low + it.high) / 2.0 }
    Measure.DISTANCE -> plannedMiles
}

private fun RunComparison.actualValue(measure: Measure): Double? = when (measure) {
    Measure.PACE -> actualPace.toDouble()
    Measure.HEART_RATE -> actual.avgHeartRate?.toDouble()
    Measure.DISTANCE -> actual.miles
}

/** Each run done beside what the plan asked of it: pace, heart rate or distance. */
@Composable
internal fun PlanComparisonChart(runs: List<RunComparison>, modifier: Modifier = Modifier) {
    if (runs.isEmpty()) return
    var chosenMeasure by rememberSaveable { mutableStateOf(Measure.PACE) }
    var group by rememberSaveable { mutableStateOf<RunGroup?>(null) }

    fun charted(measure: Measure, of: List<RunComparison>) =
        of.filter { it.plannedValue(measure) != null && it.actualValue(measure) != null }

    val measures = Measure.entries.filter { charted(it, runs).isNotEmpty() }
    val measure = chosenMeasure.takeIf { it in measures } ?: measures.first()
    val inGroup = runs.filter { group == null || it.planned.type.group == group }
    val points = charted(measure, inGroup)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.run_compare_title), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            measures.forEach {
                FilterChip(selected = it == measure, onClick = { chosenMeasure = it }, label = { Text(stringResource(it.label)) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = group == null, onClick = { group = null }, label = { Text(stringResource(R.string.run_compare_all)) })
            RunGroup.entries.filter { candidate -> runs.any { it.planned.type.group == candidate } }.forEach {
                FilterChip(selected = it == group, onClick = { group = it }, label = { Text(stringResource(it.labelRes)) })
            }
        }
        if (points.isEmpty()) {
            Text(stringResource(R.string.run_compare_none))
            return@Column
        }
        val verdicts = when (measure) {
            Measure.PACE -> points.mapNotNull { it.paceVerdict }
            Measure.HEART_RATE -> points.mapNotNull { it.heartRateVerdict }
            Measure.DISTANCE -> emptyList()
        }
        if (verdicts.isNotEmpty()) {
            Text(pluralStringResource(R.plurals.run_compare_on_target, verdicts.size, verdicts.count { it == Verdict.ON_TARGET }, verdicts.size))
        }
        ComparisonLines(points, measure)
    }
}

@Composable
private fun ComparisonLines(points: List<RunComparison>, measure: Measure) {
    val planned = points.map { it.plannedValue(measure) ?: 0.0 }
    val actual = points.map { it.actualValue(measure) ?: 0.0 }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(planned, actual) {
        modelProducer.runTransaction {
            lineModel {
                series(x = points.indices.toList(), y = planned)
                series(x = points.indices.toList(), y = actual)
            }
        }
    }
    val plannedColor = MaterialTheme.colorScheme.primary
    val actualColor = MaterialTheme.colorScheme.tertiary
    val locale = currentLocale()
    val bottom = remember(points, locale) {
        CartesianValueFormatter { _, value, _ -> points.getOrNull(value.toInt())?.planned?.date?.formattedMonthDay(locale).orEmpty() }
    }
    val side = remember(measure) {
        CartesianValueFormatter { _, value, _ ->
            when (measure) {
                Measure.PACE -> RunSetupForm.formatTime(value.roundToInt())
                Measure.HEART_RATE -> value.roundToInt().toString()
                Measure.DISTANCE -> formatMiles(value)
            }
        }
    }
    val values = planned + actual
    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    LineCartesianLayer.LineProvider.series(rememberPointedLine(plannedColor), rememberPointedLine(actualColor)),
                    // Drawn close around the values, so the gap between the lines shows.
                    rangeProvider = CartesianLayerRangeProvider.fixed(minY = values.min() * 0.95, maxY = values.max() * 1.05),
                ),
                startAxis = VerticalAxis.rememberStart(valueFormatter = side),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottom),
            ),
            modelProducer = modelProducer,
            scrollState = rememberLatestFirstScrollState(),
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.run_chart_planned_key), color = plannedColor, style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.run_chart_actual_key), color = actualColor, style = MaterialTheme.typography.labelLarge)
    }
    val hint = when (measure) {
        Measure.PACE -> R.string.run_compare_pace_hint
        Measure.HEART_RATE -> R.string.run_compare_heart_rate_hint
        Measure.DISTANCE -> null
    }
    hint?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
}
