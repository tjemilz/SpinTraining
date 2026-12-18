package com.spintraining.ui

import androidx.compose.runtime.Composable

enum class HapticType {
    TICK,       // Cran mécanique fin (roue qui tourne)
    CLICK,      // Clic standard (boutons)
    SUCCESS,    // Double impulsion nette (bloc validé)
    WINNER      // Célébration (séance tirée au sort / séance terminée)
}

interface AppHapticManager {
    fun perform(type: HapticType)
}

@Composable
expect fun rememberAppHapticManager(): AppHapticManager