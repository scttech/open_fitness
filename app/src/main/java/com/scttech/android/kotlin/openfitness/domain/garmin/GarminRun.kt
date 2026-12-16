package com.scttech.android.kotlin.openfitness.domain.garmin

import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import com.scttech.android.kotlin.openfitness.domain.running.bestEfforts
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

private const val METERS_PER_MILE = 1609.344
private const val QUARTER_HOUR = 15 * 60

/** The run in a synced activity, or null if it is some other sport. Times are local, as in Garmin's exports. */
fun FitActivity.toRunActivity(title: String, deviceZone: TimeZone): RunActivity? {
    if (!isRun || meters <= 0 || timerSeconds <= 0) return null
    val start = Instant.fromEpochSeconds(startEpochSeconds)
    // Zones are whole quarter hours; the two clocks in the file can be a second apart.
    val offset = utcOffsetSeconds?.let { (it.toDouble() / QUARTER_HOUR).roundToInt() * QUARTER_HOUR }
        ?.let { UtcOffset(seconds = it) }
        ?: deviceZone.offsetAt(start)
    return RunActivity(
        startedAt = start.toLocalDateTime(TimeZone.of(offset.toString())),
        title = title,
        miles = meters / METERS_PER_MILE,
        seconds = timerSeconds,
        avgHeartRate = avgHeartRate,
        maxHeartRate = maxHeartRate,
        efforts = bestEfforts(track),
        laps = laps,
    )
}
