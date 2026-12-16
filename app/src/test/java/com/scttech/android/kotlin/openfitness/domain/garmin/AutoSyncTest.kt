package com.scttech.android.kotlin.openfitness.domain.garmin

import kotlinx.datetime.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class AutoSyncTest {

    private val now = Instant.parse("2026-12-16T12:00:00Z")

    @Test
    fun dueWhenNeverTriedOrLongEnoughAgo() {
        assertTrue(isAutoSyncDue(true, null, now))
        assertTrue(isAutoSyncDue(true, now - 60.minutes, now))
        assertFalse(isAutoSyncDue(true, now - 59.minutes, now))
    }

    @Test
    fun aClockSetBackDoesNotStopSyncing() {
        assertTrue(isAutoSyncDue(true, now + 5.minutes, now))
    }

    @Test
    fun neverWhenTurnedOff() {
        assertFalse(isAutoSyncDue(false, null, now))
    }
}
