package com.scttech.android.kotlin.openfitness.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber

/** [minutes] after midnight as a time of day in [locale]'s short style: "9:05 AM" in the US, "09:05" in Germany. */
fun formatMinutes(minutes: Int, locale: Locale): String =
    LocalTime.of(minutes / 60 % 24, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))

/** [minutes] after midnight as a time of day in the current locale. */
@Composable
@ReadOnlyComposable
fun formatMinutes(minutes: Int): String = formatMinutes(minutes, currentLocale())

/** The weekday's name in the current language: "Monday", or "Mon" with [TextStyle.SHORT]. */
@Composable
@ReadOnlyComposable
fun DayOfWeek.displayName(style: TextStyle = TextStyle.FULL): String =
    java.time.DayOfWeek.of(isoDayNumber).getDisplayName(style, currentLocale())
