package com.scttech.android.kotlin.openfitness.ui.common

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.scttech.android.kotlin.openfitness.ui.theme.InfoBlue40
import com.scttech.android.kotlin.openfitness.ui.theme.InfoBlue80

/** The "more about this" icon. Always blue, whatever colours the device's theme picks. */
@Composable
internal fun InfoIcon(contentDescription: String, modifier: Modifier = Modifier) {
    Icon(
        Icons.Outlined.Info,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = if (isSystemInDarkTheme()) InfoBlue80 else InfoBlue40,
    )
}
