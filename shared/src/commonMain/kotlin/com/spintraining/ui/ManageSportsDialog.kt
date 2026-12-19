package com.spintraining.ui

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
import com.spintraining.model.BackupCodec
import com.spintraining.model.BackupFile
import com.spintraining.model.InvalidBackupException
import com.spintraining.model.SportType
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.launch

@Composable
fun ManageSportsDialog(
    repository: WorkoutRepository,
    currentSports: Set<SportType>,
    currentCycleDays: Int,
    onResetCycle: () -> Unit,
    onBackupImported: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (selectedSports: Set<SportType>, cycleDays: Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedSports by remember { mutableStateOf(currentSports) }
    var cycleDays by remember { mutableStateOf(currentCycleDays) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Sauvegarde : message de résultat (texte, erreur ?) et fichier validé en attente de confirmation
    var backupStatus by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var pendingImport by remember { mutableStateOf<BackupFile?>(null) }
    val settingsScroll = rememberScrollState()
    // Le message s'affiche sous les boutons, souvent hors écran : on le ramène dans la vue.
    LaunchedEffect(backupStatus) {
        if (backupStatus != null) settingsScroll.animateScrollTo(settingsScroll.maxValue)
    }
    val backupPicker = rememberBackupFilePicker(
        exportContent = { repository.exportBackup() },
        onExportResult = { ok ->
            backupStatus = if (ok) "Sauvegarde exportée ✓" to false else "L'export a échoué." to true
        },
        onImportResult = { result ->
            result.fold(
                onSuccess = { text ->
                    try {
                        pendingImport = BackupCodec.decode(text)
                        backupStatus = null
                    } catch (e: InvalidBackupException) {
                        backupStatus = (e.message ?: "Fichier invalide.") to true
                    }
                },
                onFailure = { e -> backupStatus = (e.message ?: "Impossible de lire ce fichier.") to true }
            )
        }
    )

    // Gestion des catégories de séances
    var sportForWorkoutCats by remember { mutableStateOf<SportType?>(null) }
    var workoutCatsList by remember { mutableStateOf<List<String>>(emptyList()) }

    // Gestion des catégories d'exercices
    var sportForExerciseCats by remember { mutableStateOf<SportType?>(null) }
    var exerciseCatsList by remember { mutableStateOf<List<String>>(emptyList()) }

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
                    .verticalScroll(settingsScroll),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DISCIPLINES & GESTION DES CATÉGORIES",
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
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            workoutCatsList = repository.getCustomCategories(sport)
                                            sportForWorkoutCats = sport
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    shape = ShapePill,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AppBorderBright)
                                ) {
                                    Text("CATS SÉANCES", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextHigh)
                                }

                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            exerciseCatsList = repository.getCustomExerciseCategories(sport)
                                            sportForExerciseCats = sport
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    shape = ShapePill,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentPrimary.copy(alpha = 0.6f))
                                ) {
                                    Text("CATS EXERCICES", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AccentPrimary)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = AppBorder, thickness = 1.dp)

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

                OutlinedButton(
                    onClick = { showResetConfirmDialog = true },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = ShapeButton,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentDanger),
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

                HorizontalDivider(color = AppBorder, thickness = 1.dp)

                Text(
                    text = "SAUVEGARDE",
                    color = AccentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Tes séances, ton historique et tes réglages dans un fichier, à garder en lieu sûr ou à transférer sur un autre téléphone.",
                    color = TextMedium,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            backupStatus = null
                            backupPicker.export("spintraining-${todayIso()}.json")
                        },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = ShapeButton
                    ) { Text("EXPORTER", color = TextHigh, fontSize = 11.sp, fontWeight = FontWeight.Black) }
                    OutlinedButton(
                        onClick = {
                            backupStatus = null
                            backupPicker.import()
                        },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = ShapeButton
                    ) { Text("IMPORTER", color = TextHigh, fontSize = 11.sp, fontWeight = FontWeight.Black) }
                }
                backupStatus?.let { (message, isError) ->
                    Text(message, color = if (isError) AccentDanger else AccentSuccess, fontSize = 12.sp)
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

    pendingImport?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            containerColor = AppSurface,
            title = { Text("REMPLACER TES DONNÉES ?", color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Sauvegarde du ${formatDate(backup.exportedAt)} : ${backup.workouts.size} séance(s) et " +
                        "${backup.history.size} entrée(s) d'historique.\n\n" +
                        "Tes séances, ton historique et tes réglages actuels seront remplacés. Exporte-les d'abord si tu veux les garder.",
                    color = TextMedium,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingImport = null
                        coroutineScope.launch {
                            try {
                                repository.importBackup(backup)
                                onBackupImported()
                            } catch (e: Exception) {
                                backupStatus = "L'import a échoué, tes données n'ont pas été modifiées." to true
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentDanger),
                    shape = ShapeButton
                ) { Text("REMPLACER", color = TextHigh, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("ANNULER", color = TextMedium) }
            }
        )
    }

    // Modal Catégories de Séances
    sportForWorkoutCats?.let { sport ->
        ManageCategoriesDialog(
            title = "CATÉGORIES DE SÉANCES (${sport.tag})",
            initialCategories = workoutCatsList,
            onDismiss = { sportForWorkoutCats = null },
            onSave = { updated ->
                coroutineScope.launch {
                    repository.saveCustomCategories(sport, updated)
                    sportForWorkoutCats = null
                }
            }
        )
    }

    // Modal Catégories d'Exercices
    sportForExerciseCats?.let { sport ->
        ManageCategoriesDialog(
            title = "CATÉGORIES D'EXERCICES (${sport.tag})",
            initialCategories = exerciseCatsList,
            onDismiss = { sportForExerciseCats = null },
            onSave = { updated ->
                coroutineScope.launch {
                    repository.saveCustomExerciseCategories(sport, updated)
                    sportForExerciseCats = null
                }
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = AppSurface,
            title = {
                Text("RÉINITIALISER LE CYCLE ?", color = AccentDanger, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            },
            text = {
                Text("Toutes les séances redeviendront immédiatement disponibles dans la roue.", color = TextMedium, fontSize = 13.sp)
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
private fun todayIso(): String =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

private fun formatDate(epochMs: Long): String {
    val d = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault()).date
    return "${d.dayOfMonth.toString().padStart(2, '0')}/${d.monthNumber.toString().padStart(2, '0')}/${d.year}"
}
