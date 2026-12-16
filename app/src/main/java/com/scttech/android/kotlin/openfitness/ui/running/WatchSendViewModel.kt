package com.scttech.android.kotlin.openfitness.ui.running

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.garmin.WatchSyncServer
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunPlanRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplate
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplateRepository
import com.scttech.android.kotlin.openfitness.domain.garmin.FitWorkoutEncoder
import com.scttech.android.kotlin.openfitness.domain.running.RunStep
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.putJsonArray
import java.io.IOException
import javax.inject.Inject

/** The workouts on offer, how many the watch has taken, and whether the server could not start. */
data class WatchSend(val names: List<String>, val sent: Int = 0, val failed: Boolean = false)

/**
 * Offers the watch everything that belongs on it: the plan's runs for the coming week and the saved
 * workouts switched on for the watch. They go together because each sync replaces the last.
 */
@HiltViewModel
class WatchSendViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val runPlanRepository: RunPlanRepository,
    private val runTemplateRepository: RunTemplateRepository,
) : ViewModel() {

    private val state = MutableStateFlow<WatchSend?>(null)

    /** Non-null while workouts are being offered. */
    val send: StateFlow<WatchSend?> = state.asStateFlow()

    private var server: WatchSyncServer? = null

    /** Offers the workouts until [stop]. The three functions give the labels they carry on the watch. */
    fun start(planName: (RunWorkout) -> String, savedName: (RunTemplate) -> String, stepName: (RunStep) -> String) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
            val planned = runPlanRepository.runsForWatch(profileId, today).map { planName(it) to it.blocks }
            val saved = runTemplateRepository.observe(profileId).first()
                .filter { it.onWatch }
                .map { savedName(it) to it.draft.blocks() }
            val workouts = planned + saved
            val names = workouts.map { it.first }

            val created = Clock.System.now().epochSeconds
            val files = workouts.mapIndexed { index, (name, blocks) ->
                val bytes = FitWorkoutEncoder.encode(name, blocks, created + index, created, stepName)
                // A new path each time, so nothing between here and the watch can answer from a cache.
                "/run/$created-$index.fit" to ("application/vnd.ant.fit" to bytes)
            }
            val list = buildJsonObject {
                putJsonArray("runs") { files.forEach { add(it.first) } }
            }
            val all = files.toMap() + ("/week.json" to ("application/json" to list.toString().toByteArray()))
            val served = mutableSetOf<String>()
            server?.close()
            state.value = WatchSend(names)
            server = try {
                WatchSyncServer(all) { path ->
                    if (path.endsWith(".fit")) {
                        served += path
                        state.update { it?.copy(sent = served.size) }
                    }
                }
            } catch (_: IOException) {
                state.value = WatchSend(names, failed = true)
                null
            }
        }
    }

    fun stop() {
        server?.close()
        server = null
        state.value = null
    }

    override fun onCleared() {
        server?.close()
    }
}
