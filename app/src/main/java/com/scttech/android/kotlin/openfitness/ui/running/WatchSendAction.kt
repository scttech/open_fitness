package com.scttech.android.kotlin.openfitness.ui.running

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.KeepScreenOn
import com.scttech.android.kotlin.openfitness.ui.common.formattedMonthDay

/** The title bar's "send to watch" button, with the window that stays open while the watch fetches. */
@Composable
internal fun WatchSendAction(modifier: Modifier = Modifier, viewModel: WatchSendViewModel = hiltViewModel()) {
    val send by viewModel.send.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val locale = resources.configuration.locales[0]
    IconButton(
        modifier = modifier,
        onClick = {
            viewModel.start(
                planName = { run ->
                    resources.getString(
                        R.string.watch_workout_name,
                        run.date.formattedMonthDay(locale),
                        resources.getString(run.type.labelRes),
                    )
                },
                savedName = { saved -> saved.name.ifBlank { resources.getString(saved.draft.type.labelRes) } },
                stepName = resources::watchStepName,
            )
        },
    ) {
        Icon(painterResource(R.drawable.ic_watch_sync), contentDescription = stringResource(R.string.watch_send))
    }
    send?.let { WatchSendDialog(it, onDismiss = viewModel::stop) }
}

/** Says what to do on the watch and how far it has got. */
@Composable
private fun WatchSendDialog(send: WatchSend, onDismiss: () -> Unit) {
    KeepScreenOn()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.watch_send)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    send.failed -> Text(stringResource(R.string.watch_send_failed), color = MaterialTheme.colorScheme.error)
                    send.names.isEmpty() -> Text(stringResource(R.string.watch_send_nothing))
                    else -> Text(stringResource(R.string.watch_send_instructions))
                }
                send.names.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (!send.failed && send.names.isNotEmpty()) {
                    Text(stringResource(R.string.watch_send_progress, send.sent, send.names.size))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_send_done)) } },
    )
}
