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
        if (bytes.size < 12 || bytes.decodeToString(8, 12) != ".FIT") null else Reader(bytes).read()
    } catch (_: IndexOutOfBoundsException) {
        null
    }

    /** One pass over one file, gathering what the app keeps. */
    private class Reader(private val bytes: ByteArray) {
        private var position = bytes[0].toInt() and 0xFF
        private val definitions = mutableMapOf<Int, Definition>()
        private val records = mutableListOf<Pair<Long, Double>>()
        private val laps = mutableListOf<RunLap>()
        private var session: Map<Int, Long>? = null
        private var offset: Int? = null
        private var lastTime = 0L

        fun read(): FitActivity? {
            val end = position + number(bytes, 4, 4, bigEndian = false).toInt()
            while (position < end) {
                val header = byte()
                val compressed = header and 0x80 != 0
                if (!compressed && header and 0x40 != 0) {
                    define(header)
                    continue
                }
                val local = if (compressed) header shr 5 and 0x03 else header and 0x0F
                val definition = definitions[local] ?: return null
                val values = values(definition)
                if (compressed) values[TIMESTAMP] = expandedTime(header)
                values[TIMESTAMP]?.let { lastTime = it }
                keep(definition.global, values)
            }
            return activity()
        }

        private fun byte(): Int = bytes[position++].toInt() and 0xFF

        private fun define(header: Int) {
            position++
            val bigEndian = byte() == 1
            val global = number(bytes, position, 2, bigEndian).toInt()
            position += 2
            val fields = List(byte()) { Field(byte(), byte()).also { position++ } }
            val developerBytes = if (header and 0x20 != 0) developerBytes() else 0
            definitions[header and 0x0F] = Definition(global, bigEndian, fields, developerBytes)
        }

        /** The size of the developer fields, which are skipped. */
        private fun developerBytes(): Int {
            var total = 0
            repeat(byte()) {
                position++
                total += byte()
                position++
            }
            return total
        }

        private fun values(definition: Definition): MutableMap<Int, Long> {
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
            return values
        }

        /** The header holds the low five bits of the time, which may have wrapped round once. */
        private fun expandedTime(header: Int): Long {
            val low = (header and 0x1F).toLong()
            val time = (lastTime and 0x1F.toLong().inv()) + low
            return if (low < (lastTime and 0x1F)) time + 0x20 else time
        }

        private fun keep(global: Int, values: Map<Int, Long>) {
            when (global) {
                RECORD -> keepRecord(values)
                LAP -> lap(values)?.let { laps += it }
                SESSION -> if (session == null || values[5] == SPORT_RUNNING) session = values
                ACTIVITY -> keepOffset(values)
            }
        }

        private fun keepRecord(values: Map<Int, Long>) {
            val time = values[TIMESTAMP] ?: return
            val centimeters = values[5] ?: return
            records += time to centimeters / 100.0
        }

        private fun keepOffset(values: Map<Int, Long>) {
            val utc = values[TIMESTAMP] ?: return
            val localTime = values[5] ?: return
            offset = (localTime - utc).toInt()
        }

        private fun lap(values: Map<Int, Long>): RunLap? {
            val timer = values[8] ?: values[7] ?: return null
            return RunLap(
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

        private fun activity(): FitActivity? {
            val summary = session ?: return null
            val start = summary[2] ?: return null
            val timer = summary[8] ?: summary[7] ?: return null
            return FitActivity(
                startEpochSeconds = start + FIT_EPOCH,
                utcOffsetSeconds = offset,
                isRun = summary[5] == SPORT_RUNNING,
                sport = summary[5]?.toInt(),
                timerSeconds = ((timer + 500) / 1000).toInt(),
                // Strength and other still activities have no distance; they are told apart by sport afterwards.
                meters = (summary[9] ?: 0L) / 100.0,
                avgHeartRate = summary[16]?.toInt(),
                maxHeartRate = summary[17]?.toInt(),
                track = listOf(TrackPoint(0, 0.0)) +
                    records.filter { it.first > start }.map { TrackPoint(it.first - start, it.second) },
                laps = laps,
            )
        }
    }

    private fun number(bytes: ByteArray, at: Int, size: Int, bigEndian: Boolean): Long =
        (0 until size).fold(0L) { total, index ->
            val byte = bytes[at + if (bigEndian) index else size - 1 - index].toLong() and 0xFF
            total shl 8 or byte
        }
}
