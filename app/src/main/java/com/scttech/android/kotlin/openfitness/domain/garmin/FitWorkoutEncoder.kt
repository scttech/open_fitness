package com.scttech.android.kotlin.openfitness.domain.garmin

import com.scttech.android.kotlin.openfitness.domain.running.RunBlock
import com.scttech.android.kotlin.openfitness.domain.running.RunStep
import com.scttech.android.kotlin.openfitness.domain.running.StepKind
import java.io.ByteArrayOutputStream
import kotlin.math.roundToLong

/**
 * Writes a running workout as a Garmin FIT workout file: a file_id message, a workout message and one
 * workout_step message per step, with a repeat step after each block run more than once.
 */
object FitWorkoutEncoder {

    /** [serial] tells files apart; [stepName] labels each step on the watch. */
    fun encode(
        name: String,
        blocks: List<RunBlock>,
        serial: Long,
        createdUnixSeconds: Long,
        stepName: (RunStep) -> String,
    ): ByteArray {
        val steps = mutableListOf<List<Field>>()
        blocks.forEach { block ->
            val first = steps.size
            block.steps.forEach { steps += stepFields(steps.size, it, stepName(it)) }
            if (block.times > 1) {
                steps += listOf(
                    Field(254, U16, steps.size.toLong()),
                    Field(1, ENUM, DURATION_REPEAT),
                    Field(2, U32, first.toLong()),
                    Field(4, U32, block.times.toLong()),
                )
            }
        }

        val body = ByteArrayOutputStream()
        body.message(
            FILE_ID,
            listOf(
                Field(0, ENUM, FILE_TYPE_WORKOUT),
                Field(1, U16, MANUFACTURER_DEVELOPMENT),
                Field(2, U16, 0),
                Field(3, U32Z, serial),
                Field(4, U32, createdUnixSeconds - FIT_EPOCH_SECONDS),
            ),
        )
        body.message(
            WORKOUT,
            listOf(Field(4, ENUM, SPORT_RUNNING), Field(6, U16, steps.size.toLong()), text(8, name, WORKOUT_NAME_BYTES)),
        )
        steps.forEach { body.message(WORKOUT_STEP, it) }

        val data = body.toByteArray()
        val header = ByteArrayOutputStream().apply {
            write(HEADER_SIZE)
            write(PROTOCOL_VERSION)
            little(PROFILE_VERSION.toLong(), 2)
            little(data.size.toLong(), 4)
            write(".FIT".toByteArray(Charsets.US_ASCII))
            val soFar = toByteArray()
            little(crc(soFar).toLong(), 2)
        }.toByteArray()
        val file = header + data
        val check = crc(file)
        return file + byteArrayOf(check.toByte(), (check shr 8).toByte())
    }

    internal fun crc(bytes: ByteArray): Int {
        var crc = 0
        for (byte in bytes) {
            val value = byte.toInt() and 0xFF
            for (nibble in intArrayOf(value and 0xF, value shr 4)) {
                val carried = CRC_TABLE[crc and 0xF]
                crc = (crc shr 4) and 0x0FFF
                crc = crc xor carried xor CRC_TABLE[nibble]
            }
        }
        return crc
    }

    private fun stepFields(index: Int, step: RunStep, name: String): List<Field> {
        val miles = step.distanceMiles
        val heart = step.heartRate?.takeIf { step.heartRateTarget }
        val pace = step.pace?.takeIf { heart == null }
        return listOf(
            Field(254, U16, index.toLong()),
            text(0, name, STEP_NAME_BYTES),
            Field(1, ENUM, if (miles != null) DURATION_DISTANCE else DURATION_TIME),
            // Centimetres or milliseconds.
            Field(2, U32, if (miles != null) (miles * CM_PER_MILE).roundToLong() else (step.seconds ?: 0) * 1000L),
            Field(
                3,
                ENUM,
                when {
                    heart != null -> TARGET_HEART_RATE
                    pace != null -> TARGET_SPEED
                    else -> TARGET_OPEN
                },
            ),
            Field(4, U32, 0),
            // A pace range becomes a speed range in mm/s, so the slower pace is the low end.
            // Heart rates are stored 100 up, to tell beats per minute from a percentage.
            Field(5, U32, heart?.let { it.low + BPM_OFFSET } ?: pace?.let { speed(it.slow) } ?: UNSET),
            Field(6, U32, heart?.let { it.high + BPM_OFFSET } ?: pace?.let { speed(it.fast) } ?: UNSET),
            Field(7, ENUM, intensity(step.kind)),
        )
    }

    private fun speed(secondsPerMile: Int): Long = (MM_PER_MILE / secondsPerMile).roundToLong()

    private fun intensity(kind: StepKind): Long = when (kind) {
        StepKind.RUN, StepKind.STRIDE, StepKind.HILL -> 0
        StepKind.RECOVER -> 1
        StepKind.WARMUP -> 2
        StepKind.COOLDOWN -> 3
    }

    private class Type(val id: Int, val size: Int)

    private class Field(val number: Int, val type: Type, val value: Long = 0, val bytes: ByteArray? = null)

    /** A string field of fixed [size], cut at a character boundary and null terminated. */
    private fun text(number: Int, value: String, size: Int): Field {
        var cut = value
        while (cut.toByteArray().size > size - 1) cut = cut.dropLast(1)
        return Field(number, Type(STRING_ID, size), bytes = cut.toByteArray().copyOf(size))
    }

    /** A definition record followed by the one data record it describes. */
    private fun ByteArrayOutputStream.message(global: Int, fields: List<Field>) {
        write(0x40)
        write(0)
        write(0)
        little(global.toLong(), 2)
        write(fields.size)
        fields.forEach {
            write(it.number)
            write(it.type.size)
            write(it.type.id)
        }
        write(0)
        fields.forEach { if (it.bytes != null) write(it.bytes) else little(it.value, it.type.size) }
    }

    private fun ByteArrayOutputStream.little(value: Long, size: Int) {
        repeat(size) { write(((value shr (8 * it)) and 0xFF).toInt()) }
    }

    private val ENUM = Type(0x00, 1)
    private val U16 = Type(0x84, 2)
    private val U32 = Type(0x86, 4)
    private val U32Z = Type(0x8C, 4)
    private const val STRING_ID = 0x07

    private const val FILE_ID = 0
    private const val WORKOUT = 26
    private const val WORKOUT_STEP = 27

    private const val FILE_TYPE_WORKOUT = 5L
    private const val MANUFACTURER_DEVELOPMENT = 255L
    private const val SPORT_RUNNING = 1L
    private const val DURATION_TIME = 0L
    private const val DURATION_DISTANCE = 1L
    private const val DURATION_REPEAT = 6L
    private const val TARGET_SPEED = 0L
    private const val TARGET_HEART_RATE = 1L
    private const val BPM_OFFSET = 100L
    private const val TARGET_OPEN = 2L
    private const val UNSET = 0xFFFFFFFFL

    private const val WORKOUT_NAME_BYTES = 24
    private const val STEP_NAME_BYTES = 16
    private const val CM_PER_MILE = 160_934.4
    private const val MM_PER_MILE = 1_609_344.0
    private const val FIT_EPOCH_SECONDS = 631_065_600L
    private const val HEADER_SIZE = 14
    private const val PROTOCOL_VERSION = 0x10
    private const val PROFILE_VERSION = 2132
    private val CRC_TABLE = intArrayOf(
        0x0000, 0xCC01, 0xD801, 0x1400, 0xF001, 0x3C00, 0x2800, 0xE401,
        0xA001, 0x6C00, 0x7800, 0xB401, 0x5000, 0x9C01, 0x8801, 0x4400,
    )
}
