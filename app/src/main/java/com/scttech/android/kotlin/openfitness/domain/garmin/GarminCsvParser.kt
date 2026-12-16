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

    fun parse(text: String): List<RunActivity> {
        val rows = rows(text.removePrefix("\uFEFF"))
        val header = rows.firstOrNull() ?: return emptyList()
        val runs = rows.drop(1).map { row -> header.zip(row).toMap() }
            .filter { it["Activity Type"].orEmpty().contains("Running") }
        val kilometres = usesKilometres(runs)

        return runs.mapNotNull { run ->
            val startedAt = run["Date"]?.trim()?.replace(' ', 'T')?.let {
                try {
                    LocalDateTime.parse(it)
                } catch (_: IllegalArgumentException) {
                    null
                }
            } ?: return@mapNotNull null
            val distance = number(run["Distance"]) ?: return@mapNotNull null
            val seconds = duration(run["Time"]) ?: return@mapNotNull null
            val miles = when {
                // Track runs are listed in meters.
                run["Activity Type"] == "Track Running" && distance > 100 -> distance / METERS_PER_MILE
                kilometres -> distance * 1000 / METERS_PER_MILE
                else -> distance
            }
            if (miles <= 0 || seconds <= 0) return@mapNotNull null
            RunActivity(
                startedAt = startedAt,
                title = run["Title"].orEmpty(),
                miles = miles,
                seconds = seconds,
                avgHeartRate = number(run["Avg HR"])?.roundToInt(),
                maxHeartRate = number(run["Max HR"])?.roundToInt(),
            )
        }
    }

    /** Steps times stride length is a distance in meters; see which unit the listed distance matches. */
    private fun usesKilometres(runs: List<Map<String, String>>): Boolean {
        val ratios = runs.mapNotNull { run ->
            val steps = number(run["Steps"]) ?: return@mapNotNull null
            val stride = number(run["Avg Stride Length"]) ?: return@mapNotNull null
            val distance = number(run["Distance"]) ?: return@mapNotNull null
            if (steps <= 0 || stride <= 0 || distance <= 0 || run["Activity Type"] == "Track Running") null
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
    private fun rows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        fun endField() {
            row.add(field.toString())
            field.clear()
        }
        fun endRow() {
            endField()
            if (row.any { it.isNotBlank() }) rows.add(row)
            row = mutableListOf()
        }
        while (index < text.length) {
            val char = text[index]
            when {
                quoted && char == '"' && text.getOrNull(index + 1) == '"' -> {
                    field.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                !quoted && char == ',' -> endField()
                !quoted && char == '\n' -> endRow()
                !quoted && char == '\r' -> Unit
                else -> field.append(char)
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
