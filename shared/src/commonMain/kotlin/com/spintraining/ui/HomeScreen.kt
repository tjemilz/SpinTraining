package com.spintraining.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.SportType
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

@Composable
fun HomeScreen(
    repository: WorkoutRepository,
    enabledSports: Set<SportType>,
    cycleDays: Int,
    onStartWorkout: (WorkoutEntity) -> Unit,
    onNavigateToTemplates: () -> Unit,
    onUpdatePreferences: (selectedSports: Set<SportType>, cycleDays: Int) -> Unit,
    onNavigateToWorkouts: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    var selectedSport by remember(enabledSports) {
        mutableStateOf(enabledSports.firstOrNull() ?: SportType.MUSCULATION)
    }
    var drawnWorkout by remember { mutableStateOf<WorkoutEntity?>(null) }
    var isSpinning by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    var availableWorkouts by remember { mutableStateOf<List<WorkoutEntity>>(emptyList()) }

    LaunchedEffect(selectedSport, drawnWorkout, cycleDays) {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val cycleMs = cycleDays.toLong() * 24 * 60 * 60 * 1000
        availableWorkouts = repository.getAvailableWorkouts(selectedSport, nowMs - cycleMs)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // --- TOP BAR TECHNIQUE ---
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SPIN TRAINING",
                        color = TextHigh,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "CYCLE GLISSANT : ${cycleDays}D",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier
                        .size(40.dp)
                        .background(AppSurface, ShapePill)
                        .border(1.dp, AppBorder, ShapePill)
                ) {
                    Text("CFG", color = TextMedium, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SportSelector(
                availableSports = enabledSports.toList(),
                selectedSport = selectedSport,
                onSportSelected = {
                    if (!isSpinning) {
                        selectedSport = it
                        drawnWorkout = null
                    }
                }
            )
        }

        // --- CENTRE : CADRAN ET DÉCLENCHEUR ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            SpinWheel(
                items = availableWorkouts,
                isSpinning = isSpinning,
                onSpinFinished = { winner ->
                    drawnWorkout = winner
                    isSpinning = false
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (!isSpinning && availableWorkouts.isNotEmpty()) {
                        drawnWorkout = null
                        isSpinning = true
                    }
                },
                enabled = !isSpinning && availableWorkouts.isNotEmpty(),
                modifier = Modifier
                    .height(50.dp)
                    .fillMaxWidth(0.65f),
                shape = ShapeButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentPrimary,
                    disabledContainerColor = AppSurface
                )
            ) {
                Text(
                    text = if (isSpinning) "CALIBRAGE EN COURS..." else "LANCER LE TIRAGE",
                    color = if (availableWorkouts.isNotEmpty()) TextHigh else TextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (availableWorkouts.isEmpty() && !isSpinning) {
                Card(
                    shape = ShapeCard,
                    colors = CardDefaults.cardColors(containerColor = AppSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AccentSuccess.copy(alpha = 0.5f), ShapeCard)
                ) {
                    Text(
                        text = "Tu as effectué toutes tes séances pour ta durée de cycle, félicitations !",
                        color = AccentSuccess,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.3.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = drawnWorkout != null && !isSpinning,
                enter = fadeIn() + slideInVertically { it / 2 }
            ) {
                drawnWorkout?.let { workout ->
                    WorkoutResultBriefCard(
                        workout = workout,
                        onStart = {
                            coroutineScope.launch {
                                repository.startActiveWorkout(workout.id)
                                onStartWorkout(workout)
                            }
                        }
                    )
                }
            }
        }

        // --- BAS : GESTION DES SÉANCES ---
        OutlinedButton(
            onClick = onNavigateToWorkouts,
            enabled = !isSpinning,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = ShapeButton,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextHigh),
            border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder)
        ) {
            Text(
                text = "GÉRER LES SÉANCES (${availableWorkouts.size} ACTIVES)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }

    if (showSettingsDialog) {
        ManageSportsDialog(
            repository = repository,
            currentSports = enabledSports,
            currentCycleDays = cycleDays,
            onNavigateToTemplates = onNavigateToTemplates,
            onResetCycle = {
                coroutineScope.launch {
                    drawnWorkout = null
                    val nowMs = Clock.System.now().toEpochMilliseconds()
                    val cycleMs = cycleDays.toLong() * 24 * 60 * 60 * 1000
                    availableWorkouts = repository.getAvailableWorkouts(selectedSport, nowMs - cycleMs)
                }
            },
            onDismiss = { showSettingsDialog = false },
            onSave = { updatedSports, updatedDays ->
                onUpdatePreferences(updatedSports, updatedDays)
                showSettingsDialog = false
            }
        )
    }
}

@Composable
fun WorkoutResultBriefCard(
    workout: WorkoutEntity,
    onStart: () -> Unit
) {
    val exercises = remember(workout.detailsJson) {
        ExerciseHelper.decode(workout.detailsJson)
    }

    Card(
        shape = ShapeCard,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppBorderBright, ShapeCard)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                        text = "SÉANCE SÉLECTIONNÉE",
                        color = AccentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = workout.name,
                color = TextHigh,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${workout.durationMinutes} MIN ESTIMÉES  •  ${exercises.size} EXERCICES",
                color = TextMedium,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton,
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text(
                    text = "DÉMARRER L'ENTRAÎNEMENT",
                    color = TextHigh,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}