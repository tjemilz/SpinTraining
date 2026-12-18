package com.spintraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import com.spintraining.model.ExerciseBlock
import com.spintraining.model.ExerciseHelper

@Composable
fun ActiveWorkoutScreen(
    workout: WorkoutEntity,
    onCompleteWorkout: () -> Unit,
    onCancelWorkout: () -> Unit
) {
    val hapticManager = rememberAppHapticManager()
    var showAbandonDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        showAbandonDialog = true
    }

    val exercises = remember(workout.detailsJson) {
        ExerciseHelper.decode(workout.detailsJson)
    }

    val checkedExercises = remember { mutableStateListOf<Boolean>().apply {
        addAll(List(exercises.size) { false })
    }}

    val completedCount = checkedExercises.count { it }
    val progress = if (exercises.isNotEmpty()) completedCount.toFloat() / exercises.size else 0f
    val activeBlockIndex = checkedExercises.indexOfFirst { !it }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .safeDrawingPadding(),
        containerColor = AppBackground,
        bottomBar = {
            Surface(
                color = AppSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(width = 1.dp, color = AppBorder, shape = androidx.compose.ui.graphics.RectangleShape)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            hapticManager.perform(HapticType.WINNER)
                            onCompleteWorkout()
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = ShapeButton,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                    ) {
                        Text(
                            text = "TERMINER LA SÉANCE (${completedCount}/${exercises.size})",
                            color = TextHigh,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // En-tête HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(AccentPrimaryDim, ShapePill)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${workout.sportType.tag} • ${workout.category.uppercase()}",
                                color = AccentPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "TRACKING EN COURS",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = workout.name,
                        color = TextHigh,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = { showAbandonDialog = true },
                    modifier = Modifier
                        .size(36.dp)
                        .background(AppSurface, ShapePill)
                        .border(1.dp, AppBorder, ShapePill)
                ) {
                    Text("✕", color = TextMedium, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progression
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PROGRESSION GLOBALE",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = AccentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(ShapePill),
                    color = AccentPrimary,
                    trackColor = AppSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Liste des blocs
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(exercises) { index, block ->
                    val isChecked = checkedExercises.getOrElse(index) { false }
                    val isActive = (index == activeBlockIndex)

                    if (isActive) {
                        // --- CARTE DU BLOC ACTIF ---
                        Card(
                            shape = ShapeCard,
                            colors = CardDefaults.cardColors(containerColor = AppSurfaceElevated),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(2.dp, AccentPrimary, ShapeCard)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(AccentPrimary, ShapePill)
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "BLOC ACTUEL • ${block.phase.uppercase()}",
                                            color = TextHigh,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.sp
                                        )
                                    }

                                    if (block.restSeconds != null && block.restSeconds > 0) {
                                        Text(
                                            text = "Repos : ${block.restSeconds}s",
                                            color = AccentPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = block.title,
                                    color = TextHigh,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )

                                if (block.details.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = block.details,
                                        color = TextHigh,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        // Déclenchement de la double impulsion de succès
                                        hapticManager.perform(HapticType.SUCCESS)
                                        checkedExercises[index] = true
                                    },
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = ShapeButton,
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentSuccess)
                                ) {
                                    Text(
                                        text = "VALIDER CE BLOC ✓",
                                        color = AppBackground,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // --- CARTE STANDARD / COMPACTE ---
                        Card(
                            shape = ShapeCard,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChecked) AppSurface.copy(alpha = 0.4f) else AppSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (isChecked) AccentSuccess.copy(alpha = 0.3f) else AppBorder,
                                    shape = ShapeCard
                                )
                                .clickable {
                                    if (index < checkedExercises.size) {
                                        val newState = !isChecked
                                        checkedExercises[index] = newState
                                        if (newState) {
                                            hapticManager.perform(HapticType.CLICK)
                                        }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (isChecked) AccentSuccess else AppBackground)
                                            .border(2.dp, if (isChecked) AccentSuccess else AppBorderBright, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChecked) {
                                            Text("✓", color = AppBackground, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = "${block.phase.uppercase()} : ${block.title}",
                                            color = if (isChecked) TextMuted else TextMedium,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (block.details.isNotBlank() && !isChecked) {
                                            Text(
                                                text = block.details,
                                                color = TextMuted,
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
            }
        }
    }

    if (showAbandonDialog) {
        AlertDialog(
            onDismissRequest = { showAbandonDialog = false },
            containerColor = AppSurface,
            title = {
                Text("ABANDONNER LA SÉANCE ?", color = TextHigh, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 1.sp)
            },
            text = {
                Text("L'entraînement ne sera pas comptabilisé dans votre cycle glissant.", color = TextMedium, fontSize = 13.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAbandonDialog = false
                        onCancelWorkout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentDanger),
                    shape = ShapeButton
                ) {
                    Text("ABANDONNER", color = TextHigh, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAbandonDialog = false }) {
                    Text("REPRENDRE", color = TextMedium)
                }
            }
        )
    }
}