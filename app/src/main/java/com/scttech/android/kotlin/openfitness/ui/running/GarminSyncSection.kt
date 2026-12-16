package com.scttech.android.kotlin.openfitness.ui.running

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.VisualTransformation
import com.scttech.android.kotlin.openfitness.data.garmin.GarminStep
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.garmin.SyncProblem
import com.scttech.android.kotlin.openfitness.data.garmin.SyncState
import com.scttech.android.kotlin.openfitness.ui.common.ConfirmDialog
import com.scttech.android.kotlin.openfitness.data.garmin.SkipReason

private const val KEY_PAGE = "https://connect.garmin.com/app/settings/personalApiToken"

/** Holds the Garmin API key, which can be shown to check it, and offers to sync with it. */
@Composable
internal fun GarminSyncSection(
    savedKey: String?,
    state: SyncState,
    onSaveKey: (String) -> Unit,
    onRemoveKey: () -> Unit,
    onSync: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var confirmingRemove by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.garmin_sync_title), style = MaterialTheme.typography.titleMedium)
        // Not saved across process death, so the key is never written to the saved state.
        var key by remember(savedKey) { mutableStateOf(savedKey.orEmpty()) }
        var shown by remember { mutableStateOf(false) }
        val syncing = state is SyncState.Running
        Text(
            stringResource(if (savedKey == null) R.string.garmin_key_hint else R.string.garmin_sync_hint),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = { uriHandler.openUri(KEY_PAGE) }) { Text(stringResource(R.string.garmin_key_open)) }
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text(stringResource(R.string.garmin_key_label)) },
            visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            trailingIcon = {
                IconButton(onClick = { shown = !shown }) {
                    Icon(
                        if (shown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(if (shown) R.string.garmin_key_hide else R.string.garmin_key_show),
                    )
                }
            },
            // A long key wraps when shown, so all of it can be checked.
            singleLine = !shown,
            modifier = Modifier.fillMaxWidth(),
        )
        // Keys have no spaces; any picked up while copying are dropped.
        val entered = key.filterNot { it.isWhitespace() }
        val changed = entered.isNotEmpty() && entered != savedKey
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (changed || savedKey == null) {
                Button(onClick = { onSaveKey(entered) }, enabled = changed && !syncing) {
                    Text(stringResource(R.string.garmin_key_save))
                }
            } else {
                Button(onClick = onSync, enabled = !syncing) { Text(stringResource(R.string.garmin_sync)) }
            }
            if (savedKey != null) {
                TextButton(onClick = { confirmingRemove = true }, enabled = !syncing) {
                    Text(stringResource(R.string.garmin_key_remove))
                }
            }
        }
        when (state) {
            SyncState.Idle -> Unit
            is SyncState.Running -> {
                if (state.waiting) Text(stringResource(R.string.garmin_retrying))
                val total = state.total
                if (total == null || total == 0) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.garmin_checking))
                } else {
                    LinearProgressIndicator(progress = { state.done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.garmin_progress, state.done + 1, total))
                }
            }
            is SyncState.Finished -> {
                Text(
                    if (state.added == 0) {
                        stringResource(R.string.garmin_up_to_date)
                    } else {
                        pluralStringResource(R.plurals.garmin_added, state.added, state.added)
                    },
                    color = MaterialTheme.colorScheme.primary,
                )
                state.skipped.forEach { (reason, count) ->
                    val message = when (reason) {
                        SkipReason.NOT_A_RUN -> R.plurals.garmin_skipped_other_sport
                        SkipReason.NO_FILE -> R.plurals.garmin_skipped_no_file
                        SkipReason.UNREADABLE -> R.plurals.garmin_skipped
                        SkipReason.NO_DISTANCE -> R.plurals.garmin_skipped_no_distance
                    }
                    Text(pluralStringResource(message, count, count))
                }
            }
            is SyncState.Failed -> {
                val message = when (state.problem) {
                    SyncProblem.KEY_REFUSED -> R.string.garmin_key_refused
                    SyncProblem.TOO_MANY_REQUESTS -> R.string.garmin_too_many
                    SyncProblem.SERVER -> R.string.garmin_server_error
                    SyncProblem.NETWORK -> R.string.garmin_network_error
                }
                Text(stringResource(message), color = MaterialTheme.colorScheme.error)
                state.error?.let { error ->
                    val step = when (error.step) {
                        GarminStep.SIGN_IN -> R.string.garmin_step_sign_in
                        GarminStep.LIST -> R.string.garmin_step_list
                        GarminStep.DOWNLOAD -> R.string.garmin_step_download
                    }
                    Text(stringResource(R.string.garmin_error_detail, error.status, stringResource(step)))
                }
                if (state.added > 0) Text(pluralStringResource(R.plurals.garmin_added, state.added, state.added))
            }
        }
    }
    if (confirmingRemove) {
        ConfirmDialog(
            title = stringResource(R.string.garmin_key_remove),
            text = stringResource(R.string.garmin_key_remove_message),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { confirmingRemove = false; onRemoveKey() },
            onDismiss = { confirmingRemove = false },
        )
    }
}
