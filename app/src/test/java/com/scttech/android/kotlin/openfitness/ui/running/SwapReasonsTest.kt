package com.scttech.android.kotlin.openfitness.ui.running

import com.scttech.android.kotlin.openfitness.domain.running.SwapReason
import org.junit.Assert.assertEquals
import org.junit.Test

class SwapReasonsTest {
    @Test
    fun everyReasonHasItsText() {
        assertEquals(SwapReason.entries.toSet(), SWAP_REASONS.keys)
    }
}
