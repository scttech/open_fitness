package com.scttech.android.kotlin.openfitness.ui.running

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.RunCategory
import com.scttech.android.kotlin.openfitness.domain.running.RunDraft
import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.TrainingPaces
import com.scttech.android.kotlin.openfitness.domain.running.editedWorkout
import com.scttech.android.kotlin.openfitness.ui.common.formattedWeekdayMonthDay
import androidx.compose.runtime.remember
import com.scttech.android.kotlin.openfitness.domain.running.RunAlternative
import com.scttech.android.kotlin.openfitness.domain.running.alternativesFor

/** Changes one run of a saved plan, showing what it will become. */
@Composable
internal fun RunEditScreen(
    edit: RunEdit,
    setup: RunSetup,
    paces: TrainingPaces,
    onType: (RunType) -> Unit,
    onDraft: (RunDraft) -> Unit,
    onSave: () -> Unit,
    onSwap: (RunAlternative) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(edit.workout.date.formattedWeekdayMonthDay()) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val draft = edit.draft
        val result = editedWorkout(edit.workout, edit.initial, draft, setup, paces)
        val resources = LocalResources.current
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(resources.runTitle(result, paces.easy.middle), style = MaterialTheme.typography.titleMedium)
                    Text(resources.runSteps(result))
                }
            }
            Button(onClick = onSave, enabled = draft != edit.initial, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.run_save_changes))
            }
            val alternatives = remember(edit.workout, setup) { alternativesFor(edit.workout, setup, paces) }
            // Gone once the run is being changed by hand, so that nothing typed is lost to a swap.
            if (draft == edit.initial) RunAlternatives(alternatives, paces.easy.middle, onSwap)
            DraftFields(draft, onDraft)
            if (draft.type in RunDraft.HEART_RATE_TYPES) HeartRateFields(draft, setup.maxHeartRate, onDraft)
            Text(stringResource(R.string.run_change_type), style = MaterialTheme.typography.titleMedium)
            RunCategory.entries.forEach { TypeChoices(it, draft.type, onType) }
        }
    }
}
