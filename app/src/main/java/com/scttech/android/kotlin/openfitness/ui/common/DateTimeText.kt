package com.scttech.android.kotlin.openfitness.ui.common

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime

// Dates and times as the user's locale writes them. Nothing here uses a fixed pattern: localized styles and
// Android's best-pattern lookup put the parts in the locale's order ("Dec 5" in the US, "5. Dez." in Germany).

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

/** The date in one of the locale's standard styles: "Dec 5, 2026" for [FormatStyle.MEDIUM]. */
fun LocalDate.formatted(locale: Locale, style: FormatStyle = FormatStyle.MEDIUM): String =
    toJavaLocalDate().format(DateTimeFormatter.ofLocalizedDate(style).withLocale(locale))

@Composable
@ReadOnlyComposable
fun LocalDate.formatted(style: FormatStyle = FormatStyle.MEDIUM): String = formatted(currentLocale(), style)

/** Month and day without the year, for compact places such as chart axes: "Dec 5". */
fun LocalDate.formattedMonthDay(locale: Locale): String = withSkeleton("MMMd", locale)

@Composable
@ReadOnlyComposable
fun LocalDate.formattedMonthDay(): String = formattedMonthDay(currentLocale())

/** Weekday, month and day, as a day heading: "Saturday, Dec 5". */
@Composable
@ReadOnlyComposable
fun LocalDate.formattedWeekdayMonthDay(): String = withSkeleton("EEEEMMMd", currentLocale())

/** The month and year on their own, as a heading: "December 2026". */
@Composable
@ReadOnlyComposable
fun LocalDate.formattedMonthYear(): String = withSkeleton("LLLLyyyy", currentLocale())

/** The calendar date [this] instant falls on, in the device's time zone. */
fun Instant.localDate(): LocalDate = toLocalDateTime(TimeZone.currentSystemDefault()).date

/** The instant as a date and time in the device's time zone: "Dec 5, 2026, 9:05 AM". */
@Composable
@ReadOnlyComposable
fun Instant.formattedDateTime(): String =
    toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime()
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(currentLocale()))

private fun LocalDate.withSkeleton(skeleton: String, locale: Locale): String =
    toJavaLocalDate().format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
