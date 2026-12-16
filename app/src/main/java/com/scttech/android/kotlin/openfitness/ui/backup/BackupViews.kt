package com.scttech.android.kotlin.openfitness.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.backup.BackupProblem
import com.scttech.android.kotlin.openfitness.domain.backup.BackupManifest
import com.scttech.android.kotlin.openfitness.ui.common.ConfirmDialog
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.common.localDate
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private const val ZIP_TYPE = "application/zip"

/** What the buttons of [BackupCard] do. */
internal class BackupActions(val export: () -> Unit, val restore: () -> Unit)

/**
 * The file pickers and dialogs behind [BackupCard]. Call it at the top of the screen: restoring clears the
 * current profile, which takes the screen's content, and anything composed inside it, away.
 *
 * [onRestored] runs once the user has seen that it worked.
 */
@Composable
internal fun rememberBackupActions(onRestored: () -> Unit, viewModel: BackupViewModel = hiltViewModel()): BackupActions {
    val fileName = stringResource(R.string.backup_file_name, Clock.System.todayIn(TimeZone.currentSystemDefault()).toString())
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ZIP_TYPE)) { uri ->
        uri?.let(viewModel::export)
    }
    val restore = rememberRestoreLauncher(viewModel)
    BackupDialogs(viewModel, onRestored)
    return BackupActions(export = { export.launch(fileName) }, restore = restore)
}

@Composable
internal fun BackupCard(actions: BackupActions) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.backup_description), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = actions.export) { Text(stringResource(R.string.backup_export)) }
                OutlinedButton(onClick = actions.restore) { Text(stringResource(R.string.backup_restore)) }
            }
        }
    }
}

/** Restore alone, for a phone with nothing on it yet. */
@Composable
internal fun RestoreButton(modifier: Modifier = Modifier, viewModel: BackupViewModel = hiltViewModel()) {
    TextButton(onClick = rememberRestoreLauncher(viewModel), modifier = modifier) {
        Text(stringResource(R.string.backup_restore))
    }
    // The profile list refreshes by itself.
    BackupDialogs(viewModel, onRestored = {})
}

@Composable
private fun rememberRestoreLauncher(viewModel: BackupViewModel): () -> Unit {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::open)
    }
    // Some file providers don't know a zip when they see one.
    return { picker.launch(arrayOf(ZIP_TYPE, "application/octet-stream")) }
}

@Composable
private fun BackupDialogs(viewModel: BackupViewModel, onRestored: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        BackupState.Idle -> Unit
        BackupState.Working -> WorkingDialog()
        BackupState.Exported -> MessageDialog(R.string.backup_exported, viewModel::dismiss)
        BackupState.Restored -> MessageDialog(R.string.backup_restored) {
            viewModel.dismiss()
            onRestored()
        }
        is BackupState.Failed -> MessageDialog(current.problem.messageRes, viewModel::dismiss)
        is BackupState.Confirm -> ConfirmRestore(current.manifest, viewModel::restore, viewModel::dismiss)
    }
}

@Composable
private fun ConfirmRestore(manifest: BackupManifest, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val date = Instant.fromEpochMilliseconds(manifest.createdAtEpochMillis).localDate().formatted()
    ConfirmDialog(
        title = stringResource(R.string.backup_restore_title),
        text = stringResource(R.string.backup_restore_message, date, manifest.profileNames.joinToString()),
        confirmLabel = stringResource(R.string.backup_replace),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun WorkingDialog() {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {},
        title = { Text(stringResource(R.string.backup_working)) },
        text = { CircularProgressIndicator() },
    )
}

@Composable
private fun MessageDialog(@StringRes message: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
        text = { Text(stringResource(message)) },
    )
}

private val BackupProblem.messageRes: Int
    @StringRes get() = BACKUP_PROBLEM_MESSAGES.getValue(this)

internal val BACKUP_PROBLEM_MESSAGES = mapOf(
    BackupProblem.NOT_A_BACKUP to R.string.backup_problem_not_a_backup,
    BackupProblem.NEWER_VERSION to R.string.backup_problem_newer,
    BackupProblem.SYNC_RUNNING to R.string.backup_problem_syncing,
    BackupProblem.FAILED to R.string.backup_problem_failed,
)
