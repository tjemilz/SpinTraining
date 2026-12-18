package com.spintraining.ui

import androidx.compose.runtime.Composable

/** Keeps the display awake while this composable is in the composition. */
@Composable
expect fun KeepScreenOn()
