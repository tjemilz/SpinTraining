package com.spintraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.FieldDefinition
import com.spintraining.model.SportType
import kotlinx.coroutines.launch

@Composable
fun ManageSportsDialog(
    repository: WorkoutRepository,
    currentSports: Set<SportType>,
    currentCycleDays: Int,
    onNavigateToTemplates: () -> Unit,
    onResetCycle: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (selectedSports: Set<SportType>, cycleDays: Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedSports by remember { mutableStateOf(currentSports) }
    var cycleDays by remember { mutableStateOf(currentCycleDays) }

    var sportToCustomizeFields by remember { mutableStateOf<SportType?>(null) }
    var customFieldsForSport by remember { mutableStateOf<List<FieldDefinition>>(emptyList()) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppSurface,
        title = {
            Text(
                text = "RÉGLAGES SYSTÈME",
                color = TextHigh,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Accès templates
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onNavigateToTemplates()
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = ShapeButton,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AppSurfaceElevated,
                        contentColor = TextHigh
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppBorderBright)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BIBLIOTHÈQUE D'EXERCICES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text("→", color = AccentPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                HorizontalDivider(color = AppBorder, thickness = 1.dp)

                Text(
                    text = "DISCIPLINES & STRUCTURE DES CHAMPS",
                    color = AccentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                SportType.entries.forEach { sport ->
                    val isSelected = selectedSports.contains(sport)
                    Card(
                        shape = ShapeCard,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) AccentPrimaryDim else AppBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isSelected) AccentPrimary else AppBorder, ShapeCard)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedSports = if (isSelected) {
                                            if (selectedSports.size > 1) selectedSports - sport else selectedSports
                                        } else {
                                            selectedSports + sport
                                        }
                                    }
                            ) {
                                Text(
                                    text = sport.displayName.uppercase(),
                                    color = if (isSelected) TextHigh else TextMedium,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isSelected) "ACTIF" else "+",
                                    color = if (isSelected) AccentPrimary else TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            TextButton(
                                onClick = {
                                    coroutineScope.launch {
                                        customFieldsForSport = repository.getSportFieldSchema(sport)
                                        sportToCustomizeFields = sport
                                    }
                                }
                            ) {
                                Text("CHAMPS", color = AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                HorizontalDivider(color = AppBorder, thickness = 1.dp)

                // Réglage du cycle glissant
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CYCLE GLISSANT",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${cycleDays}D",
                        color = AccentPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Slider(
                    value = cycleDays.toFloat(),
                    onValueChange = { cycleDays = it.toInt() },
                    valueRange = 1f..30f,
                    steps = 28,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentPrimary,
                        activeTrackColor = AccentPrimary,
                        inactiveTrackColor = AppBackground
                    )
                )

                HorizontalDivider(color = AppBorder, thickness = 1.dp)

                // Bouton Reset Cycle avec avertissement
                OutlinedButton(
                    onClick = { showResetConfirmDialog = true },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = ShapeButton,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AccentDanger
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentDanger.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "RÉINITIALISER LE CYCLE GLISSANT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = AccentDanger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedSports, cycleDays) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton
            ) {
                Text("ENREGISTRER", color = TextHigh, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ANNULER", color = TextMedium)
            }
        }
    )

    // Modale de personnalisation des champs d'un sport
    sportToCustomizeFields?.let { sport ->
        CustomizeFieldsDialog(
            sportType = sport,
            currentFields = customFieldsForSport,
            onDismiss = { sportToCustomizeFields = null },
            onSave = { updatedFields ->
                coroutineScope.launch {
                    repository.saveSportFieldSchema(sport, updatedFields)
                    sportToCustomizeFields = null
                }
            }
        )
    }

    // Modale d'avertissement pour la réinitialisation du cycle
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = AppSurface,
            title = {
                Text(
                    text = "RÉINITIALISER LE CYCLE ?",
                    color = AccentDanger,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            },
            text = {
                Text(
                    text = "Attention : vous allez réinitialiser l'historique du cycle en cours et annuler toute séance active.\n\nToutes les séances redeviendront immédiatement disponibles dans la roue.",
                    color = TextMedium,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.resetCycle()
                            showResetConfirmDialog = false
                            onResetCycle()
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentDanger),
                    shape = ShapeButton
                ) {
                    Text("OUI, RÉINITIALISER", color = TextHigh, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("ANNULER", color = TextMedium)
                }
            }
        )
    }
}