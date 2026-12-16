package com.scttech.android.kotlin.openfitness.ui.workout.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyle
import com.scttech.android.kotlin.openfitness.ui.common.ChoiceCard
import com.scttech.android.kotlin.openfitness.ui.common.descriptionRes
import com.scttech.android.kotlin.openfitness.ui.common.labelRes

@Composable
internal fun SelectWorkoutStyleRoute(
    onStyleSelected: (WorkoutStyle) -> Unit,
    onRunningSelected: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.choose_a_workout_style)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(WorkoutStyle.entries, key = { it.name }) { style ->
                ChoiceCard(style.labelRes, style.descriptionRes, onClick = { onStyleSelected(style) })
            }
            // Running workouts have their own builder rather than being a style of this one.
            item { ChoiceCard(R.string.running, R.string.run_style_description, onClick = onRunningSelected) }
        }
    }
}
