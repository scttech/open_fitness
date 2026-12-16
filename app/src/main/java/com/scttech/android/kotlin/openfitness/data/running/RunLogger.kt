package com.scttech.android.kotlin.openfitness.data.running

import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunPlanRepository
import com.scttech.android.kotlin.openfitness.di.ApplicationScope
import com.scttech.android.kotlin.openfitness.domain.running.TrainingPaces
import com.scttech.android.kotlin.openfitness.domain.running.isDoneBy
import com.scttech.android.kotlin.openfitness.domain.running.matchRuns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Ticks the active profile's planned runs off the calendar as the runs they match arrive. */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class RunLogger @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val runPlanRepository: RunPlanRepository,
    private val activityRepository: RunActivityRepository,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            profileRepository.currentProfileId
                .filterNotNull()
                .flatMapLatest { profileId ->
                    combine(runPlanRepository.observePlan(profileId), activityRepository.observe(profileId)) { plan, runs ->
                        Triple(profileId, plan, runs)
                    }
                }
                // A long sync changes the runs many times a minute; only the latest need looking at.
                .conflate()
                .collect { (profileId, plan, runs) ->
                    if (plan == null) return@collect
                    val setup = plan.setup
                    val easyPace = TrainingPaces.from(setup.fitness, setup.goalSeconds, setup.goalDistance).easy.middle
                    matchRuns(plan.onCalendarDays(plan.workouts), runs, easyPace)
                        .filter { (planned, run) -> planned.isDoneBy(run, easyPace) }
                        .forEach { (planned, run) ->
                            runPlanRepository.markRunDone(profileId, planned.eventId, planned.date, run.startedAt)
                        }
                }
        }
    }
}
