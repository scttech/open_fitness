package com.scttech.android.kotlin.openfitness.ui.workout.templates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.LocalWeightUnit
import com.scttech.android.kotlin.openfitness.ui.common.descriptionRes
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import com.scttech.android.kotlin.openfitness.ui.workout.detail.exerciseLine
import com.scttech.android.kotlin.openfitness.ui.workout.detail.styleSummary
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.domain.model.TemplateCategory
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.ui.common.EmptyState
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading

@Composable
internal fun TemplateBrowserRoute(
    onBackClick: () -> Unit,
    onWorkoutAdded: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TemplateBrowserViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.workoutAdded.collect { onWorkoutAdded(it) }
    }

    TemplateBrowserScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onUseTemplate = viewModel::useTemplate,
        onQueryChange = viewModel::onQueryChange,
        onCategorySelected = viewModel::onCategorySelected,
        modifier = modifier,
    )
}

@Composable
internal fun TemplateBrowserScreen(
    uiState: TemplateBrowserUiState,
    onBackClick: () -> Unit,
    onUseTemplate: (Workout) -> Unit,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (TemplateCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewTemplate by remember { mutableStateOf<Workout?>(null) }

    previewTemplate?.let { template ->
        TemplatePreviewSheet(
            template = template,
            onDismiss = { previewTemplate = null },
            onUseTemplate = {
                previewTemplate = null
                onUseTemplate(template)
            },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.starter_templates)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            TemplateBrowserUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is TemplateBrowserUiState.Success -> Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.search_workouts_or_exercises)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear_search))
                            }
                        }
                    },
                    singleLine = true,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedCategory == null,
                            onClick = { onCategorySelected(null) },
                            label = { Text(stringResource(R.string.all)) },
                        )
                    }
                    items(uiState.availableCategories) { category ->
                        FilterChip(
                            selected = uiState.selectedCategory == category,
                            onClick = { onCategorySelected(category) },
                            label = { Text(stringResource(category.labelRes)) },
                        )
                    }
                }
                if (uiState.isEmpty) {
                    EmptyState(stringResource(R.string.no_templates_match))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        uiState.groups.forEach { group ->
                            item(key = "header-${group.category.name}") {
                                CategoryHeader(group.category)
                            }
                            items(group.templates, key = { it.id }) { template ->
                                TemplateCard(
                                    template = template,
                                    onClick = { previewTemplate = template },
                                    onUseTemplate = { onUseTemplate(template) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryHeader(category: TemplateCategory, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(stringResource(category.labelRes), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(category.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TemplateCard(
    template: Workout,
    onClick: () -> Unit,
    onUseTemplate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(template.style.labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(template.name, style = MaterialTheme.typography.titleLarge)
            if (template.notes.isNotBlank()) {
                Text(
                    template.notes,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.tap_for_details),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = onUseTemplate) { Text(stringResource(R.string.add_to_my_workouts)) }
            }
        }
    }
}

@Composable
private fun TemplatePreviewSheet(
    template: Workout,
    onDismiss: () -> Unit,
    onUseTemplate: () -> Unit,
) {
    val unit = LocalWeightUnit.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(template.style.labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(template.name, style = MaterialTheme.typography.headlineSmall)
            if (template.notes.isNotBlank()) {
                Text(template.notes, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            HorizontalDivider()
            Text(stringResource(R.string.plan), style = MaterialTheme.typography.titleMedium)
            Text(styleSummary(template, unit), style = MaterialTheme.typography.bodyLarge)

            HorizontalDivider()
            Text(stringResource(R.string.exercises), style = MaterialTheme.typography.titleMedium)
            template.exercises.sortedBy { it.order }.forEach { exercise ->
                Text(exerciseLine(exercise, unit), style = MaterialTheme.typography.bodyLarge)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.close)) }
                Button(onClick = onUseTemplate, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.add_to_my_workouts)) }
            }
        }
    }
}
