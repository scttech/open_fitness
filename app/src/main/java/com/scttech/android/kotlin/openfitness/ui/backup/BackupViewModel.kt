package com.scttech.android.kotlin.openfitness.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.backup.BackupContents
import com.scttech.android.kotlin.openfitness.data.backup.BackupException
import com.scttech.android.kotlin.openfitness.data.backup.BackupManager
import com.scttech.android.kotlin.openfitness.data.backup.BackupProblem
import com.scttech.android.kotlin.openfitness.domain.backup.BackupManifest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface BackupState {
    data object Idle : BackupState

    data object Working : BackupState

    data object Exported : BackupState

    /** A backup has been read and is waiting for the go-ahead. */
    data class Confirm(val manifest: BackupManifest) : BackupState

    data object Restored : BackupState

    data class Failed(val problem: BackupProblem) : BackupState
}

@HiltViewModel
class BackupViewModel @Inject constructor(private val backups: BackupManager) : ViewModel() {

    private val _state = MutableStateFlow<BackupState>(BackupState.Idle)
    val state: StateFlow<BackupState> = _state.asStateFlow()

    private var opened: BackupContents? = null

    fun export(destination: Uri) = run {
        backups.export(destination)
        BackupState.Exported
    }

    fun open(source: Uri) = run {
        val contents = backups.open(source)
        opened = contents
        BackupState.Confirm(contents.manifest)
    }

    fun restore() {
        val contents = opened ?: return
        run {
            backups.restore(contents)
            opened = null
            BackupState.Restored
        }
    }

    fun dismiss() {
        if (opened != null) {
            opened = null
            backups.discard()
        }
        _state.value = BackupState.Idle
    }

    private fun run(work: suspend () -> BackupState) {
        if (_state.value == BackupState.Working) return
        _state.value = BackupState.Working
        viewModelScope.launch {
            _state.value = try {
                work()
            } catch (e: BackupException) {
                BackupState.Failed(e.problem)
            }
        }
    }
}
