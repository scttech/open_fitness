package com.scttech.android.kotlin.openfitness.domain.template

import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.model.ProgramConfig
import com.scttech.android.kotlin.openfitness.domain.model.ProgramDayType
import com.scttech.android.kotlin.openfitness.domain.model.ProgramGoalType
import com.scttech.android.kotlin.openfitness.domain.model.ProgramWeekSchedule
import com.scttech.android.kotlin.openfitness.domain.model.RepStrategyConfig
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import com.scttech.android.kotlin.openfitness.domain.model.TemplateCategory
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * A ready-made goal [Program]: one exercise trained toward a target, with periodic max tests.
 * [exerciseName] must match a starter exercise so the new program links to it.
 */
data class StarterGoalProgram(
    val name: String,
    val summary: String,
    val exerciseName: String,
    val goalType: ProgramGoalType,
    val goalTarget: Int,
    val config: ProgramConfig,
) {
    fun toProgram(profileId: Long, exerciseId: Long?, createdAt: Instant): Program = Program(
        profileId = profileId,
        name = name,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        goalType = goalType,
        goalTarget = goalTarget,
        config = config,
        createdAt = createdAt,
    )
}

/** One stretch of a [StarterPlan]: the same weekly layout repeated for [weeks] weeks. */
data class StarterPlanPhase(
    val name: String,
    val weeks: Int,
    /** Starter template name to train on each weekday; missing days are rest days. */
    val days: Map<DayOfWeek, String>,
)

/** A ready-made multi-week plan that puts starter template workouts on the calendar. */
data class StarterPlan(
    val name: String,
    val category: TemplateCategory,
    val summary: String,
    val phases: List<StarterPlanPhase>,
) {
    val totalWeeks: Int get() = phases.sumOf { it.weeks }

    /** Every template the plan uses, in first-use order. */
    val templateNames: List<String> get() = phases.flatMap { phase -> phase.days.toSortedMap().values }.distinct()

    val sessionsPerWeek: IntRange
        get() = phases.minOf { it.days.size }..phases.maxOf { it.days.size }
}

object StarterPrograms {

    private val MWF_TEST_SUNDAY = ProgramWeekSchedule(sunday = ProgramDayType.TEST)

    val goalPrograms: List<StarterGoalProgram> = listOf(
        StarterGoalProgram(
            name = "100 Push-Ups",
            summary = "Build from your first max test to 100 push-ups in a row. Three ladder sessions a week, retest on Sunday.",
            exerciseName = ExerciseNames.PUSH_UP,
            goalType = ProgramGoalType.REPS,
            goalTarget = 100,
            config = ProgramConfig(weekSchedule = MWF_TEST_SUNDAY),
        ),
        StarterGoalProgram(
            name = "20 Pull-Ups",
            summary = "A few solid sets and a final set to failure, three times a week. Retest every two weeks.",
            exerciseName = "Pull-Up",
            goalType = ProgramGoalType.REPS,
            goalTarget = 20,
            config = ProgramConfig(
                repStrategyConfig = RepStrategyConfig.AmrapFinisher(),
                weekSchedule = MWF_TEST_SUNDAY,
                retestEveryWeeks = 2,
                restSeconds = 120,
            ),
        ),
        StarterGoalProgram(
            name = "200 Squats",
            summary = "Bodyweight squat endurance: ladder sets three days a week, retest on Sunday.",
            exerciseName = "Bodyweight Squat",
            goalType = ProgramGoalType.REPS,
            goalTarget = 200,
            config = ProgramConfig(weekSchedule = MWF_TEST_SUNDAY, restSeconds = 60),
        ),
        StarterGoalProgram(
            name = "100 Sit-Ups",
            summary = "Core endurance with ladder sets three days a week, retest on Sunday.",
            exerciseName = "Sit-Up",
            goalType = ProgramGoalType.REPS,
            goalTarget = 100,
            config = ProgramConfig(weekSchedule = MWF_TEST_SUNDAY, restSeconds = 60),
        ),
        StarterGoalProgram(
            name = "50 Burpees",
            summary = "Fixed sets plus a final push, three times a week. Retest every two weeks.",
            exerciseName = ExerciseNames.BURPEE,
            goalType = ProgramGoalType.REPS,
            goalTarget = 50,
            config = ProgramConfig(
                repStrategyConfig = RepStrategyConfig.AmrapFinisher(),
                weekSchedule = MWF_TEST_SUNDAY,
                retestEveryWeeks = 2,
            ),
        ),
        StarterGoalProgram(
            name = "30 Dips",
            summary = "Straight sets at 70% of your training max, three times a week. Retest every two weeks.",
            exerciseName = "Dip",
            goalType = ProgramGoalType.REPS,
            goalTarget = 30,
            config = ProgramConfig(
                repStrategyConfig = RepStrategyConfig.StraightSets(),
                weekSchedule = MWF_TEST_SUNDAY,
                retestEveryWeeks = 2,
                restSeconds = 120,
            ),
        ),
        StarterGoalProgram(
            name = "5-Minute Plank",
            summary = "Timed holds at 70% of your training max, three times a week, retest on Sunday.",
            exerciseName = ExerciseNames.PLANK,
            goalType = ProgramGoalType.DURATION_SECONDS,
            goalTarget = 300,
            config = ProgramConfig(
                repStrategyConfig = RepStrategyConfig.StraightSets(setCount = 3),
                weekSchedule = MWF_TEST_SUNDAY,
                restSeconds = 60,
            ),
        ),
        StarterGoalProgram(
            name = "3-Minute Wall Sit",
            summary = "Timed holds at 70% of your training max, three times a week, retest on Sunday.",
            exerciseName = "Wall Sit",
            goalType = ProgramGoalType.DURATION_SECONDS,
            goalTarget = 180,
            config = ProgramConfig(
                repStrategyConfig = RepStrategyConfig.StraightSets(setCount = 3),
                weekSchedule = MWF_TEST_SUNDAY,
                restSeconds = 60,
            ),
        ),
    )

    val plans: List<StarterPlan> = listOf(
        StarterPlan(
            name = "6-Week BJJ Conditioning",
            category = TemplateCategory.MARTIAL_ARTS,
            summary = "Solo grappling conditioning around your mat days. Two weeks of movement and technique, " +
                "two weeks adding cardio rounds, then two weeks of harder round and grip work. Needs a grappling dummy.",
            phases = listOf(
                StarterPlanPhase(
                    name = "Foundation",
                    weeks = 2,
                    days = mapOf(
                        DayOfWeek.MONDAY to "BJJ Solo Movement Warm-Up",
                        DayOfWeek.WEDNESDAY to "BJJ Dummy Flow: Passing & Control",
                        DayOfWeek.FRIDAY to "BJJ Solo Core & Hips",
                    ),
                ),
                StarterPlanPhase(
                    name = "Build",
                    weeks = 2,
                    days = mapOf(
                        DayOfWeek.MONDAY to "BJJ Dummy Flow: Passing & Control",
                        DayOfWeek.TUESDAY to "BJJ Dummy Cardio Tabata",
                        DayOfWeek.THURSDAY to "BJJ Takedown Entry Reps",
                        DayOfWeek.SATURDAY to "BJJ Solo Core & Hips",
                    ),
                ),
                StarterPlanPhase(
                    name = "Peak",
                    weeks = 2,
                    days = mapOf(
                        DayOfWeek.MONDAY to "BJJ Dummy Round Conditioning",
                        DayOfWeek.TUESDAY to "BJJ Dummy Submission Practice",
                        DayOfWeek.THURSDAY to "BJJ Dummy Grip & Carry Density",
                        DayOfWeek.SATURDAY to "BJJ Dummy Cardio Tabata",
                    ),
                ),
            ),
        ),
        StarterPlan(
            name = "4-Week Beginner Kickstart",
            category = TemplateCategory.GENERAL,
            summary = "A gentle start: full-body strength, walk-jog intervals and mobility, building from " +
                "three to four sessions a week.",
            phases = listOf(
                StarterPlanPhase(
                    name = "Settle in",
                    weeks = 2,
                    days = mapOf(
                        DayOfWeek.MONDAY to TemplateNames.BEGINNER_FULL_BODY_STARTER,
                        DayOfWeek.WEDNESDAY to "Walk-Jog Beginner Intervals",
                        DayOfWeek.FRIDAY to TemplateNames.BEGINNER_FULL_BODY_STARTER,
                    ),
                ),
                StarterPlanPhase(
                    name = "Step up",
                    weeks = 2,
                    days = mapOf(
                        DayOfWeek.MONDAY to TemplateNames.BEGINNER_FULL_BODY_STARTER,
                        DayOfWeek.TUESDAY to "Walk-Jog Beginner Intervals",
                        DayOfWeek.THURSDAY to TemplateNames.BEGINNER_FULL_BODY_STARTER,
                        DayOfWeek.SATURDAY to "Morning Mobility Flow",
                    ),
                ),
            ),
        ),
        StarterPlan(
            name = "6-Week Fat Loss",
            category = TemplateCategory.FAT_LOSS,
            summary = "Circuits, intervals and steady walk-jog work. Starts at three sessions a week and builds to four.",
            phases = listOf(
                StarterPlanPhase(
                    name = "Base",
                    weeks = 2,
                    days = mapOf(
                        DayOfWeek.MONDAY to "Strength Circuit Density",
                        DayOfWeek.WEDNESDAY to "Walk-Jog Fat Burner",
                        DayOfWeek.FRIDAY to "Burn EMOM",
                    ),
                ),
                StarterPlanPhase(
                    name = "Build",
                    weeks = 4,
                    days = mapOf(
                        DayOfWeek.MONDAY to "Strength Circuit Density",
                        DayOfWeek.TUESDAY to "Walk-Jog Fat Burner",
                        DayOfWeek.THURSDAY to "Burn EMOM",
                        DayOfWeek.SATURDAY to "Metabolic Finisher Tabata",
                    ),
                ),
            ),
        ),
        StarterPlan(
            name = "8-Week Bone Strength",
            category = TemplateCategory.BONE_HEALTH,
            summary = "Loaded squats and deadlifts, impact work and core, for bone density through menopause and " +
                "beyond. Check with your doctor first if you have osteoporosis.",
            phases = listOf(
                StarterPlanPhase(
                    name = "Foundation",
                    weeks = 4,
                    days = mapOf(
                        DayOfWeek.MONDAY to "Bone Strong: Lower Body Follow Along",
                        DayOfWeek.WEDNESDAY to "Pelvic Floor & Core Basics",
                        DayOfWeek.FRIDAY to "Bone Strong: Upper Body & Spine Follow Along",
                    ),
                ),
                StarterPlanPhase(
                    name = "Load",
                    weeks = 4,
                    days = mapOf(
                        DayOfWeek.MONDAY to "Bone Builder: Squat Ladder",
                        DayOfWeek.WEDNESDAY to "Gentle Impact Intervals",
                        DayOfWeek.FRIDAY to "Bone Builder: Deadlift Ladder",
                        DayOfWeek.SATURDAY to "Menopause Strength Circuit",
                    ),
                ),
            ),
        ),
        StarterPlan(
            name = "4-Week Healthy Back",
            category = TemplateCategory.BACK_POSTURE,
            summary = "Short daily-ish sessions for posture and a stable core, for people who sit a lot.",
            phases = listOf(
                StarterPlanPhase(
                    name = "Reset",
                    weeks = 4,
                    days = mapOf(
                        DayOfWeek.MONDAY to "Healthy Back Core Stability",
                        DayOfWeek.TUESDAY to "Desk Break Reset",
                        DayOfWeek.WEDNESDAY to "Posture Fix Follow Along",
                        DayOfWeek.FRIDAY to "Healthy Back Core Stability",
                        DayOfWeek.SATURDAY to "Morning Mobility Flow",
                    ),
                ),
            ),
        ),
    )

    /**
     * The calendar events that put [plan] on [profileId]'s calendar from [startDate]. Each phase gets
     * one recurring event per workout, repeating on that workout's weekdays until the phase ends.
     * [workoutIdsByName] maps each of [StarterPlan.templateNames] to the profile's own copy.
     */
    fun planEvents(
        plan: StarterPlan,
        profileId: Long,
        startDate: LocalDate,
        workoutIdsByName: Map<String, Long>,
    ): List<ScheduledEvent> {
        val events = mutableListOf<ScheduledEvent>()
        var phaseStart = startDate
        for (phase in plan.phases) {
            val phaseEnd = phaseStart.plus(phase.weeks, DateTimeUnit.WEEK).plus(-1, DateTimeUnit.DAY)
            val daysByWorkout = phase.days.entries.groupBy({ it.value }, { it.key })
            for ((workoutName, weekdays) in daysByWorkout) {
                val firstDate = (0 until 7)
                    .map { phaseStart.plus(it, DateTimeUnit.DAY) }
                    .first { it.dayOfWeek in weekdays }
                if (firstDate > phaseEnd) continue
                events += ScheduledEvent(
                    profileId = profileId,
                    kind = ScheduledEventKind.WORKOUT,
                    title = workoutName,
                    workoutId = workoutIdsByName[workoutName],
                    date = firstDate,
                    notes = "${plan.name}: ${phase.name}",
                    repeatDays = weekdays.toSet(),
                    repeatUntil = phaseEnd,
                )
            }
            phaseStart = phaseEnd.plus(1, DateTimeUnit.DAY)
        }
        return events.sortedBy { it.date }
    }
}
