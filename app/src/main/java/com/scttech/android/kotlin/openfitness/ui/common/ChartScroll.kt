package com.scttech.android.kotlin.openfitness.ui.common

import androidx.compose.runtime.Composable
import com.patrykandpatrick.vico.compose.cartesian.AutoScrollCondition
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.VicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState

/**
 * Scroll state for a chart over time: it opens on the most recent values, at the right, and returns there when a
 * new value is added. Older values are a scroll to the left.
 */
@Composable
fun rememberLatestFirstScrollState(): VicoScrollState = rememberVicoScrollState(
    initialScroll = Scroll.Absolute.End,
    autoScrollCondition = AutoScrollCondition.OnModelGrowth,
)
