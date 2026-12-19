package com.spintraining

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.spintraining.data.WorkoutEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.SportType
import com.spintraining.ui.*
import kotlinx.coroutines.launch

enum class AppScreen {
    ONBOARDING,
    HOME,
    WORKOUT_LIST,
    ACTIVE_WORKOUT
}

@Composable
fun App(repository: WorkoutRepository) {
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var currentScreen by remember { mutableStateOf(AppScreen.ONBOARDING) }
    var userSports by remember { mutableStateOf(setOf(SportType.MUSCULATION)) }
    var configuredCycleDays by remember { mutableStateOf(7) }
    var activeWorkout by remember { mutableStateOf<WorkoutEntity?>(null) }
    // Incrémenté après un import de sauvegarde pour recréer l'accueil avec les nouvelles données.
    var dataVersion by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        repository.seedSampleDataIfEmpty()

        val isCompleted = repository.isOnboardingCompleted()
        if (isCompleted) {
            userSports = repository.getSavedSports()
            configuredCycleDays = repository.getSavedCycleDays()

            val ongoingWorkout = repository.getActiveWorkout()
            if (ongoingWorkout != null) {
                activeWorkout = ongoingWorkout
                currentScreen = AppScreen.ACTIVE_WORKOUT
            } else {
                currentScreen = AppScreen.HOME
            }
        } else {
            currentScreen = AppScreen.ONBOARDING
        }
        isLoading = false
    }

    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = AccentPrimary)
        }
    } else {
        when (currentScreen) {
            AppScreen.ONBOARDING -> {
                OnboardingScreen(
                    onFinishOnboarding = { sports, cycleDays ->
                        coroutineScope.launch {
                            repository.saveUserPreferences(sports, cycleDays)
                            userSports = sports
                            configuredCycleDays = cycleDays
                            currentScreen = AppScreen.HOME
                        }
                    }
                )
            }
            AppScreen.HOME -> key(dataVersion) {
                HomeScreen(
                    repository = repository,
                    enabledSports = userSports,
                    cycleDays = configuredCycleDays,
                    onStartWorkout = { workout ->
                        activeWorkout = workout
                        currentScreen = AppScreen.ACTIVE_WORKOUT
                    },
                    onUpdatePreferences = { updatedSports, updatedDays ->
                        coroutineScope.launch {
                            repository.saveUserPreferences(updatedSports, updatedDays)
                            userSports = updatedSports
                            configuredCycleDays = updatedDays
                        }
                    },
                    onNavigateToWorkouts = {
                        currentScreen = AppScreen.WORKOUT_LIST
                    },
                    onDataImported = {
                        coroutineScope.launch {
                            userSports = repository.getSavedSports()
                            configuredCycleDays = repository.getSavedCycleDays()
                            dataVersion++
                        }
                    }
                )
            }
            AppScreen.WORKOUT_LIST -> {
                WorkoutListScreen(
                    repository = repository,
                    enabledSports = userSports,
                    onBack = {
                        currentScreen = AppScreen.HOME
                    }
                )
            }
            AppScreen.ACTIVE_WORKOUT -> {
                activeWorkout?.let { workout ->
                    ActiveWorkoutScreen(
                        repository = repository,
                        workout = workout,
                        onCompleteWorkout = {
                            coroutineScope.launch {
                                repository.completeWorkout(workout.id)
                                activeWorkout = null
                                currentScreen = AppScreen.HOME
                            }
                        },
                        onCancelWorkout = {
                            coroutineScope.launch {
                                repository.clearActiveWorkout()
                                activeWorkout = null
                                currentScreen = AppScreen.HOME
                            }
                        }
                    )
                }
            }
        }
    }
}