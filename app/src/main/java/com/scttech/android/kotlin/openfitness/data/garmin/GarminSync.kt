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
import com.scttech.android.kotlin.openfitness.domain.garmin.FitActivity
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.sync.Mutex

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

    /** Held while syncing, and by anything that must not overlap a sync. */
    private val busy = Mutex()

    /** Fetches everything not yet held. Does nothing if a sync is already going. */
    fun start(profileId: Long) {
        val apiKey = keys[profileId] ?: return
        if (!busy.tryLock()) return
        _state.value = profileId to SyncState.Running(0, null)
        scope.launch {
            try {
                _state.value = profileId to sync(profileId, apiKey, newestOnly = false)
            } finally {
                busy.unlock()
            }
        }
    }

    /**
     * The sync the app starts by itself: the newest runs only, when one is due, and only for a profile that
     * has synced before, so that a long first download is always the runner's own choice.
     */
    suspend fun syncNewest(profileId: Long) {
        val now = Clock.System.now()
        val apiKey = keys[profileId]?.takeIf { keys.isAutoSyncDue(profileId, now) } ?: return
        whileNotSyncing {
            if (settled(profileId).isEmpty()) return@whileNotSyncing
            keys.noteAutoSync(profileId, now)
            var outcome: SyncState = SyncState.Idle
            try {
                _state.value = profileId to SyncState.Running(0, null)
                outcome = sync(profileId, apiKey, newestOnly = true)
            } finally {
                // Nobody asked, so only a refused key is worth reporting.
                _state.value = profileId to outcome.takeUnless { it.isPassingFailure() }.orIdle()
            }
        }
    }

    /** Runs [work] with no sync going, or returns null without running it if one is. */
    suspend fun <T : Any> whileNotSyncing(work: suspend () -> T): T? {
        if (!busy.tryLock()) return null
        return try {
            work()
        } finally {
            busy.unlock()
        }
    }

    private fun SyncState.isPassingFailure() = this is SyncState.Failed && problem != SyncProblem.KEY_REFUSED

    private fun SyncState?.orIdle() = this ?: SyncState.Idle

    private suspend fun sync(profileId: Long, apiKey: String, newestOnly: Boolean): SyncState {
        val tally = Tally()
        return try {
            val token = retrying(profileId) { api.accessToken(apiKey) }
            val wanted = wantedRuns(profileId, token, newestOnly)
            wanted.forEachIndexed { index, listing ->
                _state.value = profileId to SyncState.Running(index, wanted.size)
                bringIn(profileId, token, listing, tally)
                delay(PAUSE)
            }
            SyncState.Finished(tally.added, tally.skipped)
        } catch (e: GarminHttpException) {
            SyncState.Failed(problemFor(e.status), tally.added, e)
        } catch (_: IOException) {
            SyncState.Failed(SyncProblem.NETWORK, tally.added)
        }
    }

    /** The activities with nothing left to fetch. */
    private suspend fun settled(profileId: Long): Set<Long> {
        val lapsSince = Clock.System.todayIn(TimeZone.currentSystemDefault()).minus(LAP_DAYS, DateTimeUnit.DAY)
        return activities.settledIds(profileId, lapsSince)
    }

    /** What a sync has done so far. */
    private class Tally {
        var added = 0
        val skipped = mutableMapOf<SkipReason, Int>()
    }

    private fun problemFor(status: Int) = when (status) {
        401, 403 -> SyncProblem.KEY_REFUSED
        429 -> SyncProblem.TOO_MANY_REQUESTS
        else -> SyncProblem.SERVER
    }

    /** The listed activities that still need fetching. Garmin lists the newest first. */
    private suspend fun wantedRuns(profileId: Long, token: String, newestOnly: Boolean): List<GarminListing> {
        val held = settled(profileId)
        val listed = LinkedHashMap<Long, GarminListing>()
        // Read until a page brings nothing new, as the server may give fewer than asked for.
        var start = 0
        do {
            val page = retrying(profileId) { api.runs(token, start, PAGE) }
            val fresh = page.count { listed.put(it.id, it) == null }
            start += page.size
        } while (fresh > 0 && !newestOnly)
        return listed.values.filter { it.id !in held }
    }

    private suspend fun bringIn(profileId: Long, token: String, listing: GarminListing, tally: Tally) {
        val file = retrying(profileId) { api.fitFile(token, listing.id) }
        val activity = file?.let(FitActivityDecoder::decode)
        val run = activity?.toRunActivity(listing.name, TimeZone.currentSystemDefault())
        if (run != null) {
            activities.saveSynced(profileId, listing.id, run)
            tally.added++
            return
        }
        val reason = skipReason(file, activity)
        Log.w("GarminSync", "Left out ${listing.id}: $reason, sport ${activity?.sport}")
        // Only another sport is certain to stay that way; the rest are tried again next time.
        if (reason == SkipReason.NOT_A_RUN) activities.skipSynced(profileId, listing.id)
        tally.skipped[reason] = (tally.skipped[reason] ?: 0) + 1
    }

    private fun skipReason(file: ByteArray?, activity: FitActivity?) = when {
        file == null -> SkipReason.NO_FILE
        activity == null -> SkipReason.UNREADABLE
        !activity.isRun -> SkipReason.NOT_A_RUN
        else -> SkipReason.NO_DISTANCE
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
        val PAUSE = 300.milliseconds
    }
}
