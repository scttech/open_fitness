package com.scttech.android.kotlin.openfitness.domain.garmin

import com.scttech.android.kotlin.openfitness.domain.running.LapKind
import com.scttech.android.kotlin.openfitness.domain.running.RunLap

/** Distance covered by a moment of a run, both counted from its start. */
data class TrackPoint(val seconds: Long, val meters: Double)

/** What the app keeps from a FIT activity file. */
data class FitActivity(
    /** Seconds since 1970, UTC. */
    val startEpochSeconds: Long,
    /** How far local time was from UTC; null when the file does not say. */
    val utcOffsetSeconds: Int?,
    val isRun: Boolean,
    /** FIT's sport number, 1 being running. */
    val sport: Int?,
    /** Time on the watch's timer, which leaves out pauses. */
    val timerSeconds: Int,
    val meters: Double,
    val avgHeartRate: Int?,
    val maxHeartRate: Int?,
    /** Timed by the clock, so a pause counts against whatever effort it falls in. */
    val track: List<TrackPoint>,
    val laps: List<RunLap>,
)

/** Reads a Garmin FIT activity, taking only the messages and fields it needs and skipping the rest. */
object FitActivityDecoder {

    /** FIT times count from the end of 1989. */
    private const val FIT_EPOCH = 631_065_600L
    private const val SESSION = 18
    private const val LAP = 19
    private const val RECORD = 20
    private const val ACTIVITY = 34
    private const val TIMESTAMP = 253
    private const val SPORT_RUNNING = 1L

    private class Field(val number: Int, val size: Int)
    private class Definition(val global: Int, val bigEndian: Boolean, val fields: List<Field>, val developerBytes: Int)

    /** Null when [bytes] is not a complete FIT activity. */
    fun decode(bytes: ByteArray): FitActivity? = try {
        read(bytes)
    } catch (_: IndexOutOfBoundsException) {
        null
    }

    private fun read(bytes: ByteArray): FitActivity? {
        if (bytes.size < 12 || bytes.decodeToString(8, 12) != ".FIT") return null
        var position = bytes[0].toInt() and 0xFF
        val end = position + number(bytes, 4, 4, bigEndian = false).toInt()
        val definitions = mutableMapOf<Int, Definition>()
        val records = mutableListOf<Pair<Long, Double>>()
        val laps = mutableListOf<RunLap>()
        var session: Map<Int, Long>? = null
        var offset: Int? = null
        var lastTime = 0L

        fun byte(): Int = bytes[position++].toInt() and 0xFF

        while (position < end) {
            val header = byte()
            val compressed = header and 0x80 != 0
            if (!compressed && header and 0x40 != 0) {
                position++
                val bigEndian = byte() == 1
                val global = number(bytes, position, 2, bigEndian).toInt()
                position += 2
                val fields = List(byte()) { Field(byte(), byte()).also { position++ } }
                var developerBytes = 0
                if (header and 0x20 != 0) {
                    repeat(byte()) {
                        position++
                        developerBytes += byte()
                        position++
                    }
                }
                definitions[header and 0x0F] = Definition(global, bigEndian, fields, developerBytes)
                continue
            }
            val local = if (compressed) header shr 5 and 0x03 else header and 0x0F
            val definition = definitions[local] ?: return null
            val values = mutableMapOf<Int, Long>()
            definition.fields.forEach { field ->
                if (field.size == 1 || field.size == 2 || field.size == 4) {
                    val value = number(bytes, position, field.size, definition.bigEndian)
                    // All ones marks a value the watch did not have.
                    if (value != (1L shl field.size * 8) - 1) values[field.number] = value
                }
                position += field.size
            }
            position += definition.developerBytes
            if (compressed) {
                // The header holds the low five bits of the time, which may have wrapped round once.
                val low = (header and 0x1F).toLong()
                var time = (lastTime and 0x1F.toLong().inv()) + low
                if (low < (lastTime and 0x1F)) time += 0x20
                values[TIMESTAMP] = time
            }
            values[TIMESTAMP]?.let { lastTime = it }
            when (definition.global) {
                RECORD -> {
                    val time = values[TIMESTAMP]
                    val centimeters = values[5]
                    if (time != null && centimeters != null) records += time to centimeters / 100.0
                }
                LAP -> {
                    val timer = values[8] ?: values[7]
                    if (timer != null) {
                        laps += RunLap(
                            kind = when (values[23]?.toInt()) {
                                1, 4 -> LapKind.RECOVERY
                                2 -> LapKind.WARMUP
                                3 -> LapKind.COOLDOWN
                                else -> LapKind.ACTIVE
                            },
                            seconds = ((timer + 500) / 1000).toInt(),
                            meters = (values[9] ?: 0L) / 100.0,
                            avgHeartRate = values[15]?.toInt(),
                        )
                    }
                }
                SESSION -> if (session == null || values[5] == SPORT_RUNNING) session = values
                ACTIVITY -> {
                    val utc = values[TIMESTAMP]
                    val localTime = values[5]
                    if (utc != null && localTime != null) offset = (localTime - utc).toInt()
                }
            }
        }

        val summary = session ?: return null
        val start = summary[2] ?: return null
        val timer = summary[8] ?: summary[7] ?: return null
        // Strength and other still activities have none; they are told apart by sport afterwards.
        val distance = summary[9] ?: 0L
        return FitActivity(
            startEpochSeconds = start + FIT_EPOCH,
            utcOffsetSeconds = offset,
            isRun = summary[5] == SPORT_RUNNING,
            sport = summary[5]?.toInt(),
            timerSeconds = ((timer + 500) / 1000).toInt(),
            meters = distance / 100.0,
            avgHeartRate = summary[16]?.toInt(),
            maxHeartRate = summary[17]?.toInt(),
            track = listOf(TrackPoint(0, 0.0)) +
                records.filter { it.first > start }.map { TrackPoint(it.first - start, it.second) },
            laps = laps,
        )
    }

    private fun number(bytes: ByteArray, at: Int, size: Int, bigEndian: Boolean): Long =
        (0 until size).fold(0L) { total, index ->
            val byte = bytes[at + if (bigEndian) index else size - 1 - index].toLong() and 0xFF
            total shl 8 or byte
        }
}
