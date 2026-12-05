package com.scttech.android.kotlin.openfitness.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * The locale to format text with. Unlike Locale.getDefault(), reading it through the configuration makes the caller
 * recompose when the user changes the app or device language.
 */
@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]
