package com.spintraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.ExerciseTemplateEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.SportType
import kotlinx.coroutines.launch

@Composable
fun ExerciseTemplatesScreen(
    repository: WorkoutRepository,
    enabledSports: Set<SportType>,
    onBack: () -> Unit
) {
    BackHandler(enabled = true) {
        onBack()
    }
    val coroutineScope = rememberCoroutineScope()
    var selectedSport by remember(enabledSports) {
        mutableStateOf(enabledSports.firstOrNull() ?: SportType.MUSCULATION)
    }

    var templateToEdit by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var templateToDelete by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }

    val templates by repository.getTemplatesBySport(selectedSport).collectAsState(initial = emptyList())

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = AppBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = AccentPrimary,
                contentColor = TextHigh,
                shape = ShapePill
            ) {
                Text("+", fontSize = 26.sp, fontWeight = FontWeight.Black)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp).background(AppSurface, ShapePill).border(1.dp, AppBorder, ShapePill)
                ) {
                    Text("←", color = TextHigh, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "TEMPLATES D'EXERCICES",
                    color = TextHigh,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            SportSelector(
                availableSports = enabledSports.toList(),
                selectedSport = selectedSport,
                onSportSelected = { selectedSport = it }
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (templates.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AUCUN TEMPLATE POUR ${selectedSport.displayName.uppercase()}",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(templates, key = { it.id }) { template ->
                        Card(
                            shape = ShapeCard,
                            colors = CardDefaults.cardColors(containerColor = AppSurface),
                            modifier = Modifier.fillMaxWidth().border(1.dp, AppBorder, ShapeCard)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = template.name.uppercase(),
                                        color = TextHigh,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))

                                    val spec = buildString {
                                        append("${template.defaultSets} SÉRIES")
                                        if (template.defaultReps != null) append(" • ${template.defaultReps} REPS")
                                        if (template.defaultWeightKg != null && template.defaultWeightKg > 0) append(" @ ${template.defaultWeightKg} KG")
                                        if (template.defaultDistanceMeters != null) append(" • ${template.defaultDistanceMeters} M")
                                        append(" • ${template.defaultRestSeconds}S REPOS")
                                    }

                                    Text(
                                        text = spec,
                                        color = AccentPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(
                                        onClick = { templateToEdit = template },
                                        modifier = Modifier.size(32.dp).background(AppSurfaceElevated, ShapePill)
                                    ) {
                                        Text("MOD", color = TextMedium, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                    }
                                    IconButton(
                                        onClick = { templateToDelete = template },
                                        modifier = Modifier.size(32.dp).background(AppSurfaceElevated, ShapePill)
                                    ) {
                                        Text("✕", color = AccentDanger, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Ajout
    if (showCreateDialog) {
        TemplateEditorDialog(
            sportType = selectedSport,
            initialTemplate = null,
            onDismiss = { showCreateDialog = false },
            onSave = { template ->
                coroutineScope.launch {
                    repository.saveTemplate(template)
                    showCreateDialog = false
                }
            }
        )
    }

    // Modal Édition
    templateToEdit?.let { tpl ->
        TemplateEditorDialog(
            sportType = tpl.sportType,
            initialTemplate = tpl,
            onDismiss = { templateToEdit = null },
            onSave = { template ->
                coroutineScope.launch {
                    repository.saveTemplate(template)
                    templateToEdit = null
                }
            }
        )
    }

    // Confirmation suppression
    templateToDelete?.let { tpl ->
        AlertDialog(
            onDismissRequest = { templateToDelete = null },
            containerColor = AppSurface,
            title = {
                Text("SUPPRIMER LE TEMPLATE ?", color = TextHigh, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            },
            text = {
                Text("Voulez-vous supprimer le template \"${tpl.name}\" ?", color = TextMedium, fontSize = 13.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.deleteTemplate(tpl)
                            templateToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentDanger),
                    shape = ShapeButton
                ) {
                    Text("SUPPRIMER", color = TextHigh, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { templateToDelete = null }) {
                    Text("ANNULER", color = TextMedium)
                }
            }
        )
    }
}

@Composable
fun TemplateEditorDialog(
    sportType: SportType,
    initialTemplate: ExerciseTemplateEntity?,
    onDismiss: () -> Unit,
    onSave: (ExerciseTemplateEntity) -> Unit
) {
    val isEditing = initialTemplate != null
    var name by remember { mutableStateOf(initialTemplate?.name ?: "") }
    var sets by remember { mutableStateOf((initialTemplate?.defaultSets ?: 3).toString()) }
    var reps by remember { mutableStateOf((initialTemplate?.defaultReps ?: 10).toString()) }
    var weight by remember { mutableStateOf(initialTemplate?.defaultWeightKg?.toString() ?: "") }
    var rest by remember { mutableStateOf((initialTemplate?.defaultRestSeconds ?: 60).toString()) }
    var distance by remember { mutableStateOf(initialTemplate?.defaultDistanceMeters?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppSurface,
        title = {
            Text(
                text = if (isEditing) "MODIFIER LE TEMPLATE" else "NOUVEAU TEMPLATE (${sportType.tag})",
                color = TextHigh,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom de l'exercice") },
                    singleLine = true,
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = sets,
                        onValueChange = { sets = it },
                        label = { Text("Séries") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = appTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rest,
                        onValueChange = { rest = it },
                        label = { Text("Repos (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = appTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (sportType == SportType.MUSCULATION) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = reps,
                            onValueChange = { reps = it },
                            label = { Text("Reps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = appTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it },
                            label = { Text("Poids (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = appTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = distance,
                        onValueChange = { distance = it },
                        label = { Text("Distance (mètres)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = appTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val template = ExerciseTemplateEntity(
                            id = initialTemplate?.id ?: 0L,
                            name = name.trim(),
                            sportType = sportType,
                            defaultSets = sets.toIntOrNull() ?: 3,
                            defaultReps = reps.toIntOrNull(),
                            defaultWeightKg = weight.toDoubleOrNull(),
                            defaultRestSeconds = rest.toIntOrNull() ?: 60,
                            defaultDistanceMeters = distance.toIntOrNull()
                        )
                        onSave(template)
                    }
                },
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
}