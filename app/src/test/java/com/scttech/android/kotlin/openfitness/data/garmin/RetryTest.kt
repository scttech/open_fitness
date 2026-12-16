package com.scttech.android.kotlin.openfitness.data.garmin

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {

    private var calls = 0

    private fun failing(status: Int, times: Int): String {
        calls++
        if (calls <= times) throw GarminHttpException(status, GarminStep.DOWNLOAD)
        return "ok"
    }

    @Test
    fun succeedsOnTheThirdTryAfterBackingOff() = runTest {
        assertEquals("ok", withRetries { failing(429, times = 2) })
        assertEquals(30_000L, currentTime)
    }

    @Test
    fun reportsTheThirdFailureInARow() = runTest {
        val result = runCatching { withRetries { failing(500, times = 3) } }
        assertEquals(500, (result.exceptionOrNull() as GarminHttpException).status)
        assertEquals(3, calls)
    }

    @Test
    fun doesNotRetryARefusedKey() = runTest {
        runCatching { withRetries { failing(401, times = 3) } }
        assertEquals(1, calls)
        assertEquals(0L, currentTime)
    }
}
