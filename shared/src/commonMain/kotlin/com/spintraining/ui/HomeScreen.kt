package com.spintraining.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
    val sportsList = remember(enabledSports) { enabledSports.toList() }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { sportsList.size }
    )

    val currentSport = sportsList.getOrElse(pagerState.currentPage) { SportType.MUSCULATION }

    var drawnWorkout by remember { mutableStateOf<WorkoutEntity?>(null) }
    var isSpinning by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    var availableWorkouts by remember { mutableStateOf<List<WorkoutEntity>>(emptyList()) }

    // Rechargement des séances disponibles quand la page active change
    LaunchedEffect(pagerState.currentPage, drawnWorkout, cycleDays, sportsList) {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val cycleMs = cycleDays.toLong() * 24 * 60 * 60 * 1000
        availableWorkouts = repository.getAvailableWorkouts(currentSport, nowMs - cycleMs)
    }

    // Réinitialise la séance tirée si l'utilisateur change de page en swipant
    LaunchedEffect(pagerState.currentPage) {
        drawnWorkout = null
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

            // Sélecteur synchronisé avec le Pager
            SportSelector(
                availableSports = sportsList,
                selectedSport = currentSport,
                onSportSelected = { sport ->
                    if (!isSpinning) {
                        val index = sportsList.indexOf(sport)
                        if (index >= 0) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        }
                    }
                }
            )
        }

        // --- CENTRE : PAGER SWIPEABLE ---
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isSpinning,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIndex ->
            val pageSport = sportsList[pageIndex]

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                SpinWheel(
                    items = availableWorkouts,
                    isSpinning = isSpinning && pageIndex == pagerState.currentPage,
                    onSpinFinished = { winner ->
                        drawnWorkout = winner
                        isSpinning = false
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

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
                        .fillMaxWidth(0.68f),
                    shape = ShapeButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentPrimary,
                        disabledContainerColor = AppSurface
                    )
                ) {
                    Text(
                        text = if (isSpinning) "CALIBRAGE EN COURS..." else "LANCER (${pageSport.tag})",
                        color = if (availableWorkouts.isNotEmpty()) TextHigh else TextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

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
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            letterSpacing = 0.3.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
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
        }

        // --- BAS : GESTION DES SÉANCES ---
        OutlinedButton(
            onClick = onNavigateToWorkouts,
            enabled = !isSpinning,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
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
                    availableWorkouts = repository.getAvailableWorkouts(currentSport, nowMs - cycleMs)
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
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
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

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = workout.name,
                color = TextHigh,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${workout.durationMinutes} MIN ESTIMÉES  •  ${exercises.size} EXERCICES",
                color = TextMedium,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = "DÉMARRER L'ENTRAÎNEMENT",
                    color = TextHigh,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}