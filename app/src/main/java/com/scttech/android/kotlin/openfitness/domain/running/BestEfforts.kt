package com.scttech.android.kotlin.openfitness.domain.running

import com.scttech.android.kotlin.openfitness.domain.garmin.TrackPoint
import kotlin.math.roundToInt

private const val METERS_PER_MILE = 1609.344

/** Faster than anyone runs; a stretch quicker than this is the GPS jumping. */
private const val IMPOSSIBLE_METERS_PER_SECOND = 7.6

/** The fastest stretch of each record distance anywhere inside a run, in seconds. */
fun bestEfforts(track: List<TrackPoint>): Map<RecordDistance, Int> = RecordDistance.entries.mapNotNull { distance ->
    fastest(track, distance.miles * METERS_PER_MILE)?.let { distance to it }
}.toMap()

private fun fastest(track: List<TrackPoint>, meters: Double): Int? {
    val best = (stretchesEndingOnPoints(track, meters) + stretchesStartingOnPoints(track, meters))
        .filter { meters / it <= IMPOSSIBLE_METERS_PER_SECOND }
        .minOrNull()
    return best?.roundToInt()
}

/** Seconds for each stretch that ends on a point and starts between two. */
private fun stretchesEndingOnPoints(track: List<TrackPoint>, meters: Double): List<Double> {
    var start = 0
    return track.indices.mapNotNull { end ->
        val from = track[end].meters - meters
        if (from < track[0].meters) return@mapNotNull null
        while (start + 1 < end && track[start + 1].meters <= from) start++
        track[end].seconds - timeAt(track[start], track[start + 1], from)
    }
}

/** Seconds for each stretch that starts on a point and ends between two. */
private fun stretchesStartingOnPoints(track: List<TrackPoint>, meters: Double): List<Double> {
    var end = 1
    return track.indices.mapNotNull { first ->
        val to = track[first].meters + meters
        while (end < track.size && track[end].meters < to) end++
        if (end >= track.size) null else timeAt(track[end - 1], track[end], to) - track[first].seconds
    }
}

/** When the runner passed [meters], between two points either side of it. */
private fun timeAt(before: TrackPoint, after: TrackPoint, meters: Double): Double {
    val span = after.meters - before.meters
    val share = if (span > 0) ((meters - before.meters) / span).coerceIn(0.0, 1.0) else 1.0
    return before.seconds + share * (after.seconds - before.seconds)
}
