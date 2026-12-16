package com.scttech.android.kotlin.openfitness.ui.running

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout

/** The miles each week of a plan asks for, and those [actual]ly run so far, the whole plan on screen at once. */
@Composable
internal fun PlanMileageChart(
    workouts: List<RunWorkout>,
    easyPace: Int,
    modifier: Modifier = Modifier,
    actual: Map<Int, Double> = emptyMap(),
) {
    val weeks = remember(workouts, easyPace) {
        workouts.groupBy { it.week }.toSortedMap()
            .map { (week, runs) -> week to runs.sumOf { it.estimatedMiles(easyPace) } }
    }
    if (weeks.isEmpty()) return
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(weeks, actual) {
        val run = weeks.indices.filter { weeks[it].first in actual }
        modelProducer.runTransaction {
            lineModel {
                series(x = weeks.indices.toList(), y = weeks.map { it.second })
                if (run.isNotEmpty()) series(x = run, y = run.map { actual.getValue(weeks[it].first) })
            }
        }
    }
    val plannedColor = MaterialTheme.colorScheme.primary
    val actualColor = MaterialTheme.colorScheme.tertiary
    val plannedLine = LineCartesianLayer.rememberLine(fill = LineCartesianLayer.LineFill.single(Fill(plannedColor)))
    // Points too, so that a first week, which makes no line, still shows.
    val actualLine = rememberPointedLine(actualColor)
    val bottom = remember(weeks) {
        CartesianValueFormatter { _, value, _ -> weeks.getOrNull(value.toInt())?.first?.toString().orEmpty() }
    }
    val side = CartesianValueFormatter { _, value, _ -> formatMiles(value) }
    Column(modifier) {
        Text(stringResource(R.string.run_chart_plan), style = MaterialTheme.typography.titleMedium)
        ProvideVicoTheme(rememberM3VicoTheme()) {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(LineCartesianLayer.LineProvider.series(plannedLine, actualLine)),
                    startAxis = VerticalAxis.rememberStart(valueFormatter = side),
                    bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottom),
                ),
                modelProducer = modelProducer,
                zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
                modifier = Modifier.fillMaxWidth().height(200.dp).padding(top = 8.dp),
            )
        }
        if (actual.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.run_chart_planned_key), color = plannedColor, style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.run_chart_actual_key), color = actualColor, style = MaterialTheme.typography.labelLarge)
            }
        }
        Text(stringResource(R.string.run_chart_plan_hint), style = MaterialTheme.typography.bodySmall)
    }
}

/** A line in [color] with a point at each value, so that a lone value still shows. */
@Composable
internal fun rememberPointedLine(color: Color): LineCartesianLayer.Line = LineCartesianLayer.rememberLine(
    fill = LineCartesianLayer.LineFill.single(Fill(color)),
    pointProvider = LineCartesianLayer.PointProvider.single(
        LineCartesianLayer.Point(rememberShapeComponent(Fill(color), CircleShape), size = 6.dp),
    ),
)
