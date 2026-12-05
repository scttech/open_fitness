package com.scttech.android.kotlin.openfitness.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import com.scttech.android.kotlin.openfitness.ui.common.ConfirmDialog
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.UiText
import com.scttech.android.kotlin.openfitness.ui.common.asString
import com.scttech.android.kotlin.openfitness.ui.common.displayName
import com.scttech.android.kotlin.openfitness.ui.common.formatMinutes
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import java.time.format.TextStyle

private val EDITABLE_KINDS = listOf(
    ScheduledEventKind.WORKOUT,
    ScheduledEventKind.PROGRAM_SESSION,
    ScheduledEventKind.CUSTOM,
)

private val REMINDER_OPTIONS: List<Pair<Int?, UiText>> = listOf(
    null to UiText.Resource(R.string.no_reminder),
    0 to UiText.Resource(R.string.at_start_time),
    10 to UiText.Plural(R.plurals.minutes_before, 10),
    30 to UiText.Plural(R.plurals.minutes_before, 30),
    60 to UiText.Plural(R.plurals.hours_before, 1),
)

/** The dialog the editor has open, if any. */
private enum class EditorDialog { DATE, REPEAT_UNTIL, TIME, DELETE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduleEditorRoute(
    onBackClick: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<EditorDialog?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            ScheduleEditorTopBar(
                isEditing = state.isEditing,
                canSave = state.canSave,
                onBackClick = onBackClick,
                onDeleteClick = { dialog = EditorDialog.DELETE },
                onSaveClick = { viewModel.save(onSaved) },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            FullScreenLoading(Modifier.padding(padding))
        } else {
            ScheduleEditorForm(
                state = state,
                viewModel = viewModel,
                onOpenDialog = { dialog = it },
                modifier = Modifier.padding(padding),
            )
        }
    }

    dialog?.let {
        EditorDialogHost(
            dialog = it,
            state = state,
            viewModel = viewModel,
            onSaved = onSaved,
            onDismiss = { dialog = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorTopBar(
    isEditing: Boolean,
    canSave: Boolean,
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSaveClick: () -> Unit,
) {
    TopAppBar(
        title = { Text(stringResource(if (isEditing) R.string.edit_schedule else R.string.schedule)) },
        navigationIcon = {
            IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
        },
        actions = {
            if (isEditing) {
                IconButton(onClick = onDeleteClick) { Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete)) }
            }
            TextButton(enabled = canSave, onClick = onSaveClick) { Text(stringResource(R.string.save)) }
        },
    )
}

@Composable
private fun ScheduleEditorForm(
    state: ScheduleEditorUiState,
    viewModel: ScheduleEditorViewModel,
    onOpenDialog: (EditorDialog) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.isWorkoutLocked) {
            Text(state.title, style = MaterialTheme.typography.headlineSmall)
        } else {
            KindChips(selected = state.kind, onSelect = viewModel::setKind)
            SubjectField(state, viewModel)
        }

        LabeledRow(stringResource(R.string.date)) {
            OutlinedButton(onClick = { onOpenDialog(EditorDialog.DATE) }) { Text(state.date.formatted()) }
        }

        StartTimeRow(
            startMinutes = state.startMinutes,
            onToggle = { on -> viewModel.setStartMinutes(if (on) DEFAULT_START_MINUTES else null) },
            onTimeClick = { onOpenDialog(EditorDialog.TIME) },
        )

        if (state.startMinutes != null) {
            ReminderPicker(selected = state.reminderMinutesBefore, onSelect = viewModel::setReminder)
        }

        RepeatSection(
            repeatDays = state.repeatDays,
            repeatUntil = state.repeatUntil,
            onToggleDay = viewModel::toggleRepeatDay,
            onUntilClick = { onOpenDialog(EditorDialog.REPEAT_UNTIL) },
            onClearUntil = { viewModel.setRepeatUntil(null) },
        )

        OutlinedTextField(
            value = state.notes,
            onValueChange = viewModel::setNotes,
            label = { Text(stringResource(R.string.notes)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
    }
}

@Composable
private fun KindChips(selected: ScheduledEventKind, onSelect: (ScheduledEventKind) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EDITABLE_KINDS.forEach { kind ->
            FilterChip(
                selected = selected == kind,
                onClick = { onSelect(kind) },
                label = { Text(stringResource(kind.labelRes)) },
            )
        }
    }
}

/** What is being scheduled: a saved workout, a program, or a free-form title. */
@Composable
private fun SubjectField(state: ScheduleEditorUiState, viewModel: ScheduleEditorViewModel) {
    when (state.kind) {
        ScheduledEventKind.WORKOUT -> Picker(
            label = stringResource(R.string.workout),
            value = state.workouts.firstOrNull { it.id == state.workoutId }?.name,
            options = state.workouts.map { it.name to { viewModel.selectWorkout(it) } },
            emptyMessage = stringResource(R.string.no_saved_workouts),
        )
        ScheduledEventKind.PROGRAM_SESSION, ScheduledEventKind.PROGRAM_TEST -> Picker(
            label = stringResource(R.string.program),
            value = state.programs.firstOrNull { it.id == state.programId }?.name,
            options = state.programs.map { it.name to { viewModel.selectProgram(it) } },
            emptyMessage = stringResource(R.string.no_programs_yet),
        )
        ScheduledEventKind.CUSTOM -> OutlinedTextField(
            value = state.title,
            onValueChange = viewModel::setTitle,
            label = { Text(stringResource(R.string.title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StartTimeRow(startMinutes: Int?, onToggle: (Boolean) -> Unit, onTimeClick: () -> Unit) {
    LabeledRow(stringResource(R.string.time)) {
        Switch(checked = startMinutes != null, onCheckedChange = onToggle)
        if (startMinutes != null) {
            OutlinedButton(onClick = onTimeClick, modifier = Modifier.padding(start = 12.dp)) {
                Text(formatMinutes(startMinutes))
            }
        }
    }
}

@Composable
private fun ReminderPicker(selected: Int?, onSelect: (Int?) -> Unit) {
    Picker(
        label = stringResource(R.string.reminder),
        value = REMINDER_OPTIONS.first { it.first == selected }.second.asString(),
        options = REMINDER_OPTIONS.map { (minutes, label) -> label.asString() to { onSelect(minutes) } },
        emptyMessage = "",
    )
}

@Composable
private fun RepeatSection(
    repeatDays: Set<DayOfWeek>,
    repeatUntil: LocalDate?,
    onToggleDay: (DayOfWeek) -> Unit,
    onUntilClick: () -> Unit,
    onClearUntil: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.repeat_weekly_on), style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DayOfWeek.entries.forEach { day ->
                RepeatDayToggle(day = day, selected = day in repeatDays, onClick = { onToggleDay(day) })
            }
        }
        if (repeatDays.isNotEmpty()) {
            LabeledRow(stringResource(R.string.until)) {
                OutlinedButton(onClick = onUntilClick) {
                    Text(repeatUntil?.formatted() ?: stringResource(R.string.no_end_date))
                }
                if (repeatUntil != null) {
                    TextButton(onClick = onClearUntil) { Text(stringResource(R.string.clear)) }
                }
            }
        }
    }
}

@Composable
private fun RepeatDayToggle(day: DayOfWeek, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .border(1.dp, if (selected) colors.primary else colors.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(day.displayName(TextStyle.NARROW), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun EditorDialogHost(
    dialog: EditorDialog,
    state: ScheduleEditorUiState,
    viewModel: ScheduleEditorViewModel,
    onSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Each dialog closes itself before acting on its result.
    fun <T> closeThen(action: (T) -> Unit): (T) -> Unit = { onDismiss(); action(it) }
    when (dialog) {
        EditorDialog.DATE -> MoveDatePickerDialog(
            initial = state.date,
            onDismiss = onDismiss,
            onConfirm = closeThen(viewModel::setDate),
        )
        EditorDialog.REPEAT_UNTIL -> MoveDatePickerDialog(
            initial = state.repeatUntil ?: state.date,
            onDismiss = onDismiss,
            onConfirm = closeThen(viewModel::setRepeatUntil),
        )
        EditorDialog.TIME -> TimePickerDialog(
            initialMinutes = state.startMinutes ?: DEFAULT_START_MINUTES,
            onDismiss = onDismiss,
            onConfirm = closeThen(viewModel::setStartMinutes),
        )
        EditorDialog.DELETE -> ConfirmDialog(
            title = stringResource(R.string.delete_schedule_title),
            text = stringResource(R.string.delete_schedule_message),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { onDismiss(); viewModel.delete(onSaved) },
            onDismiss = onDismiss,
        )
    }
}

private const val DEFAULT_START_MINUTES = 18 * 60

@Composable
private fun LabeledRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 16.dp))
        content()
    }
}

@Composable
private fun Picker(
    label: String,
    value: String?,
    options: List<Pair<String, () -> Unit>>,
    emptyMessage: String,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        if (options.isEmpty()) {
            Text(emptyMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(value ?: stringResource(R.string.select), modifier = Modifier.weight(1f))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (text, onSelect) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            expanded = false
                            onSelect()
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(initialMinutes: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = initialMinutes / 60, initialMinute = initialMinutes % 60)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
