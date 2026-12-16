package com.scttech.android.kotlin.openfitness.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.schedule.ScheduleInputsSource
import com.scttech.android.kotlin.openfitness.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * Redraws the widget whenever what it shows changes while the app is running: a finished session, a schedule edit,
 * a profile switch or rename. The widget's own hourly refresh covers the date rolling over with the app closed.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@Singleton
class TodayWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val profileRepository: ProfileRepository,
    private val scheduleInputsSource: ScheduleInputsSource,
    @ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            profileRepository.currentProfileId
                .flatMapLatest { profileId ->
                    if (profileId == null) {
                        flowOf(null)
                    } else {
                        combine(profileRepository.observeProfile(profileId), scheduleInputsSource.observe(profileId)) { a, b -> a to b }
                    }
                }
                .distinctUntilChanged()
                .debounce(UPDATE_DEBOUNCE)
                .collect { TodayWidget().updateAll(context) }
        }
    }

    private companion object {
        /** Saving a session touches several tables in a row; one redraw covers them. */
        val UPDATE_DEBOUNCE = 500.milliseconds
    }
}
