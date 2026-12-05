package com.scttech.android.kotlin.openfitness.ui.exercise.list


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.scttech.android.kotlin.openfitness.domain.model.Exercise
import com.scttech.android.kotlin.openfitness.domain.model.ExerciseCategory
import com.scttech.android.kotlin.openfitness.domain.model.ExerciseEquipment
import com.scttech.android.kotlin.openfitness.ui.common.EmptyState
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.categoryAndEquipment
import com.scttech.android.kotlin.openfitness.ui.common.labelRes

@Composable
internal fun ExerciseListRoute(
    onExerciseClick: (Long) -> Unit,
    onNewExercise: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseListScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onQueryChange = viewModel::updateQuery,
        onCategoryFilterChange = viewModel::updateCategoryFilter,
        onEquipmentFilterChange = viewModel::updateEquipmentFilter,
        onExerciseClick = onExerciseClick,
        onNewExercise = onNewExercise,
        modifier = modifier,
    )
}

@Composable
internal fun ExerciseListScreen(
    uiState: ExerciseListUiState,
    onBackClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onCategoryFilterChange: (ExerciseCategory?) -> Unit,
    onEquipmentFilterChange: (ExerciseEquipment?) -> Unit,
    onExerciseClick: (Long) -> Unit,
    onNewExercise: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.exercises)) },                 navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        },) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewExercise) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.new_exercise))
            }
        },
    ) { padding ->
        when (uiState) {
            ExerciseListUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is ExerciseListUiState.Success -> {
                Column(modifier = Modifier.padding(padding)) {
                    OutlinedTextField(
                        value = uiState.query,
                        onValueChange = onQueryChange,
                        label = { Text(stringResource(R.string.search_exercises)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EnumFilterDropdown(
                            label = stringResource(R.string.category),
                            options = ExerciseCategory.entries,
                            selected = uiState.selectedCategory,
                            optionLabel = { it.labelRes },
                            onSelected = onCategoryFilterChange,
                            modifier = Modifier.weight(1f),
                        )
                        EnumFilterDropdown(
                            label = stringResource(R.string.equipment),
                            options = ExerciseEquipment.entries,
                            selected = uiState.selectedEquipment,
                            optionLabel = { it.labelRes },
                            onSelected = onEquipmentFilterChange,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (uiState.exercises.isEmpty()) {
                        EmptyState(stringResource(R.string.no_exercises_found))
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.exercises, key = { it.id }) { exercise ->
                                ExerciseRow(exercise = exercise, onClick = { onExerciseClick(exercise.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> EnumFilterDropdown(
    label: String,
    options: List<T>,
    selected: T?,
    /** The string resource naming an option. */
    optionLabel: (T) -> Int,
    onSelected: (T?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = stringResource(selected?.let(optionLabel) ?: R.string.all),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.all)) },
                onClick = {
                    onSelected(null)
                    expanded = false
                },
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(optionLabel(option))) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun ExerciseRow(exercise: Exercise, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    categoryAndEquipment(exercise.category, exercise.equipment),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (exercise.animationName != null) {
                Icon(
                    Icons.Filled.PlayCircleOutline,
                    contentDescription = stringResource(R.string.has_an_animated_demonstration),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
