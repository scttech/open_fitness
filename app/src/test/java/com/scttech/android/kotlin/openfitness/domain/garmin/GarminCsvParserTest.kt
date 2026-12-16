package com.scttech.android.kotlin.openfitness.domain.garmin

import org.junit.Assert.assertEquals
import org.junit.Test

class GarminCsvParserTest {

    private val header = "Activity Type,Date,Title,Distance,Time,Avg HR,Max HR,Avg Stride Length,Steps\n"

    @Test
    fun `reads runs and skips other activities`() {
        val runs = GarminCsvParser.parse(
            "\uFEFF" + header +
                "Running,2026-12-12 08:42:40,\"Town, 5K Race\",3.11,00:25:17,162,174,1.15,\"4,342\"\n" +
                "Cycling,2026-12-11 08:00:00,Ride,10.0,00:40:00,130,150,--,--\n",
        )
        val run = runs.single()
        assertEquals("Town, 5K Race", run.title)
        assertEquals(3.11, run.miles, 0.001)
        assertEquals(1517, run.seconds)
        assertEquals(162, run.avgHeartRate)
    }

    @Test
    fun `an export in kilometres is converted`() {
        val run = GarminCsvParser.parse(header + "Running,2026-12-12 08:42:40,Run,5.00,00:25:00,--,--,1.15,\"4,348\"").single()
        assertEquals(3.107, run.miles, 0.001)
    }

    @Test
    fun `an unrelated file gives nothing`() {
        assertEquals(0, GarminCsvParser.parse("name,age\nsam,4").size)
    }
}
