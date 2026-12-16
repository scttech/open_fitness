package com.scttech.android.kotlin.openfitness.domain.garmin

import kotlinx.datetime.Instant
import kotlin.time.Duration.Companion.hours

/** The least time between two syncs the app starts by itself. */
private val GAP = 1.hours

/** Whether to look for new runs now, given when that was last tried. */
fun isAutoSyncDue(enabled: Boolean, lastAttempt: Instant?, now: Instant): Boolean =
    // A last attempt in the future means the clock has been set back, which must not stop syncing.
    enabled && (lastAttempt == null || now - lastAttempt >= GAP || lastAttempt > now)
