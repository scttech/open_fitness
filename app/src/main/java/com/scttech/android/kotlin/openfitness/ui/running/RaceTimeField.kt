package com.scttech.android.kotlin.openfitness.ui.running

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.RaceDistance
import kotlin.math.roundToInt

/** The times offered by a picker, [step] seconds apart. */
private data class TimeChoices(val fastest: Int, val slowest: Int, val step: Int, val typical: Int) {
    fun nearest(seconds: Int): Int =
        (((seconds - fastest).toDouble() / step).roundToInt() * step + fastest).coerceIn(fastest, slowest)
}

private val RaceDistance.timeChoices: TimeChoices
    get() = when (this) {
        RaceDistance.FIVE_K -> TimeChoices(14 * 60, 60 * 60, 5, 30 * 60)
        RaceDistance.TEN_K -> TimeChoices(29 * 60, 120 * 60, 10, 60 * 60)
        RaceDistance.HALF_MARATHON -> TimeChoices(60 * 60, 240 * 60, 30, 135 * 60)
        RaceDistance.MARATHON -> TimeChoices(120 * 60, 480 * 60, 60, 270 * 60)
    }

/** Seconds per mile. */
private val easyPaceChoices = TimeChoices(4 * 60, 20 * 60, 5, 10 * 60)

/** Where to start the picker when nothing better is known about the runner. */
internal fun typicalSeconds(distance: RaceDistance): Int = distance.timeChoices.typical

@Composable
private fun timeAndPace(distance: RaceDistance, seconds: Int): String = stringResource(
    R.string.run_time_and_pace,
    RunSetupForm.formatTime(seconds),
    stringResource(R.string.run_per_mile, RunSetupForm.formatTime((seconds / distance.miles).roundToInt())),
)

/** A finishing time for [distance], picked while seeing the pace it means. [onClear] makes it optional. */
@Composable
internal fun RaceTimeField(
    @StringRes label: Int,
    distance: RaceDistance,
    seconds: Int?,
    suggestion: Int,
    onChange: (Int) -> Unit,
    onClear: (() -> Unit)? = null,
) {
    PickerField(
        label = label,
        choices = distance.timeChoices,
        seconds = seconds,
        suggestion = suggestion,
        summary = { timeAndPace(distance, it) },
        headline = { RunSetupForm.formatTime(it) },
        detail = { perMile((it / distance.miles).roundToInt()) },
        onChange = onChange,
        onClear = onClear,
    )
}

/** A running pace, in seconds per mile. [onClear] makes it optional. */
@Composable
internal fun PaceField(
    @StringRes label: Int,
    seconds: Int?,
    onChange: (Int) -> Unit,
    onClear: (() -> Unit)? = null,
) {
    PickerField(
        label = label,
        choices = easyPaceChoices,
        seconds = seconds,
        suggestion = easyPaceChoices.typical,
        summary = { perMile(it) },
        headline = { RunSetupForm.formatTime(it) },
        detail = { stringResource(R.string.run_minutes_per_mile) },
        onChange = onChange,
        onClear = onClear,
    )
}

@Composable
private fun perMile(seconds: Int): String = stringResource(R.string.run_per_mile, RunSetupForm.formatTime(seconds))

/** A labelled button showing the chosen time, which opens the picker. */
@Composable
private fun PickerField(
    @StringRes label: Int,
    choices: TimeChoices,
    seconds: Int?,
    suggestion: Int,
    summary: @Composable (Int) -> String,
    headline: @Composable (Int) -> String,
    detail: @Composable (Int) -> String,
    onChange: (Int) -> Unit,
    onClear: (() -> Unit)? = null,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { picking = true }) {
                Text(seconds?.let { summary(it) } ?: stringResource(R.string.run_choose_time))
            }
            if (seconds != null && onClear != null) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.run_clear)) }
            }
        }
    }
    if (picking) {
        PickerDialog(
            label = label,
            choices = choices,
            initial = seconds ?: suggestion,
            headline = headline,
            detail = detail,
            onConfirm = { picking = false; onChange(it) },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun PickerDialog(
    @StringRes label: Int,
    choices: TimeChoices,
    initial: Int,
    headline: @Composable (Int) -> String,
    detail: @Composable (Int) -> String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var seconds by rememberSaveable { mutableIntStateOf(choices.nearest(initial)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(label)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(headline(seconds), style = MaterialTheme.typography.displayMedium)
                Text(
                    detail(seconds),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // The slider gets close; the buttons land exactly.
                Slider(
                    value = seconds.toFloat(),
                    onValueChange = { seconds = choices.nearest(it.roundToInt()) },
                    valueRange = choices.fastest.toFloat()..choices.slowest.toFloat(),
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    FilledTonalIconButton(onClick = { seconds = choices.nearest(seconds - choices.step) }) {
                        Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.run_faster))
                    }
                    FilledTonalIconButton(onClick = { seconds = choices.nearest(seconds + choices.step) }) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.run_slower))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(seconds) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
