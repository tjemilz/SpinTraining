package com.spintraining.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.SportType
import com.spintraining.model.WorkoutTextParser
import kotlinx.coroutines.launch

@Composable
fun WorkoutListScreen(
    repository: WorkoutRepository,
    enabledSports: Set<SportType>,
    onBack: () -> Unit
) {

    val coroutineScope = rememberCoroutineScope()
    val sportsList = remember(enabledSports) { enabledSports.toList() }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { sportsList.size }
    )

    val currentSport = sportsList.getOrElse(pagerState.currentPage) { SportType.MUSCULATION }

    var isCreating by remember { mutableStateOf(false) }
    var workoutToEdit by remember { mutableStateOf<WorkoutEntity?>(null) }
    var workoutToDelete by remember { mutableStateOf<WorkoutEntity?>(null) }

    if (isCreating) {
        WorkoutEditorScreen(
            repository = repository,
            sportType = currentSport,
            initialWorkout = null,
            onDismiss = { isCreating = false },
            onConfirm = { id, name, category, duration, exercises ->
                coroutineScope.launch {
                    repository.saveWorkout(id, name, currentSport, category, duration, exercises)
                    isCreating = false
                }
            }
        )
        return
    }

    workoutToEdit?.let { workout ->
        WorkoutEditorScreen(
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
        return
    }

    BackHandler(enabled = true) {
        onBack()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = AppBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isCreating = true },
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
                                    text = "${WorkoutTextParser.formatRest(block.restSeconds)} repos",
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
