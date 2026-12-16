package com.scttech.android.kotlin.openfitness.ui.running

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.RunAlternative
import com.scttech.android.kotlin.openfitness.domain.running.SwapReason

internal val SWAP_REASONS = mapOf(
    SwapReason.AS_PLANNED to R.string.run_swap_as_planned,
    SwapReason.SPEED_BY_FEEL to R.string.run_swap_by_feel,
    SwapReason.ON_HILLS to R.string.run_swap_hills,
    SwapReason.SHORT_TEMPO to R.string.run_swap_short_tempo,
    SwapReason.ON_REPS to R.string.run_swap_reps,
    SwapReason.BROKEN_TEMPO to R.string.run_swap_broken_tempo,
    SwapReason.OUT_AND_BACK to R.string.run_swap_out_and_back,
    SwapReason.STEADY_TEMPO to R.string.run_swap_steady_tempo,
    SwapReason.RELAXED_LONG to R.string.run_swap_relaxed_long,
    SwapReason.EASIER to R.string.run_swap_easier,
    SwapReason.PLAIN_EASY to R.string.run_swap_plain_easy,
)

private val SwapReason.messageRes: Int
    @StringRes get() = SWAP_REASONS.getValue(this)

/** Runs that could stand in for this one, each with why and what it would be. */
@Composable
internal fun RunAlternatives(alternatives: List<RunAlternative>, easyPace: Int, onUse: (RunAlternative) -> Unit) {
    if (alternatives.isEmpty()) return
    val resources = LocalResources.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.run_swap_title), style = MaterialTheme.typography.titleMedium)
        alternatives.forEach { alternative ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(resources.runTitle(alternative.run, easyPace), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(alternative.reason.messageRes))
                    Text(resources.runSteps(alternative.run), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { onUse(alternative) }) { Text(stringResource(R.string.run_swap_use)) }
                }
            }
        }
    }
}
