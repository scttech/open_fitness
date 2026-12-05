package com.scttech.android.kotlin.openfitness.ui.common

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.CalendarItem
import com.scttech.android.kotlin.openfitness.domain.model.CalendarItemType
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind

// Display text for calendar items, shared by the calendar screen and the home-screen widget.

/** "Test: 100 Push-Ups" for a projected test day; otherwise the item's own title, or "Scheduled event" if it has none. */
fun CalendarItem.displayTitle(resources: Resources): String = when {
    isProjected && type == CalendarItemType.PROGRAM_TEST -> resources.getString(R.string.program_test_title, title)
    else -> eventTitle(resources, title)
}

/** A hand-scheduled event's title, or "Scheduled event" when it was saved without one. */
fun eventTitle(resources: Resources, title: String): String =
    title.ifBlank { resources.getString(R.string.scheduled_event) }

/** The line under the title: what kind of entry it is, or which exercise a program day trains. */
fun CalendarItem.displaySubtitle(resources: Resources): String = when {
    !isProjected -> resources.getString(type.eventKind.labelRes)
    type == CalendarItemType.PROGRAM_TEST -> resources.getString(R.string.program_test_subtitle, exerciseName.orEmpty())
    else -> resources.getString(R.string.program_workout_subtitle, exerciseName.orEmpty())
}

@Composable
@ReadOnlyComposable
fun CalendarItem.displayTitle(): String = displayTitle(LocalResources.current)

@Composable
@ReadOnlyComposable
fun CalendarItem.displaySubtitle(): String = displaySubtitle(LocalResources.current)

private val CalendarItemType.eventKind: ScheduledEventKind
    get() = when (this) {
        CalendarItemType.WORKOUT -> ScheduledEventKind.WORKOUT
        CalendarItemType.PROGRAM_SESSION -> ScheduledEventKind.PROGRAM_SESSION
        CalendarItemType.PROGRAM_TEST -> ScheduledEventKind.PROGRAM_TEST
        CalendarItemType.CUSTOM -> ScheduledEventKind.CUSTOM
    }
