package com.scttech.android.kotlin.openfitness.ui.profile

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import com.scttech.android.kotlin.openfitness.ui.common.AvatarPickerDialog
import com.scttech.android.kotlin.openfitness.ui.common.ConfirmDialog
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.ProfileAvatar
import com.scttech.android.kotlin.openfitness.ui.common.TextInputDialog
import com.scttech.android.kotlin.openfitness.ui.backup.RestoreButton

@Composable
internal fun ProfileRoute(
    onProfileSelected: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        val state = uiState
        if (state is ProfileUiState.Loaded && state.currentProfileId != null) {
            onProfileSelected()
        }
    }

    ProfileScreen(
        uiState = uiState,
        onCreateProfile = viewModel::createAndSelectProfile,
        onSelectProfile = viewModel::selectProfile,
        onRenameProfile = viewModel::renameProfile,
        onDeleteProfile = viewModel::deleteProfile,
        onUpdateAvatarFromUri = viewModel::updateAvatarFromUri,
        onUpdateAvatarPreset = viewModel::updateAvatarPreset,
        onCreateAvatarCaptureUri = viewModel::createAvatarCaptureUri,
        modifier = modifier,
    )
}

@Composable
internal fun ProfileScreen(
    uiState: ProfileUiState,
    onCreateProfile: (String) -> Unit,
    onSelectProfile: (Profile) -> Unit,
    onRenameProfile: (Profile, String) -> Unit,
    onDeleteProfile: (Profile) -> Unit,
    onUpdateAvatarFromUri: (Profile, Uri) -> Unit,
    onUpdateAvatarPreset: (Profile, String) -> Unit,
    onCreateAvatarCaptureUri: () -> Uri,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var profileToRename by remember { mutableStateOf<Profile?>(null) }
    var profileToDelete by remember { mutableStateOf<Profile?>(null) }
    var profileForAvatar by remember { mutableStateOf<Profile?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_profile)) },
            )
        },
    ) { padding ->
        when (uiState) {
            ProfileUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is ProfileUiState.Loaded -> {
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    Spacer(Modifier.height(24.dp))
                    Image(
                        painter = painterResource(R.drawable.img_open_fitness_logo),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.align(Alignment.CenterHorizontally).size(96.dp),
                    )
                    Text(
                        text = stringResource(R.string.whos_training_today),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp, bottom = 16.dp),
                    )
                    RestoreButton(Modifier.align(Alignment.CenterHorizontally))
                    if (uiState.profiles.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                stringResource(R.string.no_profiles_yet),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.profiles, key = { it.id }) { profile ->
                                ProfileCard(
                                    profile = profile,
                                    onClick = { onSelectProfile(profile) },
                                    onRenameClick = { profileToRename = profile },
                                    onDeleteClick = { profileToDelete = profile },
                                    onAvatarClick = { profileForAvatar = profile },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TextInputDialog(
            title = stringResource(R.string.new_profile),
            label = stringResource(R.string.profile_name),
            confirmLabel = stringResource(R.string.create),
            onConfirm = {
                onCreateProfile(it)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    profileToRename?.let { profile ->
        TextInputDialog(
            title = stringResource(R.string.rename_profile),
            initialValue = profile.name,
            confirmLabel = stringResource(R.string.rename),
            onConfirm = {
                onRenameProfile(profile, it)
                profileToRename = null
            },
            onDismiss = { profileToRename = null },
        )
    }

    profileToDelete?.let { profile ->
        ConfirmDialog(
            title = stringResource(R.string.delete_profile_title),
            text = stringResource(R.string.delete_profile_message, profile.name),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                onDeleteProfile(profile)
                profileToDelete = null
            },
            onDismiss = { profileToDelete = null },
        )
    }

    profileForAvatar?.let { profile ->
        AvatarPickerDialog(
            onPresetPicked = { onUpdateAvatarPreset(profile, it) },
            onImagePicked = { onUpdateAvatarFromUri(profile, it) },
            onCreateCaptureUri = onCreateAvatarCaptureUri,
            onDismiss = { profileForAvatar = null },
        )
    }
}

@Composable
private fun ProfileCard(
    profile: Profile,
    onClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatar(profile = profile, size = 40.dp)
            Spacer(Modifier.width(16.dp))
            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onAvatarClick) {
                Icon(Icons.Filled.CameraAlt, contentDescription = stringResource(R.string.change_avatar_for, profile.name))
            }
            IconButton(onClick = onRenameClick) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.rename_item, profile.name))
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item, profile.name))
            }
        }
    }
}
