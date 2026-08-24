package com.spintraining.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.Exercise
import com.spintraining.model.ExerciseField
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.FieldDefinition
import com.spintraining.model.SportType
import kotlinx.coroutines.launch

@Composable
fun WorkoutListScreen(
    repository: WorkoutRepository,
    enabledSports: Set<SportType>,
    onBack: () -> Unit
) {
    // Intercepte le geste de retour Android
    BackHandler(enabled = true) {
        onBack()
    }
    val coroutineScope = rememberCoroutineScope()
    val sportsList = remember(enabledSports) { enabledSports.toList() }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { sportsList.size }
    )

    val currentSport = sportsList.getOrElse(pagerState.currentPage) { SportType.MUSCULATION }

    var showCreateDialog by remember { mutableStateOf(false) }
    var workoutToEdit by remember { mutableStateOf<WorkoutEntity?>(null) }
    var workoutToDelete by remember { mutableStateOf<WorkoutEntity?>(null) }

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
            // Barre supérieure avec flèche retour vectorielle parfaitement centrée
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AppSurface)
                        .border(1.dp, AppBorder, CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val stroke = 2.dp.toPx()
                        val w = size.width
                        val h = size.height
                        val cy = h / 2f
                        // Ligne horizontale
                        drawLine(
                            color = TextHigh,
                            start = Offset(0f, cy),
                            end = Offset(w, cy),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        // Pointe haute
                        drawLine(
                            color = TextHigh,
                            start = Offset(0f, cy),
                            end = Offset(w * 0.45f, cy - h * 0.4f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        // Pointe basse
                        drawLine(
                            color = TextHigh,
                            start = Offset(0f, cy),
                            end = Offset(w * 0.45f, cy + h * 0.4f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "CATALOGUE SÉANCES",
                    color = TextHigh,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            // Sélecteur synchronisé avec le Pager
            SportSelector(
                availableSports = sportsList,
                selectedSport = currentSport,
                onSportSelected = { sport ->
                    val index = sportsList.indexOf(sport)
                    if (index >= 0) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Pages de séances scrollables horizontalement (swipe) et verticalement
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIndex ->
                val sport = sportsList[pageIndex]
                val workouts by repository.getWorkoutsBySport(sport).collectAsState(initial = emptyList())

                if (workouts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "AUCUNE SÉANCE ENREGISTRÉE POUR ${sport.displayName.uppercase()}",
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(workouts, key = { it.id }) { workout ->
                            WorkoutRowCard(
                                workout = workout,
                                onEdit = { workoutToEdit = workout },
                                onDelete = { workoutToDelete = workout }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        WorkoutEditorDialog(
            repository = repository,
            sportType = currentSport,
            initialWorkout = null,
            onDismiss = { showCreateDialog = false },
            onConfirm = { id, name, duration, exercises ->
                coroutineScope.launch {
                    repository.saveWorkout(id, name, currentSport, duration, exercises)
                    showCreateDialog = false
                }
            }
        )
    }

    workoutToEdit?.let { workout ->
        WorkoutEditorDialog(
            repository = repository,
            sportType = workout.sportType,
            initialWorkout = workout,
            onDismiss = { workoutToEdit = null },
            onConfirm = { id, name, duration, exercises ->
                coroutineScope.launch {
                    repository.saveWorkout(id, name, workout.sportType, duration, exercises)
                    workoutToEdit = null
                }
            }
        )
    }

    workoutToDelete?.let { workout ->
        AlertDialog(
            onDismissRequest = { workoutToDelete = null },
            containerColor = AppSurface,
            title = {
                Text(
                    text = "SUPPRIMER LA SÉANCE ?",
                    color = TextHigh,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            },
            text = {
                Text(
                    text = "Confirmez la suppression définitive de \"${workout.name}\".",
                    color = TextMedium,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.deleteWorkout(workout)
                            workoutToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentDanger),
                    shape = ShapeButton
                ) {
                    Text("SUPPRIMER", color = TextHigh, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { workoutToDelete = null }) {
                    Text("ANNULER", color = TextMedium)
                }
            }
        )
    }
}

@Composable
fun WorkoutRowCard(
    workout: WorkoutEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val exercises = remember(workout.detailsJson) {
        ExerciseHelper.decode(workout.detailsJson)
    }

    Card(
        shape = ShapeCard,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppBorder, ShapeCard)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workout.name.uppercase(),
                        color = TextHigh,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "${workout.durationMinutes} MIN  •  ${exercises.size} EXERCICES",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(32.dp)
                            .background(AppSurfaceElevated, ShapePill)
                    ) {
                        Text("MOD", color = TextMedium, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(32.dp)
                            .background(AppSurfaceElevated, ShapePill)
                    ) {
                        Text("✕", color = AccentDanger, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            if (exercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = AppBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                exercises.forEachIndexed { index, exercise ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}. ${exercise.name}",
                            color = TextMedium,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        val summary = exercise.fields.joinToString(" • ") { it.displayFormatted }
                        Text(
                            text = summary,
                            color = AccentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutEditorDialog(
    repository: WorkoutRepository,
    sportType: SportType,
    initialWorkout: WorkoutEntity?,
    onDismiss: () -> Unit,
    onConfirm: (id: Long, name: String, duration: Int, exercises: List<Exercise>) -> Unit
) {
    val isEditing = initialWorkout != null
    val workoutId = initialWorkout?.id ?: 0L

    var workoutTitle by remember { mutableStateOf(initialWorkout?.name ?: "") }
    var durationText by remember { mutableStateOf((initialWorkout?.durationMinutes ?: 45).toString()) }

    val initialExercises = remember(initialWorkout) {
        if (initialWorkout != null) ExerciseHelper.decode(initialWorkout.detailsJson) else emptyList()
    }
    val exerciseList = remember { mutableStateListOf<Exercise>().apply { addAll(initialExercises) } }

    var fieldDefinitions by remember { mutableStateOf<List<FieldDefinition>>(emptyList()) }
    val dynamicFieldValues = remember { mutableStateMapOf<String, String>() }

    val templates by repository.getTemplatesBySport(sportType).collectAsState(initial = emptyList())

    LaunchedEffect(sportType) {
        fieldDefinitions = repository.getSportFieldSchema(sportType)
        fieldDefinitions.forEach { f ->
            if (!dynamicFieldValues.containsKey(f.label)) {
                dynamicFieldValues[f.label] = f.defaultValue
            }
        }
    }

    var exName by remember { mutableStateOf("") }
    var restSeconds by remember { mutableStateOf("60") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppSurface,
        title = {
            Text(
                text = if (isEditing) "MODIFIER SÉANCE" else "NOUVELLE SÉANCE (${sportType.tag})",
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
                OutlinedTextField(
                    value = workoutTitle,
                    onValueChange = { workoutTitle = it },
                    label = { Text("Nom de la séance") },
                    singleLine = true,
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it },
                    label = { Text("Durée estimée (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "EXERCICES DE LA SÉANCE (${exerciseList.size})",
                    color = AccentPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                exerciseList.forEachIndexed { index, ex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppBackground, ShapeCard)
                            .border(1.dp, AppBorder, ShapeCard)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "${index + 1}. ${ex.name}", color = TextHigh, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = ex.fields.joinToString(" • ") { "${it.label}: ${it.displayFormatted}" }, color = TextMuted, fontSize = 10.sp)
                        }
                        IconButton(onClick = { exerciseList.removeAt(index) }, modifier = Modifier.size(24.dp)) {
                            Text("✕", color = AccentDanger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (templates.isNotEmpty()) {
                    Column {
                        Text(
                            text = "MODÈLES PRÉDÉFINIS (DÉFILER ET CLIQUER) :",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            templates.forEach { tpl ->
                                Surface(
                                    color = AppSurfaceElevated,
                                    shape = ShapePill,
                                    modifier = Modifier
                                        .border(1.dp, AppBorderBright, ShapePill)
                                        .clickable {
                                            exName = tpl.name
                                            restSeconds = tpl.defaultRestSeconds.toString()
                                            if (dynamicFieldValues.containsKey("Séries")) dynamicFieldValues["Séries"] = tpl.defaultSets.toString()
                                            if (dynamicFieldValues.containsKey("Répétitions")) dynamicFieldValues["Répétitions"] = (tpl.defaultReps ?: 10).toString()
                                            if (dynamicFieldValues.containsKey("Distance")) dynamicFieldValues["Distance"] = (tpl.defaultDistanceMeters ?: 100).toString()
                                            if (dynamicFieldValues.containsKey("Poids")) dynamicFieldValues["Poids"] = (tpl.defaultWeightKg ?: 0.0).toString()
                                        }
                                ) {
                                    Text(
                                        text = "+ ${tpl.name}",
                                        color = TextHigh,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AppBorder, ShapeCard)
                        .background(AppBackground, ShapeCard)
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = exName,
                            onValueChange = { exName = it },
                            label = { Text("Nom de l'exercice") },
                            singleLine = true,
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        fieldDefinitions.forEach { fieldDef ->
                            val currentValue = dynamicFieldValues[fieldDef.label] ?: fieldDef.defaultValue
                            OutlinedTextField(
                                value = currentValue,
                                onValueChange = { dynamicFieldValues[fieldDef.label] = it },
                                label = { Text(if (fieldDef.unit.isNotBlank()) "${fieldDef.label} (${fieldDef.unit})" else fieldDef.label) },
                                singleLine = true,
                                colors = appTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OutlinedTextField(
                            value = restSeconds,
                            onValueChange = { restSeconds = it },
                            label = { Text("Repos (secondes)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (exName.isNotBlank()) {
                                    val fields = fieldDefinitions.map { def ->
                                        ExerciseField(
                                            label = def.label,
                                            value = dynamicFieldValues[def.label]?.trim() ?: def.defaultValue,
                                            unit = def.unit
                                        )
                                    }

                                    exerciseList.add(
                                        Exercise(
                                            name = exName.trim(),
                                            fields = fields,
                                            restSeconds = restSeconds.toIntOrNull() ?: 60
                                        )
                                    )
                                    exName = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            shape = ShapeButton
                        ) {
                            Text("+ AJOUTER À LA SÉANCE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (workoutTitle.isNotBlank()) {
                        val duration = durationText.toIntOrNull() ?: 45
                        onConfirm(workoutId, workoutTitle.trim(), duration, exerciseList.toList())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton
            ) {
                Text(if (isEditing) "ENREGISTRER" else "CRÉER LA SÉANCE", color = TextHigh, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ANNULER", color = TextMedium)
            }
        }
    )
}