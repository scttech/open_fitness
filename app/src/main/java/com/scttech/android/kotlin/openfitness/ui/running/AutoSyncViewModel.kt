package com.scttech.android.kotlin.openfitness.ui.running

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.garmin.GarminKeyStore
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AutoSyncViewModel @Inject constructor(
    private val profiles: ProfileRepository,
    private val keys: GarminKeyStore,
) : ViewModel() {

    val enabled: StateFlow<Boolean> = profiles.currentProfileId
        .filterNotNull()
        .flatMapLatest { keys.observeAutoSync(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), true)

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { keys.setAutoSync(profiles.currentProfileId.filterNotNull().first(), enabled) }
    }
}
