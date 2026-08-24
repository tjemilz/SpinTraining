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
import com.spintraining.model.ExerciseBlock
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.SportType
import kotlinx.coroutines.launch

@Composable
fun WorkoutListScreen(
    repository: WorkoutRepository,
    enabledSports: Set<SportType>,
    onBack: () -> Unit
) {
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
            // Barre supérieure avec flèche retour centrée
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
                        drawLine(color = TextHigh, start = Offset(0f, cy), end = Offset(w, cy), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(color = TextHigh, start = Offset(0f, cy), end = Offset(w * 0.45f, cy - h * 0.4f), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(color = TextHigh, start = Offset(0f, cy), end = Offset(w * 0.45f, cy + h * 0.4f), strokeWidth = stroke, cap = StrokeCap.Round)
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

            // Pages de séances swipeables
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) { pageIndex ->
                val sport = sportsList[pageIndex]
                val workouts by repository.getWorkoutsBySport(sport).collectAsState(initial = emptyList())

                if (workouts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
            onConfirm = { id, name, category, duration, exercises ->
                coroutineScope.launch {
                    repository.saveWorkout(id, name, currentSport, category, duration, exercises)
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
            onConfirm = { id, name, category, duration, exercises ->
                coroutineScope.launch {
                    repository.saveWorkout(id, name, workout.sportType, category, duration, exercises)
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
                Text("SUPPRIMER LA SÉANCE ?", color = TextHigh, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            },
            text = {
                Text("Confirmez la suppression définitive de \"${workout.name}\".", color = TextMedium, fontSize = 13.sp)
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .background(AccentPrimaryDim, ShapePill)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = workout.category.uppercase(),
                                color = AccentPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Text(
                            text = "${workout.durationMinutes} MIN • ${exercises.size} BLOCS",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = workout.name.uppercase(),
                        color = TextHigh,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.5.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp).background(AppSurfaceElevated, ShapePill)
                    ) {
                        Text("MOD", color = TextMedium, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp).background(AppSurfaceElevated, ShapePill)
                    ) {
                        Text("✕", color = AccentDanger, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            if (exercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = AppBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                exercises.forEach { block ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${block.phase.uppercase()} : ${block.title}",
                                color = TextHigh,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (block.restSeconds != null && block.restSeconds > 0) {
                                Text(
                                    text = "${block.restSeconds}s repos",
                                    color = AccentPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (block.details.isNotBlank()) {
                            Text(
                                text = block.details,
                                color = TextMedium,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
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
    onConfirm: (id: Long, name: String, category: String, duration: Int, exercises: List<ExerciseBlock>) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val isEditing = initialWorkout != null
    val workoutId = initialWorkout?.id ?: 0L

    var workoutTitle by remember { mutableStateOf(initialWorkout?.name ?: "") }
    var categoryText by remember { mutableStateOf(initialWorkout?.category ?: "") }
    var durationText by remember { mutableStateOf((initialWorkout?.durationMinutes ?: 45).toString()) }

    val initialExercises = remember(initialWorkout) {
        if (initialWorkout != null) ExerciseHelper.decode(initialWorkout.detailsJson) else emptyList()
    }
    val exerciseList = remember { mutableStateListOf<ExerciseBlock>().apply { addAll(initialExercises) } }

    val workoutCategories = remember { mutableStateListOf<String>() }
    val exerciseCategories = remember { mutableStateListOf<String>() }

    LaunchedEffect(sportType) {
        workoutCategories.clear()
        workoutCategories.addAll(repository.getCustomCategories(sportType))

        exerciseCategories.clear()
        exerciseCategories.addAll(repository.getCustomExerciseCategories(sportType))
    }

    // Gestion de l'édition / ajout d'un bloc d'exercice
    var editingBlockIndex by remember { mutableStateOf<Int?>(null) }
    var selectedPhase by remember { mutableStateOf("Série") }
    var blockTitle by remember { mutableStateOf("") }
    var blockDetails by remember { mutableStateOf("") }
    var blockRest by remember { mutableStateOf("") }

    // Dialog pour créer une nouvelle catégorie d'exercice
    var showNewExCategoryDialog by remember { mutableStateOf(false) }
    var newExCategoryName by remember { mutableStateOf("") }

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

                // Catégorie de séance
                Column {
                    OutlinedTextField(
                        value = categoryText,
                        onValueChange = { categoryText = it },
                        label = { Text("Catégorie de la séance") },
                        singleLine = true,
                        colors = appTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (workoutCategories.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            workoutCategories.forEach { cat ->
                                Surface(
                                    color = AppSurfaceElevated,
                                    shape = ShapePill,
                                    modifier = Modifier
                                        .border(1.dp, AppBorderBright, ShapePill)
                                        .clickable { categoryText = cat }
                                ) {
                                    Text(
                                        text = "+ $cat",
                                        color = TextMedium,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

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
                    text = "BLOCS D'EXERCICES (${exerciseList.size})",
                    color = AccentPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                // Liste des blocs avec réordonnancement, édition et suppression
                exerciseList.forEachIndexed { index, block ->
                    val isCurrentBlockBeingEdited = (editingBlockIndex == index)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrentBlockBeingEdited) AccentPrimaryDim else AppBackground, ShapeCard)
                            .border(1.dp, if (isCurrentBlockBeingEdited) AccentPrimary else AppBorder, ShapeCard)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${index + 1}. ${block.phase.uppercase()} : ${block.title}",
                                color = TextHigh,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (block.details.isNotBlank()) {
                                Text(text = block.details, color = TextMedium, fontSize = 11.sp, maxLines = 2)
                            }
                            if (block.restSeconds != null && block.restSeconds > 0) {
                                Text(text = "${block.restSeconds}s de repos", color = AccentPrimary, fontSize = 10.sp)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val item = exerciseList.removeAt(index)
                                        exerciseList.add(index - 1, item)
                                        if (editingBlockIndex == index) editingBlockIndex = index - 1
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(26.dp).background(AppSurfaceElevated, ShapePill)
                            ) {
                                Text("↑", color = if (index > 0) TextHigh else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }

                            IconButton(
                                onClick = {
                                    if (index < exerciseList.size - 1) {
                                        val item = exerciseList.removeAt(index)
                                        exerciseList.add(index + 1, item)
                                        if (editingBlockIndex == index) editingBlockIndex = index + 1
                                    }
                                },
                                enabled = index < exerciseList.size - 1,
                                modifier = Modifier.size(26.dp).background(AppSurfaceElevated, ShapePill)
                            ) {
                                Text("↓", color = if (index < exerciseList.size - 1) TextHigh else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }

                            IconButton(
                                onClick = {
                                    editingBlockIndex = index
                                    val target = exerciseList[index]
                                    selectedPhase = target.phase
                                    blockTitle = target.title
                                    blockDetails = target.details
                                    blockRest = target.restSeconds?.toString() ?: ""
                                },
                                modifier = Modifier.size(26.dp).background(AppSurfaceElevated, ShapePill)
                            ) {
                                Text("MOD", color = AccentPrimary, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }

                            IconButton(
                                onClick = {
                                    exerciseList.removeAt(index)
                                    if (editingBlockIndex == index) {
                                        editingBlockIndex = null
                                        blockTitle = ""
                                        blockDetails = ""
                                        blockRest = ""
                                        selectedPhase = "Série"
                                    }
                                },
                                modifier = Modifier.size(26.dp).background(AppSurfaceElevated, ShapePill)
                            ) {
                                Text("✕", color = AccentDanger, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                // Formulaire d'ajout / modification de bloc
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (editingBlockIndex != null) AccentPrimary else AppBorder, ShapeCard)
                        .background(AppBackground, ShapeCard)
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (editingBlockIndex != null) "MODIFIER LE BLOC #${editingBlockIndex!! + 1}" else "+ NOUVEAU BLOC",
                                color = AccentPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )

                            if (editingBlockIndex != null) {
                                TextButton(
                                    onClick = {
                                        editingBlockIndex = null
                                        blockTitle = ""
                                        blockDetails = ""
                                        blockRest = ""
                                        selectedPhase = "Série"
                                    },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("ANNULER", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Choix de la catégorie d'exercice (+ bouton pour en ajouter une)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            exerciseCategories.forEach { cat ->
                                val isSelected = (selectedPhase.equals(cat, ignoreCase = true))
                                Surface(
                                    color = if (isSelected) AccentPrimary else AppSurface,
                                    shape = ShapePill,
                                    modifier = Modifier
                                        .border(1.dp, if (isSelected) AccentPrimary else AppBorder, ShapePill)
                                        .clickable { selectedPhase = cat }
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (isSelected) TextHigh else TextMedium,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Bouton pour ajouter une nouvelle catégorie d'exercice
                            Surface(
                                color = AppSurfaceElevated,
                                shape = ShapePill,
                                modifier = Modifier
                                    .border(1.dp, AccentPrimary.copy(alpha = 0.5f), ShapePill)
                                    .clickable { showNewExCategoryDialog = true }
                            ) {
                                Text(
                                    text = "+ NOUVELLE",
                                    color = AccentPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = blockTitle,
                            onValueChange = { blockTitle = it },
                            label = { Text("Titre / Volume (ex: 4x100m Crawl)") },
                            singleLine = true,
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = blockDetails,
                            onValueChange = { blockDetails = it },
                            label = { Text("Consignes / Détail (ex: 1 souple, 2 allures...)") },
                            minLines = 2,
                            maxLines = 4,
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = blockRest,
                            onValueChange = { blockRest = it },
                            label = { Text("Repos en s (optionnel, ex: 30)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (blockTitle.isNotBlank()) {
                                    val updatedBlock = ExerciseBlock(
                                        phase = selectedPhase.trim().ifBlank { "Série" },
                                        title = blockTitle.trim(),
                                        details = blockDetails.trim(),
                                        restSeconds = blockRest.toIntOrNull()
                                    )

                                    if (editingBlockIndex != null && editingBlockIndex!! in exerciseList.indices) {
                                        exerciseList[editingBlockIndex!!] = updatedBlock
                                        editingBlockIndex = null
                                    } else {
                                        exerciseList.add(updatedBlock)
                                    }

                                    blockTitle = ""
                                    blockDetails = ""
                                    blockRest = ""
                                    selectedPhase = "Série"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            shape = ShapeButton
                        ) {
                            Text(
                                text = if (editingBlockIndex != null) "ENREGISTRER LA MODIFICATION" else "+ AJOUTER CE BLOC",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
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
                        val finalCategory = categoryText.trim().ifBlank { "Général" }
                        onConfirm(workoutId, workoutTitle.trim(), finalCategory, duration, exerciseList.toList())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton
            ) {
                Text(if (isEditing) "ENREGISTRER LA SÉANCE" else "CRÉER LA SÉANCE", color = TextHigh, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ANNULER", color = TextMedium)
            }
        }
    )

    // Dialogue d'ajout rapide d'une catégorie d'exercice
    if (showNewExCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewExCategoryDialog = false },
            containerColor = AppSurface,
            title = {
                Text("NOUVELLE CATÉGORIE D'EXERCICE", color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Black)
            },
            text = {
                OutlinedTextField(
                    value = newExCategoryName,
                    onValueChange = { newExCategoryName = it },
                    label = { Text("Nom (ex: Pyramide, Drop-set, Jambes)") },
                    singleLine = true,
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newExCategoryName.trim()
                        if (trimmed.isNotBlank()) {
                            if (!exerciseCategories.contains(trimmed)) {
                                exerciseCategories.add(trimmed)
                                coroutineScope.launch {
                                    repository.saveCustomExerciseCategories(sportType, exerciseCategories.toList())
                                }
                            }
                            selectedPhase = trimmed
                            newExCategoryName = ""
                            showNewExCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                    shape = ShapeButton
                ) {
                    Text("AJOUTER", color = TextHigh, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewExCategoryDialog = false }) {
                    Text("ANNULER", color = TextMedium)
                }
            }
        )
    }
}