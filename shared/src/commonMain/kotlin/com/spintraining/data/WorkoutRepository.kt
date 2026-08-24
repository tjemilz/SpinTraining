package com.spintraining.data

import com.spintraining.model.ExerciseBlock
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.SportType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock

class WorkoutRepository(private val dao: WorkoutDao) {

    fun getWorkoutsBySport(sport: SportType): Flow<List<WorkoutEntity>> {
        return dao.getWorkoutsBySport(sport)
    }

    fun getCategoriesBySport(sport: SportType): Flow<List<String>> {
        return dao.getCategoriesBySport(sport)
    }

    suspend fun getAvailableWorkouts(sport: SportType, category: String?, minTimestamp: Long): List<WorkoutEntity> {
        return if (category == null || category == "TOUT") {
            dao.getAvailableWorkoutsForSpin(sport, minTimestamp)
        } else {
            dao.getAvailableWorkoutsForSpinWithCategory(sport, category, minTimestamp)
        }
    }

    suspend fun saveWorkout(
        id: Long = 0,
        name: String,
        sportType: SportType,
        category: String,
        durationMinutes: Int,
        exercises: List<ExerciseBlock>
    ) {
        val entity = WorkoutEntity(
            id = id,
            name = name,
            sportType = sportType,
            category = category.ifBlank { "Général" },
            durationMinutes = durationMinutes,
            detailsJson = ExerciseHelper.encode(exercises)
        )
        dao.insertWorkout(entity)
    }

    suspend fun deleteWorkout(workout: WorkoutEntity) {
        dao.deleteWorkout(workout)
    }

    suspend fun completeWorkout(workoutId: Long) {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        dao.recordCompletion(WorkoutHistoryEntity(workoutId = workoutId, completedAt = nowMs))
        clearActiveWorkout()
    }

    suspend fun resetCycle() {
        dao.clearWorkoutHistory()
        clearActiveWorkout()
    }

    // --- Session Recovery ---
    suspend fun startActiveWorkout(workoutId: Long) {
        dao.saveSetting(AppSettingEntity("active_workout_id", workoutId.toString()))
    }

    suspend fun clearActiveWorkout() {
        dao.deleteSetting("active_workout_id")
    }

    suspend fun getActiveWorkout(): WorkoutEntity? {
        val rawId = dao.getSetting("active_workout_id") ?: return null
        val id = rawId.toLongOrNull() ?: return null
        return dao.getWorkoutById(id)
    }

    // --- Préférences ---
    suspend fun isOnboardingCompleted(): Boolean {
        return dao.getSetting("onboarding_completed") == "true"
    }

    suspend fun getSavedSports(): Set<SportType> {
        val raw = dao.getSetting("enabled_sports") ?: return setOf(SportType.MUSCULATION)
        return raw.split(",")
            .mapNotNull { name ->
                try { SportType.valueOf(name) } catch (_: Exception) { null }
            }
            .toSet()
            .ifEmpty { setOf(SportType.MUSCULATION) }
    }

    suspend fun getSavedCycleDays(): Int {
        return dao.getSetting("cycle_days")?.toIntOrNull() ?: 7
    }

    suspend fun saveUserPreferences(sports: Set<SportType>, cycleDays: Int) {
        dao.saveSetting(AppSettingEntity("onboarding_completed", "true"))
        dao.saveSetting(AppSettingEntity("enabled_sports", sports.joinToString(",") { it.name }))
        dao.saveSetting(AppSettingEntity("cycle_days", cycleDays.toString()))
    }

    // --- 1. Catégories de Séances ---
    fun getDefaultCategoriesForSport(sport: SportType): List<String> {
        return when (sport) {
            SportType.NATATION -> listOf("Vitesse", "Endurance", "Technique", "4 Nages", "Récup")
            SportType.MUSCULATION -> listOf("Push", "Pull", "Legs", "Upper", "Full Body")
            SportType.COURSE -> listOf("Fractionné / VMA", "Sortie Longue", "Seuil", "Footing Récup")
            SportType.AUTRE -> listOf("WOD", "Circuit", "HIIT", "Cardio")
        }
    }

    suspend fun getCustomCategories(sport: SportType): List<String> {
        val raw = dao.getSetting("categories_${sport.name}")
        if (raw.isNullOrBlank()) {
            return getDefaultCategoriesForSport(sport)
        }
        return raw.split("|").filter { it.isNotBlank() }
    }

    suspend fun saveCustomCategories(sport: SportType, categories: List<String>) {
        val value = categories.joinToString("|")
        dao.saveSetting(AppSettingEntity("categories_${sport.name}", value))
    }

    // --- 2. Catégories d'Exercices ---
    fun getDefaultExerciseCategoriesForSport(sport: SportType): List<String> {
        return when (sport) {
            SportType.NATATION -> listOf("Échauffement", "Série", "Jambes", "Technique", "Pyramide", "Sprint", "Récupération")
            SportType.MUSCULATION -> listOf("Échauffement", "Principal", "Série", "Accessoire", "Superset", "Finisher", "Étirements")
            SportType.COURSE -> listOf("Échauffement", "Fractionné", "Allure", "Côtes", "Ligne droite", "Retour au calme")
            SportType.AUTRE -> listOf("Échauffement", "Corps de séance", "Série", "Circuit", "HIIT", "Récupération")
        }
    }

    suspend fun getCustomExerciseCategories(sport: SportType): List<String> {
        val raw = dao.getSetting("exercise_cats_${sport.name}")
        if (raw.isNullOrBlank()) {
            return getDefaultExerciseCategoriesForSport(sport)
        }
        return raw.split("|").filter { it.isNotBlank() }
    }

    suspend fun saveCustomExerciseCategories(sport: SportType, categories: List<String>) {
        val value = categories.joinToString("|")
        dao.saveSetting(AppSettingEntity("exercise_cats_${sport.name}", value))
    }

    // --- Données initiales d'exemple ---
    suspend fun seedSampleDataIfEmpty() {
        if (dao.getSetting("initial_seed_v4_done") == "true") return
        if (dao.getWorkoutCount() > 0) {
            dao.saveSetting(AppSettingEntity("initial_seed_v4_done", "true"))
            return
        }

        val swimBlocks = ExerciseHelper.encode(
            listOf(
                ExerciseBlock(
                    phase = "Échauffement",
                    title = "Échauffement 400m 4 Nages",
                    details = "100 NL, 100 dos, 100 brasse, 100 4N",
                    restSeconds = 60
                ),
                ExerciseBlock(
                    phase = "Série",
                    title = "1ère série : 4x100m Crawl",
                    details = "1 souple, 2 allures (1'45 et 1'30), 1 progressif",
                    restSeconds = 30
                ),
                ExerciseBlock(
                    phase = "Jambes",
                    title = "2ème série : 300m Jambes",
                    details = "2 tours de : 100m souple + 50m rapide",
                    restSeconds = 45
                ),
                ExerciseBlock(
                    phase = "Récupération",
                    title = "Retour au calme 200m",
                    details = "200m souples en nage libre ou brasse"
                )
            )
        )

        val pushBlocks = ExerciseHelper.encode(
            listOf(
                ExerciseBlock(
                    phase = "Échauffement",
                    title = "Échauffement articulaire & Dips",
                    details = "2 séries de 12 légères + coiffe des rotateurs",
                    restSeconds = 45
                ),
                ExerciseBlock(
                    phase = "Principal",
                    title = "Développé couché barre",
                    details = "4 séries de 8 reps @ 80kg (RPE 8)",
                    restSeconds = 90
                ),
                ExerciseBlock(
                    phase = "Série",
                    title = "Développé incliné haltères",
                    details = "3 séries de 10 reps @ 26kg par bras",
                    restSeconds = 75
                ),
                ExerciseBlock(
                    phase = "Finisher",
                    title = "Écartés poulie vis-à-vis",
                    details = "3 séries de 15 reps en contrôle",
                    restSeconds = 45
                )
            )
        )

        val initialList = listOf(
            WorkoutEntity(name = "Vitesse & Technique 1200m", sportType = SportType.NATATION, category = "Vitesse", durationMinutes = 45, detailsJson = swimBlocks),
            WorkoutEntity(name = "Pectoraux & Triceps Force", sportType = SportType.MUSCULATION, category = "Push", durationMinutes = 55, detailsJson = pushBlocks)
        )

        for (item in initialList) {
            dao.insertWorkout(item)
        }

        dao.saveSetting(AppSettingEntity("initial_seed_v4_done", "true"))
    }
}