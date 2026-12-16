package com.scttech.android.kotlin.openfitness.data.garmin

import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

private const val ATTEMPTS = 3
private val FIRST_WAIT = 10.seconds

/**
 * Runs [request], trying again after 10 and then 20 seconds; the third failure in a row is thrown.
 * A refused key is thrown at once, as waiting will not change the answer. [onWaiting] is told when
 * a wait starts (true) and ends (false).
 */
suspend fun <T> withRetries(onWaiting: (Boolean) -> Unit = {}, request: suspend () -> T): T {
    var wait = FIRST_WAIT
    repeat(ATTEMPTS - 1) {
        try {
            return request()
        } catch (e: IOException) {
            if (e is GarminHttpException && e.status in listOf(401, 403)) throw e
        }
        onWaiting(true)
        delay(wait)
        onWaiting(false)
        wait *= 2
    }
    return request()
}
