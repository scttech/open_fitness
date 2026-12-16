package com.scttech.android.kotlin.openfitness.data.garmin

import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepository
import com.scttech.android.kotlin.openfitness.di.ApplicationScope
import com.scttech.android.kotlin.openfitness.domain.garmin.FitActivityDecoder
import com.scttech.android.kotlin.openfitness.domain.garmin.toRunActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import android.util.Log
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn

enum class SyncProblem { KEY_REFUSED, TOO_MANY_REQUESTS, SERVER, NETWORK }

/** Why an activity was left out. */
enum class SkipReason { NOT_A_RUN, NO_FILE, UNREADABLE, NO_DISTANCE }

sealed interface SyncState {
    data object Idle : SyncState

    /** [total] is null while the list of runs is still being read. [waiting] is a pause before retrying. */
    data class Running(val done: Int, val total: Int?, val waiting: Boolean = false) : SyncState

    /** [skipped] counts the activities left out, by reason. */
    data class Finished(val added: Int, val skipped: Map<SkipReason, Int>) : SyncState

    /** Stopped early; the [added] runs are kept, and syncing again carries on. */
    data class Failed(val problem: SyncProblem, val added: Int, val error: GarminHttpException? = null) : SyncState
}

/** Brings in runs not yet held. It outlives the screen, so leaving does not stop a long first sync. */
@Singleton
class GarminSync @Inject constructor(
    private val api: GarminApi,
    private val keys: GarminKeyStore,
    private val activities: RunActivityRepository,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<Pair<Long, SyncState>?>(null)

    /** The latest sync and whose it was. */
    val state: StateFlow<Pair<Long, SyncState>?> = _state.asStateFlow()

    /** Does nothing if a sync is already going. Called from the main thread. */
    fun start(profileId: Long) {
        if (_state.value?.second is SyncState.Running) return
        val apiKey = keys.get(profileId) ?: return
        _state.value = profileId to SyncState.Running(0, null)
        scope.launch { _state.value = profileId to sync(profileId, apiKey) }
    }

    private suspend fun sync(profileId: Long, apiKey: String): SyncState {
        var added = 0
        val skipped = mutableMapOf<SkipReason, Int>()
        return try {
            val token = retrying(profileId) { api.accessToken(apiKey) }
            val lapsSince = Clock.System.todayIn(TimeZone.currentSystemDefault()).minus(LAP_DAYS, DateTimeUnit.DAY)
            val held = activities.settledIds(profileId, lapsSince)
            val listed = LinkedHashMap<Long, GarminListing>()
            // Read until a page brings nothing new, as the server may give fewer than asked for.
            var start = 0
            do {
                val page = retrying(profileId) { api.runs(token, start, PAGE) }
                val fresh = page.count { listed.put(it.id, it) == null }
                start += page.size
            } while (fresh > 0)

            val wanted = listed.values.filter { it.id !in held }
            wanted.forEachIndexed { index, listing ->
                _state.value = profileId to SyncState.Running(index, wanted.size)
                val file = retrying(profileId) { api.fitFile(token, listing.id) }
                val activity = file?.let(FitActivityDecoder::decode)
                val run = activity?.toRunActivity(listing.name, TimeZone.currentSystemDefault())
                if (run == null) {
                    val reason = when {
                        file == null -> SkipReason.NO_FILE
                        activity == null -> SkipReason.UNREADABLE
                        !activity.isRun -> SkipReason.NOT_A_RUN
                        else -> SkipReason.NO_DISTANCE
                    }
                    Log.w("GarminSync", "Left out ${listing.id}: $reason, sport ${activity?.sport}")
                    // Only another sport is certain to stay that way; the rest are tried again next time.
                    if (reason == SkipReason.NOT_A_RUN) activities.skipSynced(profileId, listing.id)
                    skipped[reason] = (skipped[reason] ?: 0) + 1
                } else {
                    activities.saveSynced(profileId, listing.id, run)
                    added++
                }
                delay(PAUSE_MILLIS)
            }
            SyncState.Finished(added, skipped)
        } catch (e: GarminHttpException) {
            val problem = when (e.status) {
                401, 403 -> SyncProblem.KEY_REFUSED
                429 -> SyncProblem.TOO_MANY_REQUESTS
                else -> SyncProblem.SERVER
            }
            SyncState.Failed(problem, added, e)
        } catch (_: IOException) {
            SyncState.Failed(SyncProblem.NETWORK, added)
        }
    }

    /** [withRetries], showing the wait in the sync's progress. */
    private suspend fun <T> retrying(profileId: Long, request: suspend () -> T): T = withRetries(
        onWaiting = { waiting ->
            (_state.value?.second as? SyncState.Running)?.let { _state.value = profileId to it.copy(waiting = waiting) }
        },
        request = request,
    )

    private companion object {
        const val PAGE = 50
        /** Runs synced without their laps are fetched again if this recent. */
        const val LAP_DAYS = 180
        /** Garmin publishes no rate limit, so downloads are spaced out. */
        const val PAUSE_MILLIS = 300L
    }
}
