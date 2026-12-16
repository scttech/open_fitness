package com.scttech.android.kotlin.openfitness.domain.running

import kotlin.math.pow
import kotlin.math.roundToInt

data class TrainingPaces(
    val easy: PaceRange,
    /** Goal pace for the distance being trained for. */
    val race: PaceRange,
    /** Between easy and marathon effort, for the faster parts of long runs. */
    val steady: PaceRange,
    val tempo: PaceRange,
    val interval: PaceRange,
    /** The time today's fitness suggests for the distance being trained for, whatever the goal. */
    val predictedRaceSeconds: Int,
) {
    companion object {
        /** Riegel's formula: how a time over [fromMiles] translates to [toMiles]. */
        fun predictSeconds(seconds: Int, fromMiles: Double, toMiles: Double): Double =
            seconds * (toMiles / fromMiles).pow(RIEGEL_EXPONENT)

        fun from(fitness: Fitness, goalSeconds: Int?, goalDistance: RaceDistance): TrainingPaces {
            val marathonMiles = RaceDistance.MARATHON.miles
            val predicted = when (fitness) {
                is Fitness.Race -> predictSeconds(fitness.seconds, fitness.distance.miles, marathonMiles)
                // Easy running is typically about a minute per mile slower than marathon pace.
                is Fitness.EasyPace -> (fitness.secondsPerMile - 60) * marathonMiles
            }.roundToInt()

            fun paceAt(distance: RaceDistance): Int =
                (predictSeconds(predicted, marathonMiles, distance.miles) / distance.miles).roundToInt()

            val currentMarathon = paceAt(RaceDistance.MARATHON)
            val target = goalSeconds?.let { (it / goalDistance.miles).roundToInt() } ?: paceAt(goalDistance)
            return TrainingPaces(
                easy = PaceRange(currentMarathon + 30, currentMarathon + 90),
                race = PaceRange(target - 5, target + 5),
                steady = PaceRange(currentMarathon + 10, currentMarathon + 30),
                tempo = PaceRange(paceAt(RaceDistance.TEN_K) + 5, paceAt(RaceDistance.HALF_MARATHON) + 5),
                interval = PaceRange(paceAt(RaceDistance.FIVE_K), paceAt(RaceDistance.TEN_K)),
                predictedRaceSeconds = predictSeconds(predicted, marathonMiles, goalDistance.miles).roundToInt(),
            )
        }

        private const val RIEGEL_EXPONENT = 1.06
    }
}
