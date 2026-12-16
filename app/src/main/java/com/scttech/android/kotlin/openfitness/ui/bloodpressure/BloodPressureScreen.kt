package com.scttech.android.kotlin.openfitness.ui.bloodpressure

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.BloodPressureCategory
import com.scttech.android.kotlin.openfitness.domain.model.BloodPressureEntry
import com.scttech.android.kotlin.openfitness.ui.common.EmptyState
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.common.formattedMonthDay
import com.scttech.android.kotlin.openfitness.ui.common.rememberLatestFirstScrollState
import kotlin.math.ceil

private const val MAX_READING = 300
private const val MAX_PULSE = 250

/** Upper edge of the healthy range for each number: normal is below 120 over below 80. */
private const val HEALTHY_SYSTOLIC = 120.0
private const val HEALTHY_DIASTOLIC = 80.0

/** Keeps both healthy-range lines in view and trims the empty space under the lowest reading. */
private val BloodPressureRange = object : CartesianLayerRangeProvider {
    override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) =
        (minOf(minY, HEALTHY_DIASTOLIC) / 10).toInt() * 10.0 - 10.0

    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
        (ceil(maxOf(maxY, HEALTHY_SYSTOLIC) / 10) * 10.0) + 10.0
}

@Composable
internal fun BloodPressureRoute(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    viewModel: BloodPressureViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BloodPressureScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onAddEntry = viewModel::addEntry,
        onDeleteEntry = viewModel::deleteEntry,
        modifier = modifier,
    )
}

@Composable
internal fun BloodPressureScreen(
    uiState: BloodPressureUiState,
    onBackClick: () -> Unit,
    onAddEntry: (systolic: Int, diastolic: Int, pulse: Int?) -> Unit,
    onDeleteEntry: (BloodPressureEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.blood_pressure)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.log_blood_pressure))
            }
        },
    ) { padding ->
        when (uiState) {
            BloodPressureUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is BloodPressureUiState.Success -> {
                if (uiState.entries.isEmpty()) {
                    EmptyState(stringResource(R.string.no_blood_pressure_entries), Modifier.padding(padding))
                } else {
                    Column(modifier = Modifier.padding(padding)) {
                        BloodPressureChart(entries = uiState.entries, modifier = Modifier.fillMaxWidth().height(220.dp).padding(16.dp))
                        Text(
                            stringResource(R.string.blood_pressure_chart_legend),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(uiState.entries.reversed(), key = { it.id }) { entry ->
                                BloodPressureEntryRow(entry = entry, onDelete = { onDeleteEntry(entry) })
                            }
                            item {
                                Text(
                                    stringResource(R.string.blood_pressure_disclaimer),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBloodPressureDialog(
            onConfirm = { systolic, diastolic, pulse ->
                onAddEntry(systolic, diastolic, pulse)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun AddBloodPressureDialog(
    onConfirm: (systolic: Int, diastolic: Int, pulse: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var systolicText by remember { mutableStateOf("") }
    var diastolicText by remember { mutableStateOf("") }
    var pulseText by remember { mutableStateOf("") }

    val systolic = systolicText.toIntOrNull()?.takeIf { it in 1..MAX_READING }
    val diastolic = diastolicText.toIntOrNull()?.takeIf { it in 1..MAX_READING }
    val pulse = pulseText.toIntOrNull()?.takeIf { it in 1..MAX_PULSE }
    val pulseValid = pulseText.isBlank() || pulse != null
    val valid = systolic != null && diastolic != null && systolic > diastolic && pulseValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.log_blood_pressure)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(systolicText, { systolicText = it }, R.string.systolic_mmhg)
                NumberField(diastolicText, { diastolicText = it }, R.string.diastolic_mmhg)
                NumberField(pulseText, { pulseText = it }, R.string.pulse_bpm_optional)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (systolic != null && diastolic != null) onConfirm(systolic, diastolic, pulse) },
                enabled = valid,
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, @StringRes label: Int) {
    OutlinedTextField(
        value = value,
        onValueChange = { new -> onValueChange(new.filter { it.isDigit() }.take(3)) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun BloodPressureChart(entries: List<BloodPressureEntry>, modifier: Modifier = Modifier) {
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(entries) {
        modelProducer.runTransaction {
            lineModel {
                series(x = entries.indices.toList(), y = entries.map { it.systolic })
                series(x = entries.indices.toList(), y = entries.map { it.diastolic })
            }
        }
    }

    val locale = currentLocale()
    val bottomFormatter = remember(entries, locale) {
        CartesianValueFormatter { _, value, _ -> entries.getOrNull(value.toInt())?.date?.formattedMonthDay(locale).orEmpty() }
    }

    val healthyColor = MaterialTheme.colorScheme.tertiary
    val healthyLine = rememberLineComponent(fill = Fill(healthyColor), thickness = 1.dp)
    val healthyLabel = rememberTextComponent(
        style = MaterialTheme.typography.labelSmall.copy(color = healthyColor, fontSize = 10.sp),
    )
    val systolicLabel = stringResource(R.string.bp_healthy_below, HEALTHY_SYSTOLIC.toInt())
    val diastolicLabel = stringResource(R.string.bp_healthy_below, HEALTHY_DIASTOLIC.toInt())
    val decorations = remember(healthyLine, healthyLabel, systolicLabel, diastolicLabel) {
        listOf(
            HorizontalLine(y = { HEALTHY_SYSTOLIC }, line = healthyLine, labelComponent = healthyLabel, label = { systolicLabel }),
            HorizontalLine(y = { HEALTHY_DIASTOLIC }, line = healthyLine, labelComponent = healthyLabel, label = { diastolicLabel }),
        )
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(rangeProvider = BloodPressureRange),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottomFormatter),
                decorations = decorations,
            ),
            modelProducer = modelProducer,
            scrollState = rememberLatestFirstScrollState(),
            modifier = modifier,
        )
    }
}

@Composable
private fun BloodPressureEntryRow(entry: BloodPressureEntry, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.blood_pressure_reading, entry.systolic, entry.diastolic),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(stringResource(entry.category.labelRes()), style = MaterialTheme.typography.bodyMedium)
                val pulse = entry.pulse
                val details = if (pulse != null) {
                    stringResource(R.string.date_and_pulse, entry.date.formatted(), pulse)
                } else {
                    entry.date.formatted()
                }
                Text(details, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_entry))
            }
        }
    }
}

@StringRes
private fun BloodPressureCategory.labelRes(): Int = when (this) {
    BloodPressureCategory.NORMAL -> R.string.bp_category_normal
    BloodPressureCategory.ELEVATED -> R.string.bp_category_elevated
    BloodPressureCategory.STAGE_1 -> R.string.bp_category_stage_1
    BloodPressureCategory.STAGE_2 -> R.string.bp_category_stage_2
    BloodPressureCategory.CRISIS -> R.string.bp_category_crisis
}
