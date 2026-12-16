package com.scttech.android.kotlin.openfitness.domain.garmin

import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import kotlinx.datetime.LocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Reads the activity list Garmin Connect exports (with English headings), keeping the runs. The file
 * gives distances in the account's units without saying which, so that is worked out from steps.
 */
object GarminCsvParser {

    private const val METERS_PER_MILE = 1609.344
    private const val ACTIVITY_TYPE = "Activity Type"

    fun parse(text: String): List<RunActivity> {
        val rows = rows(text.removePrefix("\uFEFF"))
        val header = rows.firstOrNull() ?: return emptyList()
        val runs = rows.drop(1).map { row -> header.zip(row).toMap() }
            .filter { it[ACTIVITY_TYPE].orEmpty().contains("Running") }
        val kilometres = usesKilometres(runs)

        return runs.mapNotNull { activity(it, kilometres) }
    }

    private fun activity(run: Map<String, String>, kilometres: Boolean): RunActivity? {
        val startedAt = startTime(run["Date"]) ?: return null
        val distance = number(run["Distance"]) ?: return null
        val seconds = duration(run["Time"]) ?: return null
        val miles = miles(distance, run[ACTIVITY_TYPE], kilometres)
        if (miles <= 0 || seconds <= 0) return null
        return RunActivity(
            startedAt = startedAt,
            title = run["Title"].orEmpty(),
            miles = miles,
            seconds = seconds,
            avgHeartRate = number(run["Avg HR"])?.roundToInt(),
            maxHeartRate = number(run["Max HR"])?.roundToInt(),
        )
    }

    private fun startTime(text: String?): LocalDateTime? = text?.trim()?.replace(' ', 'T')?.let {
        try {
            LocalDateTime.parse(it)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun miles(distance: Double, type: String?, kilometres: Boolean): Double = when {
        // Track runs are listed in meters.
        type == "Track Running" && distance > 100 -> distance / METERS_PER_MILE
        kilometres -> distance * 1000 / METERS_PER_MILE
        else -> distance
    }

    /** Steps times stride length is a distance in meters; see which unit the listed distance matches. */
    private fun usesKilometres(runs: List<Map<String, String>>): Boolean {
        val ratios = runs.mapNotNull { run ->
            val steps = number(run["Steps"]) ?: return@mapNotNull null
            val stride = number(run["Avg Stride Length"]) ?: return@mapNotNull null
            val distance = number(run["Distance"]) ?: return@mapNotNull null
            if (steps <= 0 || stride <= 0 || distance <= 0 || run[ACTIVITY_TYPE] == "Track Running") null
            else steps * stride / distance
        }.sorted()
        val median = ratios.getOrNull(ratios.size / 2) ?: return false
        return abs(median - 1000) < abs(median - METERS_PER_MILE)
    }

    private fun number(text: String?): Double? = text?.replace(",", "")?.trim()?.toDoubleOrNull()

    /** "h:mm:ss", "mm:ss" or with tenths of a second. */
    private fun duration(text: String?): Int? {
        val parts = text?.trim()?.split(':')?.map { it.toDoubleOrNull() ?: return null } ?: return null
        return parts.fold(0.0) { total, part -> total * 60 + part }.roundToInt()
    }

    /** Splits CSV text, allowing for quoted fields that hold commas, quotes or line breaks. */
    private fun rows(text: String): List<List<String>> = CsvSplitter().apply { read(text) }.rows

    private class CsvSplitter {
        val rows = mutableListOf<List<String>>()
        private var row = mutableListOf<String>()
        private val field = StringBuilder()
        private var quoted = false

        fun read(text: String) {
            var index = 0
            while (index < text.length) {
                val char = text[index]
                if (quoted && char == '"' && text.getOrNull(index + 1) == '"') {
                    field.append('"')
                    index++
                } else {
                    take(char)
                }
                index++
            }
            if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        }

        private fun take(char: Char) {
            when {
                char == '"' -> quoted = !quoted
                quoted -> field.append(char)
                char == ',' -> endField()
                char == '\n' -> endRow()
                char != '\r' -> field.append(char)
            }
        }

        private fun endField() {
            row.add(field.toString())
            field.clear()
        }

        private fun endRow() {
            endField()
            if (row.any { it.isNotBlank() }) rows.add(row)
            row = mutableListOf()
        }
    }
}
