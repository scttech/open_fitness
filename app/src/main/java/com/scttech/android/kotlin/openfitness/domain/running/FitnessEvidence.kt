package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** A recent time that says how fit the runner is now. */
data class FitnessEvidence(val distance: RaceDistance, val seconds: Int, val date: LocalDate) {
    val fitness: Fitness.Race get() = Fitness.Race(distance, seconds)
}

private const val EVIDENCE_WEEKS = 16

/**
 * The strongest effort of 5K or more in the last few months, dated after [after] if given. A mile is
 * left out, as a fast one promises more at long distances than most runners can hold.
 */
fun recentFitness(activities: List<RunActivity>, today: LocalDate, after: LocalDate? = null): FitnessEvidence? {
    val from = listOfNotNull(today.minus(EVIDENCE_WEEKS, DateTimeUnit.WEEK), after).max()
    return activities
        .filter { it.startedAt.date > from && it.startedAt.date <= today }
        .flatMap { run -> RaceDistance.entries.mapNotNull { run.evidenceFor(it) } }
        .minByOrNull { TrainingPaces.predictSeconds(it.seconds, it.distance.miles, RaceDistance.MARATHON.miles) }
}

private fun RunActivity.evidenceFor(distance: RaceDistance): FitnessEvidence? {
    val stretch = efforts[RecordDistance.valueOf(distance.name)]
    val time = when {
        stretch != null -> stretch
        // Without its track, only a whole run of the distance says anything.
        isRunOfDistance(miles, distance.miles) -> TrainingPaces.predictSeconds(seconds, miles, distance.miles).toInt()
        else -> return null
    }
    return FitnessEvidence(distance, time, startedAt.date)
}

/**
 * [evidence] if it would make the plan's paces noticeably quicker. Slower efforts are not offered:
 * most running is easy, and would look like fitness lost.
 */
fun quickerPaces(setup: RunSetup, evidence: FitnessEvidence?): FitnessEvidence? = evidence?.takeIf {
    setup.paces().easy.middle - setup.copy(fitness = it.fitness).paces().easy.middle >= NOTICEABLE_SECONDS
}

private const val NOTICEABLE_SECONDS = 5
