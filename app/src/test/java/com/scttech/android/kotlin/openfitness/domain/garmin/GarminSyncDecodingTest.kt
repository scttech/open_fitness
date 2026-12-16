package com.scttech.android.kotlin.openfitness.domain.garmin

import com.scttech.android.kotlin.openfitness.domain.running.RecordDistance
import com.scttech.android.kotlin.openfitness.domain.running.bestEfforts
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import com.scttech.android.kotlin.openfitness.domain.running.LapKind
import com.scttech.android.kotlin.openfitness.domain.running.RunLap

class GarminSyncDecodingTest {

    private val start = 1_100_000_000L

    /** Writes a FIT message type and its values, all little-endian. */
    private fun ByteArrayOutputStream.define(local: Int, global: Int, vararg fields: Pair<Int, Int>) {
        write(0x40 or local)
        write(0)
        write(0)
        number(global.toLong(), 2)
        write(fields.size)
        fields.forEach { (number, size) ->
            write(number)
            write(size)
            write(0)
        }
    }

    private fun ByteArrayOutputStream.number(value: Long, size: Int) =
        repeat(size) { write((value shr it * 8).toInt() and 0xFF) }

    private fun file(): ByteArray {
        val data = ByteArrayOutputStream().apply {
            define(0, 20, 253 to 4, 5 to 4)
            // A slow mile, then a fast one.
            listOf(600L to 1610.0, 960L to 3220.0).forEach { (seconds, meters) ->
                write(0)
                number(start + seconds, 4)
                number((meters * 100).toLong(), 4)
            }
            define(1, 18, 2 to 4, 5 to 1, 8 to 4, 9 to 4, 16 to 1, 17 to 1)
            write(1)
            number(start, 4)
            number(1, 1)
            number(960_000, 4)
            number(322_000, 4)
            number(150, 1)
            number(0xFF, 1)
            define(3, 19, 8 to 4, 9 to 4, 23 to 1)
            write(3)
            number(600_000, 4)
            number(161_000, 4)
            number(2, 1)
            define(2, 34, 253 to 4, 5 to 4)
            write(2)
            number(start + 960, 4)
            number(start + 960 - 5 * 3600, 4)
        }.toByteArray()
        return ByteArrayOutputStream().apply {
            write(12)
            write(16)
            number(0, 2)
            number(data.size.toLong(), 4)
            write(".FIT".toByteArray())
            write(data)
        }.toByteArray()
    }

    @Test
    fun aRunIsReadFromItsFileWithItsFastestMile() {
        val run = FitActivityDecoder.decode(file())!!.toRunActivity("Morning Run", TimeZone.UTC)!!
        // 1,100,000,000 s after the FIT epoch is 2024-11-08 11:33:20 UTC, five hours ahead of the watch.
        assertEquals(LocalDateTime(2024, 11, 8, 6, 33, 20), run.startedAt)
        assertEquals(960, run.seconds)
        assertEquals(2.0, run.miles, 0.01)
        assertEquals(150, run.avgHeartRate)
        assertNull(run.maxHeartRate)
        assertEquals(360.0, run.efforts.getValue(RecordDistance.MILE).toDouble(), 1.0)
    }

    @Test
    fun lapsAreReadWithWhatTheWatchWasDoing() {
        assertEquals(listOf(RunLap(LapKind.WARMUP, 600, 1610.0)), FitActivityDecoder.decode(file())!!.laps)
    }

    @Test
    fun aCutOffFileIsRejected() {
        assertNull(FitActivityDecoder.decode(file().copyOf(40)))
    }

    @Test
    fun aGpsJumpIsNotARecord() {
        val track = listOf(TrackPoint(0, 0.0), TrackPoint(10, 1700.0))
        assertEquals(emptyMap<RecordDistance, Int>(), bestEfforts(track))
    }
}
