package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class PlanWarning { LOW_BASE, SHORT_PLAN, SHORT_LONG_RUN, AMBITIOUS_GOAL, BACK_TO_BACK }

sealed interface PlanResult {
    data class Success(
        val workouts: List<RunWorkout>,
        val paces: TrainingPaces,
        val weeks: Int,
        val peakLongRunMiles: Double,
        val warnings: List<PlanWarning>,
    ) : PlanResult

    /** The race is fewer than [minWeeks] weeks from the start date. */
    data class TooShort(val minWeeks: Int) : PlanResult
}

/**
 * How a plan differs by the distance trained for.
 *
 * [taperWeeks] includes race week. [specificWeeks] counts back from the race to where workouts turn
 * to race pace. [longRun] is the peak long run, [highBaseLongRun] the peak from [highBase] weekly
 * miles up. Weekly distance grows by at most [growth], up to [volumeShare] of the marathon ceiling.
 */
private data class DistanceProfile(
    val minWeeks: Int,
    val maxWeeks: Int,
    val taperWeeks: Int,
    val specificWeeks: Int,
    val longRun: Double,
    val highBaseLongRun: Double,
    val highBase: Int,
    val longStep: Double,
    val growth: Double,
    val volumeShare: Double,
    val lowBase: Int,
    val shortPlan: Int,
    val shortLongRun: Double,
)

private val RaceDistance.profile: DistanceProfile
    get() = when (this) {
        RaceDistance.FIVE_K -> DistanceProfile(6, 12, 1, 5, 6.0, 8.0, 25, 1.0, 1.4, 0.55, 5, 8, 0.0)
        RaceDistance.TEN_K -> DistanceProfile(6, 16, 2, 6, 8.0, 10.0, 25, 1.0, 1.5, 0.65, 8, 8, 0.0)
        RaceDistance.HALF_MARATHON -> DistanceProfile(8, 20, 2, 8, 13.0, 14.0, 30, 1.5, 1.6, 0.8, 10, 10, 10.0)
        RaceDistance.MARATHON -> DistanceProfile(8, 24, 3, 10, 20.0, 22.0, 35, 2.0, 1.75, 1.0, 15, 12, 18.0)
    }

/**
 * Builds a plan for a 5K up to a marathon from a [RunSetup]: a gradual build with a step-back every
 * fourth week, one long run and one harder workout a week, and a taper ending on race day.
 */
object RunningPlanGenerator {

    private const val MAX_LONG_RUN_SECONDS = 220 * 60

    /** The distance of the time trials for a plan toward [goal]. */
    fun timeTrialDistance(goal: RaceDistance): RaceDistance =
        if (goal < RaceDistance.HALF_MARATHON) RaceDistance.FIVE_K else RaceDistance.TEN_K

    /** The plan lengths, in weeks, that work for [distance]. */
    fun weekRange(distance: RaceDistance): IntRange = distance.profile.minWeeks..distance.profile.maxWeeks

    /** The length offered first when there is no race date to count back from. */
    fun defaultWeeks(distance: RaceDistance): Int = when (distance) {
        RaceDistance.FIVE_K -> 8
        RaceDistance.TEN_K -> 10
        RaceDistance.HALF_MARATHON -> 12
        RaceDistance.MARATHON -> 18
    }

    /** The finishing day of a [weeks]-week plan with no race: the last week's long run day. */
    fun endDate(startDate: LocalDate, weeks: Int, longRunDay: Int): LocalDate =
        startDate.monday().plus(weeks - 1, DateTimeUnit.WEEK).plus(longRunDay, DateTimeUnit.DAY)

    /** How many calendar weeks a plan from [startDate] to [endDate] touches. */
    fun weeksBetween(startDate: LocalDate, endDate: LocalDate): Int =
        startDate.monday().daysUntil(endDate.monday()) / 7 + 1

    private class Week(val index: Int, val longMiles: Double, val totalMiles: Double, val isStepBack: Boolean)

    fun generate(setup: RunSetup): PlanResult {
        val raceMonday = setup.raceDate.monday()
        val startMonday = setup.startDate.monday()
        val available = startMonday.daysUntil(raceMonday) / 7 + 1
        val profile = setup.goalDistance.profile
        if (available < profile.minWeeks || setup.startDate >= setup.raceDate) return PlanResult.TooShort(profile.minWeeks)
        val total = min(available, profile.maxWeeks)
        val firstMonday = raceMonday.plus(-(total - 1), DateTimeUnit.WEEK)

        val paces = TrainingPaces.from(setup.fitness, setup.goalSeconds, setup.goalDistance)
        val weeks = volume(setup, paces, total)
        val peakLong = weeks.maxOf { it.longMiles }

        val trialWeeks = trialWeeks(weeks, total - profile.taperWeeks)

        val workouts = weeks.flatMap { week ->
            weekWorkouts(setup, paces, week, total, trialWeeks, firstMonday.plus(week.index, DateTimeUnit.WEEK))
        }.filter { it.date >= setup.startDate && it.date <= setup.raceDate }.sortedBy { it.date }

        val warnings = warnings(setup, paces, total, peakLong)
        return PlanResult.Success(finished(workouts, setup, paces), paces, total, peakLong, warnings)
    }

    /**
     * Time trials go in every other lighter week, on fresh legs, starting with the first so that the
     * paces are checked early. A build with no lighter week gets one halfway.
     */
    private fun trialWeeks(weeks: List<Week>, build: Int): Set<Int> =
        weeks.filter { it.index < build && it.isStepBack }.map { it.index }
            .filterIndexed { order, _ -> order % 2 == 0 }.toSet()
            .ifEmpty { setOf(build / 2) }

    private fun warnings(setup: RunSetup, paces: TrainingPaces, total: Int, peakLong: Double): List<PlanWarning> = buildList {
        val profile = setup.goalDistance.profile
        val goal = setup.goalSeconds
        if (setup.weeklyMiles < profile.lowBase) add(PlanWarning.LOW_BASE)
        if (total < profile.shortPlan) add(PlanWarning.SHORT_PLAN)
        if (peakLong < profile.shortLongRun) add(PlanWarning.SHORT_LONG_RUN)
        if (goal != null && goal < paces.predictedRaceSeconds * 0.95) add(PlanWarning.AMBITIOUS_GOAL)
        val quality = runDays(setup).quality
        if (quality == 1 || quality == 6) add(PlanWarning.BACK_TO_BACK)
    }

    /** Lays the runner's heart rate and run-walk choices over the plan's runs. */
    private fun finished(workouts: List<RunWorkout>, setup: RunSetup, paces: TrainingPaces): List<RunWorkout> =
        workouts.map { workout ->
            val max = setup.maxHeartRate
            val guided = if (max == null) workout else HeartRate.apply(workout, max, paces, setup.heartRateTargets)
            setup.runWalk?.apply(guided) ?: guided
        }

    /** Long-run and weekly distance for every week. */
    private fun volume(setup: RunSetup, paces: TrainingPaces, total: Int): List<Week> {
        val profile = setup.goalDistance.profile
        val build = total - profile.taperWeeks
        val stepBack = (0 until build).map { it % 4 == 3 && it != build - 1 }
        val fullWeeks = stepBack.count { !it }

        val timeCap = floor(MAX_LONG_RUN_SECONDS.toDouble() / paces.easy.middle)
        val usual = if (setup.weeklyMiles >= profile.highBase) profile.highBaseLongRun else profile.longRun
        // Someone already running further than usual for this distance isn't cut right back.
        val longTarget = min(max(usual, min(setup.longestRunMiles.toDouble(), usual * 1.5)), timeCap)
        val longStart = setup.longestRunMiles.toDouble().coerceIn(3.0, longTarget)
        val longStep = min(profile.longStep, (longTarget - longStart) / (fullWeeks - 1))

        val ceiling = when (setup.daysPerWeek) {
            3 -> 30.0
            4 -> 40.0
            5 -> 50.0
            else -> 55.0
        } * profile.volumeShare
        val volumeStart = max(setup.weeklyMiles.toDouble(), 6.0)
        val volumePeak = max(volumeStart, min(volumeStart * profile.growth, ceiling))

        val weeks = mutableListOf<Week>()
        var full = 0
        var lastLong = longStart
        var lastVolume = volumeStart
        for (index in 0 until build) {
            if (stepBack[index]) {
                weeks += Week(index, half(lastLong * 0.7), lastVolume * 0.8, isStepBack = true)
            } else {
                lastLong = half(longStart + longStep * full)
                val linear = volumeStart + (volumePeak - volumeStart) * full / (fullWeeks - 1)
                // Never more than 10% above the previous full week.
                lastVolume = min(linear, volumeStart * 1.1.pow(full))
                weeks += Week(index, lastLong, lastVolume, isStepBack = false)
                full++
            }
        }
        weeks += taperWeeks(profile.taperWeeks, build, lastLong, lastVolume)
        weeks += Week(total - 1, 0.0, lastVolume * 0.3, isStepBack = false)
        return weeks
    }

    /** Lighter weeks between the build and race week. */
    private fun taperWeeks(count: Int, build: Int, lastLong: Double, lastVolume: Double): List<Week> = when (count) {
        3 -> listOf(
            Week(build, half(lastLong * 0.65), lastVolume * 0.75, isStepBack = false),
            Week(build + 1, half(min(lastLong * 0.5, 10.0)), lastVolume * 0.55, isStepBack = false),
        )
        2 -> listOf(Week(build, half(lastLong * 0.6), lastVolume * 0.65, isStepBack = false))
        else -> emptyList()
    }

    private fun weekWorkouts(
        setup: RunSetup,
        paces: TrainingPaces,
        week: Week,
        total: Int,
        trialWeeks: Set<Int>,
        monday: LocalDate,
    ): List<RunWorkout> {
        val profile = setup.goalDistance.profile
        val number = week.index + 1
        val isRaceWeek = week.index == total - 1
        val isTrialWeek = week.index in trialWeeks
        val (qualityOffset, easyOffsets) = runDays(setup)
        fun dateAt(offset: Int) = monday.plus((setup.longRunDay + offset) % 7, DateTimeUnit.DAY)

        val specific = week.index >= total - profile.specificWeeks && week.index < total - profile.taperWeeks
        val hardLong = setup.goalDistance >= RaceDistance.HALF_MARATHON && specific && !week.isStepBack &&
            !isTrialWeek && week.index % 2 == 0
        val quality = if (isTrialWeek) timeTrial(setup.goalDistance, paces) else {
            QualityPlan(setup.goalDistance, paces, week, total).session(hardLong, setup.includeHills)
        }
        val qualityWorkout = RunWorkout(dateAt(qualityOffset), number, quality.first, quality.second)

        if (isRaceWeek) return raceWeek(setup, paces, number, qualityWorkout, easyOffsets, ::dateAt)

        val long = longRun(dateAt(0), week, total, setup.goalDistance, hardLong, paces)
        val recovery = recoveryRun(setup, paces, number, easyOffsets, ::dateAt)
        val easyRuns = easyRuns(setup, paces, week, listOf(qualityWorkout) + listOfNotNull(recovery), easyOffsets, ::dateAt)
        return listOf(long, qualityWorkout) + listOfNotNull(recovery) + easyRuns +
            crossTraining(setup, number, total, listOf(0, qualityOffset) + easyOffsets, ::dateAt)
    }

    /** Short, gentle running, then nothing the day before the race. */
    private fun raceWeek(
        setup: RunSetup,
        paces: TrainingPaces,
        number: Int,
        qualityWorkout: RunWorkout,
        easyOffsets: List<Int>,
        dateAt: (Int) -> LocalDate,
    ): List<RunWorkout> {
        val lastRunDay = setup.raceDate.plus(-2, DateTimeUnit.DAY)
        val gentle = if (setup.goalDistance == RaceDistance.FIVE_K) 2.0 else 3.0
        val others = easyOffsets.filter { it != 1 }.map { easy(dateAt(it), number, gentle, paces) }
        val before = (listOf(qualityWorkout) + others).filter { it.date <= lastRunDay }
        val race = RunStep(StepKind.RUN, miles = setup.goalDistance.miles, pace = paces.race)
        val type = if (setup.hasRaceDate) RunType.RACE else RunType.GOAL_RUN
        return before + RunWorkout(setup.raceDate, number, type, listOf(RunBlock(listOf(race))))
    }

    /** The day after the long run, when it is a running day, is very short and very easy. */
    private fun recoveryRun(
        setup: RunSetup,
        paces: TrainingPaces,
        number: Int,
        easyOffsets: List<Int>,
        dateAt: (Int) -> LocalDate,
    ): RunWorkout? {
        if (1 !in easyOffsets) return null
        val miles = if (setup.weeklyMiles >= 30) 3.0 else 2.0
        val pace = PaceRange(paces.easy.slow, paces.easy.slow + 30)
        val run = RunStep(StepKind.RUN, miles = miles, pace = pace)
        return RunWorkout(dateAt(1), number, RunType.RECOVERY, listOf(RunBlock(listOf(run))))
    }

    /** The other easy runs, sharing what the long run and [others] leave of the week's distance. */
    private fun easyRuns(
        setup: RunSetup,
        paces: TrainingPaces,
        week: Week,
        others: List<RunWorkout>,
        easyOffsets: List<Int>,
        dateAt: (Int) -> LocalDate,
    ): List<RunWorkout> {
        val plainOffsets = easyOffsets.filter { it != 1 }
        val remaining = others.fold(week.totalMiles - week.longMiles) { left, run -> left - run.estimatedMiles(paces.easy.middle) }
        val shortest = if (setup.weeklyMiles >= 15) 3.0 else 2.0
        // With no other easy day there is nothing to share the remaining distance between.
        val share = if (plainOffsets.isEmpty()) 0.0 else remaining / plainOffsets.size
        val easyMiles = half(share.coerceIn(shortest, max(shortest, min(10.0, week.longMiles * 0.75))))
        // Strides go on one easy run a week, or two when there are three or more to choose from.
        val stridedRuns = if (plainOffsets.size >= 3) 2 else 1
        return plainOffsets.mapIndexed { index, offset ->
            easy(dateAt(offset), week.index + 1, easyMiles, paces, strides = index < stridedRuns && !week.isStepBack)
        }
    }

    /** Which days the runs other than the long one fall on, counted in days after the long run. */
    private data class RunDays(val quality: Int, val easy: List<Int>)

    /**
     * Picks from the available days: the harder workout as close to two days after the long run as
     * possible, then whichever set spreads the runs most evenly through the week.
     */
    private fun runDays(setup: RunSetup): RunDays {
        val available = setup.availableDays.map { (it - setup.longRunDay + 7) % 7 }.filter { it != 0 }.sorted()
        // Plans saved before the days were asked keep the layout they were built with.
        if (available.isEmpty()) {
            return when (setup.daysPerWeek) {
                3 -> RunDays(2, listOf(4))
                4 -> RunDays(2, listOf(3, 5))
                5 -> RunDays(2, listOf(1, 3, 5))
                else -> RunDays(2, listOf(1, 3, 4, 6))
            }
        }
        val others = min(setup.daysPerWeek - 1, available.size)
        fun qualityRank(days: List<Int>) = QUALITY_PREFERENCE.indexOfFirst { it in days }
        fun unevenness(days: List<Int>) = (listOf(0) + days + 7).zipWithNext { a, b -> (b - a) * (b - a) }.sum()
        val chosen = available.combinations(others)
            .minWith(compareBy<List<Int>>({ qualityRank(it) }, { unevenness(it) }, { it.joinToString("") }))
        val quality = QUALITY_PREFERENCE.first { it in chosen }
        return RunDays(quality, chosen - quality)
    }

    private val QUALITY_PREFERENCE = listOf(2, 3, 4, 5, 6, 1)

    private fun <T> List<T>.combinations(size: Int): List<List<T>> = when {
        size == 0 -> listOf(emptyList())
        size > this.size -> emptyList()
        else -> drop(1).combinations(size - 1).map { listOf(first()) + it } + drop(1).combinations(size)
    }

    /** Strength and mobility sessions, on rest days where there are enough of them. */
    private fun crossTraining(
        setup: RunSetup,
        number: Int,
        total: Int,
        runOffsets: List<Int>,
        dateAt: (Int) -> LocalDate,
    ): List<RunWorkout> {
        val rest = (1..6).filter { it !in runOffsets }
        // Keep clear of the day after the long run, and most of all the day before it.
        val preferred = (rest.filter { it != 1 && it != 6 } + rest.filter { it == 1 } +
            runOffsets.filter { it !in listOf(0, 1, 6) } + rest.filter { it == 6 } + listOf(1, 6)).distinct()
        // One session fewer in the last week before race week.
        val wanted = if (setup.strengthWorkoutId == null) 0 else {
            if (number == total - 1) min(1, setup.strengthPerWeek) else setup.strengthPerWeek
        }
        val strength = mutableListOf<Int>()
        repeat(wanted) {
            val apart = preferred.firstOrNull { day -> strength.all { abs(it - day) >= 2 } }
            strength += apart ?: preferred.first { it !in strength }
        }
        val mobility = setup.mobilityWorkoutId?.let { (rest + preferred).firstOrNull { it !in strength } }
        return strength.map { RunWorkout(dateAt(it), number, RunType.STRENGTH, emptyList()) } +
            listOfNotNull(mobility?.let { RunWorkout(dateAt(it), number, RunType.MOBILITY, emptyList()) })
    }

    private fun easy(date: LocalDate, week: Int, miles: Double, paces: TrainingPaces, strides: Boolean = false): RunWorkout {
        val run = RunBlock(listOf(RunStep(StepKind.RUN, miles = miles, pace = paces.easy)))
        val finish = RunBlock(listOf(RunStep(StepKind.STRIDE, seconds = 20), RunStep(StepKind.RECOVER, seconds = 60)), times = 5)
        return RunWorkout(date, week, RunType.EASY, if (strides) listOf(run, finish) else listOf(run))
    }

    /** The long run, varied from week to week: steady, progressive, in blocks, or with race pace in it. */
    private fun longRun(
        date: LocalDate,
        week: Week,
        total: Int,
        distance: RaceDistance,
        hard: Boolean,
        paces: TrainingPaces,
    ): RunWorkout {
        val miles = week.longMiles
        fun run(length: Double, pace: PaceRange) = RunStep(StepKind.RUN, miles = length, pace = pace)
        fun of(type: RunType, vararg blocks: RunBlock) = RunWorkout(date, week.index + 1, type, blocks.toList())
        fun of(type: RunType, vararg steps: RunStep) = of(type, *steps.map { RunBlock(listOf(it)) }.toTypedArray())

        val plain = of(RunType.LONG, run(miles, paces.easy))
        if (week.isStepBack || week.index >= total - distance.profile.taperWeeks || miles < 5.0) return plain

        if (hard) {
            // Alternate the two ways of putting race pace into a long run.
            if (week.index % 4 == 0 || miles < 8.0) {
                val finish = half((miles * 0.35).coerceIn(1.0, 8.0))
                return of(RunType.LONG_FAST_FINISH, run(miles - finish, paces.easy), run(finish, paces.race))
            }
            val block = half((miles * 0.15).coerceIn(1.0, 4.0))
            val warmUp = half(miles * 0.2)
            return of(
                RunType.LONG_RACE_PACE,
                RunBlock(listOf(run(warmUp, paces.easy))),
                RunBlock(listOf(run(block, paces.race), run(1.0, paces.easy)), times = 2),
                RunBlock(listOf(run(miles - warmUp - 2 * (block + 1.0), paces.easy))),
            )
        }
        val specific = week.index >= total - distance.profile.specificWeeks
        return when {
            // In the race-specific weeks the other long runs stay easy; the midweek run carries race pace.
            specific && distance >= RaceDistance.HALF_MARATHON -> plain
            week.index % 4 == 1 -> {
                val third = half(miles / 3)
                of(
                    RunType.LONG_PROGRESSION,
                    run(miles - 2 * third, paces.easy),
                    run(third, PaceRange(paces.steady.slow, paces.easy.fast)),
                    run(third, paces.steady),
                )
            }
            week.index % 4 == 2 -> {
                val block = half((miles * 0.15).coerceAtLeast(1.0))
                val warmUp = half(miles * 0.25)
                of(
                    RunType.LONG_BLOCKS,
                    RunBlock(listOf(run(warmUp, paces.easy))),
                    RunBlock(listOf(run(block, paces.steady), run(0.5, paces.easy)), times = 2),
                    RunBlock(listOf(run(miles - warmUp - 2 * (block + 0.5), paces.easy))),
                )
            }
            else -> plain
        }
    }

    private fun sandwich(paces: TrainingPaces, warmUp: Double, main: RunBlock) = listOf(
        RunBlock(listOf(RunStep(StepKind.WARMUP, miles = warmUp, pace = paces.easy))),
        main,
        RunBlock(listOf(RunStep(StepKind.COOLDOWN, miles = 1.0, pace = paces.easy))),
    )

    private fun timeTrial(goal: RaceDistance, paces: TrainingPaces): Pair<RunType, List<RunBlock>> {
        val effort = RunStep(StepKind.RUN, miles = timeTrialDistance(goal).miles)
        return RunType.TIME_TRIAL to sandwich(paces, 1.5, RunBlock(listOf(effort)))
    }

    /** The week's harder workout: speed play first, then intervals and tempo, then race pace. */
    private class QualityPlan(
        private val distance: RaceDistance,
        private val paces: TrainingPaces,
        private val week: Week,
        private val total: Int,
    ) {
        private val profile = distance.profile
        private val build = total - profile.taperWeeks
        private val progress = (week.index.toDouble() / (build - 1)).coerceIn(0.0, 1.0)
        private val isShort = distance < RaceDistance.HALF_MARATHON

        fun session(hardLong: Boolean, includeHills: Boolean): Pair<RunType, List<RunBlock>> = when {
            total - week.index == 1 -> racePace(if (isShort) 1.0 else 2.0)
            week.index >= build -> taper()
            week.isStepBack -> fartlek(6)
            week.index >= total - profile.specificWeeks -> specific(hardLong)
            progress < 0.33 -> early(includeHills)
            else -> middle()
        }

        private fun taper() =
            if (total - week.index == 2) tempo(2.0) else racePace(half(min(5.0, max(3.0, week.totalMiles * 0.3))))

        private fun specific(hardLong: Boolean) = when {
            isShort && week.index % 2 == 0 -> racePaceRepeats()
            isShort && distance == RaceDistance.FIVE_K -> intervals()
            isShort || hardLong -> tempo(tempoMiles())
            else -> racePace(raceMiles())
        }

        private fun early(includeHills: Boolean) = when (week.index % 3) {
            0 -> session(RunType.ONE_ONES, 10 + week.index.coerceAtMost(6))
            1 -> (6 + week.index.coerceAtMost(4)).let { if (includeHills) hills(it) else fartlek(it) }
            else -> session(RunType.GEAR_SHIFT, 6 + week.index.coerceAtMost(2))
        }

        private fun middle() = when {
            isShort && week.index % 4 == 0 -> session(RunType.LADDER, 1)
            week.index % 2 == 0 -> intervals()
            // Break the first tempo work into repeats before holding it in one piece.
            progress < 0.5 -> session(RunType.CRUISE, 2, paces.tempo)
            else -> tempo(tempoMiles())
        }

        private fun tempoMiles() = half(min(2.0 + 3.0 * progress, max(2.0, week.totalMiles * 0.2)))

        private fun raceMiles() = half(
            if (distance == RaceDistance.MARATHON) {
                min(3.0 + 5.0 * progress, max(3.0, week.totalMiles * 0.25))
            } else {
                min(2.0 + 4.0 * progress, max(2.0, week.totalMiles * 0.25))
            },
        )

        private fun fartlek(times: Int) = RunType.FARTLEK to sandwich(
            paces,
            1.0,
            RunBlock(listOf(RunStep(StepKind.RUN, seconds = 60, pace = paces.interval), RunStep(StepKind.RECOVER, seconds = 90)), times),
        )

        private fun intervals(): Pair<RunType, List<RunBlock>> {
            val times = min(4 + (4 * progress).roundToInt(), max(4, (week.totalMiles * 0.5).toInt()))
            val rep = listOf(RunStep(StepKind.RUN, miles = 0.5, pace = paces.interval), RunStep(StepKind.RECOVER, seconds = 120))
            return RunType.INTERVALS to sandwich(paces, 1.5, RunBlock(rep, times))
        }

        private fun tempo(miles: Double) =
            RunType.TEMPO to sandwich(paces, 1.5, RunBlock(listOf(RunStep(StepKind.RUN, miles = miles, pace = paces.tempo))))

        private fun racePace(miles: Double) =
            RunType.RACE_PACE to sandwich(paces, 1.0, RunBlock(listOf(RunStep(StepKind.RUN, miles = miles, pace = paces.race))))

        /** A 5K or 10K is too fast to hold for long in training, so its race pace comes in repeats. */
        private fun racePaceRepeats(): Pair<RunType, List<RunBlock>> {
            val length = if (distance == RaceDistance.FIVE_K) 0.5 else 1.0
            val most = if (distance == RaceDistance.FIVE_K) 6 else 5
            val times = (most - 3 + (3 * progress).roundToInt()).coerceAtMost(max(2, (week.totalMiles * 0.25 / length).toInt()))
            val rep = listOf(RunStep(StepKind.RUN, miles = length, pace = paces.race), RunStep(StepKind.RECOVER, seconds = 90))
            return RunType.RACE_PACE to sandwich(paces, 1.0, RunBlock(rep, times))
        }

        private fun hills(times: Int): Pair<RunType, List<RunBlock>> {
            val rep = listOf(RunStep(StepKind.HILL, seconds = 45), RunStep(StepKind.RECOVER, seconds = 90))
            return RunType.HILLS to sandwich(paces, 1.5, RunBlock(rep, times))
        }

        /** The same structures as the single workouts, with a mile to warm up and cool down. */
        private fun session(type: RunType, reps: Int, pace: PaceRange? = null): Pair<RunType, List<RunBlock>> {
            val draft = RunDraft.of(type, null).copy(reps = reps, paceSeconds = pace?.middle)
            return type to draft.blocks()
        }
    }

    private fun half(miles: Double): Double = (miles * 2).roundToInt() / 2.0

    private fun LocalDate.monday(): LocalDate = plus(-dayOfWeek.ordinal, DateTimeUnit.DAY)
}
