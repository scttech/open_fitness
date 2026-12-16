package com.scttech.android.kotlin.openfitness.domain.garmin

import com.scttech.android.kotlin.openfitness.domain.running.RunDraft
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import org.junit.Assert.assertEquals
import org.junit.Test

class FitWorkoutEncoderTest {

    @Test
    fun `header length and checksum describe the file`() {
        val blocks = RunDraft(type = RunType.INTERVALS, paceSeconds = 420).blocks()
        val file = FitWorkoutEncoder.encode("A very long workout name that will not fit", blocks, 1, 1_800_000_000) { "Run" }
        val dataSize = (0..3).sumOf { (file[4 + it].toInt() and 0xFF) shl (8 * it) }
        assertEquals(file.size, 14 + dataSize + 2)
        // A checksum taken over data followed by its own checksum is zero.
        assertEquals(0, FitWorkoutEncoder.crc(file))
    }
}
