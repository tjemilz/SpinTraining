package com.spintraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.spintraining.model.SportType

// Palette Dark Carbon & Tactical
val AppBackground       = Color(0xFF0A0B0E) // Fond principal ultra-sombre
val AppSurface          = Color(0xFF13151B) // Cartes et blocs
val AppSurfaceElevated  = Color(0xFF1A1D26) // Surélévation / Inputs
val AppBorder           = Color(0xFF242834) // Ligne de séparation fine
val AppBorderBright     = Color(0xFF383E50) // Bordure d'accentuation

// Couleurs sémantiques
val AccentPrimary       = Color(0xFFFF521B) // Orange cinétique haute visibilité
val AccentPrimaryDim    = Color(0x26FF521B) // Orange translucide pour les fonds
val AccentSuccess       = Color(0xFF10B981) // Vert validation / terminé
val AccentDanger        = Color(0xFFEF4444) // Rouge suppression

// Niveaux de texte
val TextHigh            = Color(0xFFF9FAFB) // Titres et valeurs clés
val TextMedium          = Color(0xFF9CA3AF) // Sous-titres et consignes
val TextMuted           = Color(0xFF525866) // Métriques secondaires et unités

// Couleur d'identification par discipline (historique, calendrier)
fun sportColor(sport: SportType?): Color = when (sport) {
    SportType.MUSCULATION -> AccentPrimary
    SportType.NATATION -> Color(0xFF38BDF8)
    SportType.COURSE -> Color(0xFF4ADE80)
    SportType.AUTRE -> Color(0xFFC084FC)
    null -> TextMuted
}

// Formes standardisées
val ShapeCard           = RoundedCornerShape(12.dp)
val ShapePill           = RoundedCornerShape(100.dp)
val ShapeButton         = RoundedCornerShape(10.dp)

@Composable
fun appTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextHigh,
    unfocusedTextColor = TextHigh,
    focusedBorderColor = AccentPrimary,
    unfocusedBorderColor = AppBorder,
    focusedLabelColor = AccentPrimary,
    unfocusedLabelColor = TextMedium,
    cursorColor = AccentPrimary,
    focusedContainerColor = AppSurfaceElevated,
    unfocusedContainerColor = AppSurface
)
/** Round bordered icon button for top bars (back, close, settings...). */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = TextHigh
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(40.dp)
            .background(AppSurface, ShapePill)
            .border(1.dp, AppBorder, ShapePill)
    ) {
        Icon(icon, contentDescription, tint = if (enabled) tint else TextMuted.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
    }
}

/** Borderless icon action inside a row or card, with a 40dp touch target. */
@Composable
fun ActionIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = TextMedium
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp)) {
        Icon(icon, contentDescription, tint = if (enabled) tint else TextMuted.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
    }
}
