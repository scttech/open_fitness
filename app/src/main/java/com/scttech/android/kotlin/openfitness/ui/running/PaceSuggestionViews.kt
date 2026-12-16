package com.scttech.android.kotlin.openfitness.ui.running

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.FitnessEvidence
import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.paces
import com.scttech.android.kotlin.openfitness.ui.common.formatted

/** Which run a fitness figure was taken from. */
@Composable
internal fun effortSource(effort: FitnessEvidence): String = stringResource(
    R.string.run_effort_source,
    stringResource(effort.distance.labelRes),
    RunSetupForm.formatTime(effort.seconds),
    effort.date.formatted(),
)

/** Offers the paces a recent effort supports, showing what would change. */
@Composable
internal fun PaceSuggestionCard(effort: FitnessEvidence, setup: RunSetup, onUpdate: () -> Unit, onKeep: () -> Unit) {
    val current = setup.paces()
    val suggested = setup.copy(fitness = effort.fitness).paces()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.run_suggestion_title), style = MaterialTheme.typography.titleMedium)
            Text(effortSource(effort))
            PaceChange(R.string.run_suggestion_easy, current.easy.middle, suggested.easy.middle)
            PaceChange(R.string.run_suggestion_tempo, current.tempo.middle, suggested.tempo.middle)
            PaceChange(R.string.run_suggestion_interval, current.interval.middle, suggested.interval.middle)
            Text(stringResource(R.string.run_suggestion_note), style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onUpdate) { Text(stringResource(R.string.run_update_paces)) }
                TextButton(onClick = onKeep) { Text(stringResource(R.string.run_suggestion_keep)) }
            }
        }
    }
}

@Composable
private fun PaceChange(label: Int, from: Int, to: Int) {
    Text(stringResource(label, RunSetupForm.formatTime(from), RunSetupForm.formatTime(to)))
}
