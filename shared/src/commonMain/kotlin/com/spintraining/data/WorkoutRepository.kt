package com.spintraining.data

import com.spintraining.model.BackupCodec
import com.spintraining.model.BackupFile
import com.spintraining.model.BackupHistory
import com.spintraining.model.BackupWorkout
import com.spintraining.model.ExerciseBlock
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.InputSanitizer
import com.spintraining.model.SportType
import com.spintraining.model.WorkoutTextParser
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock

data class RestTimer(val endsAtMs: Long, val totalSeconds: Int)

class WorkoutRepository(private val dao: WorkoutDao) {

    private companion object {
        const val KEY_ACTIVE_WORKOUT = "active_workout_id"
        const val KEY_ACTIVE_PROGRESS = "active_workout_progress"
        const val KEY_ACTIVE_REST = "active_workout_rest"
        const val KEY_ACTIVE_STARTED = "active_workout_started"
        const val SEED_FLAG = "initial_seed_v4_done"
    }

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
            name = InputSanitizer.clean(name, InputSanitizer.MAX_NAME),
            sportType = sportType,
            category = InputSanitizer.cleanLabel(category).ifBlank { "Général" },
            durationMinutes = durationMinutes.coerceIn(0, 600),
            detailsJson = ExerciseHelper.encode(
                exercises.map(InputSanitizer::cleanBlock).filter { it.title.isNotBlank() }.take(WorkoutTextParser.MAX_BLOCKS)
            )
        )
        dao.insertWorkout(entity)
    }

    suspend fun deleteWorkout(workout: WorkoutEntity) {
        dao.deleteWorkout(workout)
    }

    /** Records the session and returns its history id. */
    suspend fun completeWorkout(workoutId: Long): Long {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val workout = dao.getWorkoutById(workoutId)
        val startedAt = readScoped(KEY_ACTIVE_STARTED, workoutId)?.toLongOrNull()
        val historyId = dao.recordCompletion(
            WorkoutHistoryEntity(
                workoutId = workoutId,
                completedAt = nowMs,
                workoutName = workout?.name ?: "",
                sportType = workout?.sportType,
                category = workout?.category ?: "",
                durationSeconds = startedAt?.let { ((nowMs - it) / 1000).toInt().coerceAtLeast(0) }
            )
        )
        clearActiveWorkout()
        return historyId
    }

    // --- Historique ---
    fun observeHistory(): Flow<List<WorkoutHistoryEntity>> = dao.observeHistory()

    suspend fun getHistoryEntry(id: Long): WorkoutHistoryEntity? = dao.getHistoryEntry(id)

    suspend fun updateHistoryFeedback(id: Long, rpe: Int?, note: String) {
        dao.updateFeedback(id, rpe?.coerceIn(1, 10), InputSanitizer.clean(note, InputSanitizer.MAX_NOTE, allowNewlines = true))
    }

    suspend fun deleteHistoryEntry(id: Long) = dao.deleteHistoryEntry(id)

    suspend fun resetCycle() {
        dao.clearWorkoutHistory()
        clearActiveWorkout()
    }

    // --- Session Recovery ---
    // Progress and rest are prefixed with the workout id so stale values from another session are ignored.
    suspend fun startActiveWorkout(workoutId: Long) {
        dao.deleteSetting(KEY_ACTIVE_PROGRESS)
        dao.deleteSetting(KEY_ACTIVE_REST)
        dao.saveSetting(AppSettingEntity(KEY_ACTIVE_STARTED, "$workoutId|${Clock.System.now().toEpochMilliseconds()}"))
        dao.saveSetting(AppSettingEntity(KEY_ACTIVE_WORKOUT, workoutId.toString()))
    }

    suspend fun clearActiveWorkout() {
        dao.deleteSetting(KEY_ACTIVE_WORKOUT)
        dao.deleteSetting(KEY_ACTIVE_PROGRESS)
        dao.deleteSetting(KEY_ACTIVE_REST)
        dao.deleteSetting(KEY_ACTIVE_STARTED)
    }

    suspend fun getActiveProgress(workoutId: Long): Set<Int> {
        val payload = readScoped(KEY_ACTIVE_PROGRESS, workoutId) ?: return emptySet()
        return payload.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }

    suspend fun saveActiveProgress(workoutId: Long, completedBlocks: Set<Int>) {
        val payload = completedBlocks.sorted().joinToString(",")
        dao.saveSetting(AppSettingEntity(KEY_ACTIVE_PROGRESS, "$workoutId|$payload"))
    }

    suspend fun getActiveRest(workoutId: Long): RestTimer? {
        val parts = readScoped(KEY_ACTIVE_REST, workoutId)?.split(",") ?: return null
        val endsAt = parts.getOrNull(0)?.toLongOrNull() ?: return null
        val total = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return RestTimer(endsAt, total)
    }

    suspend fun saveActiveRest(workoutId: Long, rest: RestTimer?) {
        if (rest == null) {
            dao.deleteSetting(KEY_ACTIVE_REST)
        } else {
            dao.saveSetting(AppSettingEntity(KEY_ACTIVE_REST, "$workoutId|${rest.endsAtMs},${rest.totalSeconds}"))
        }
    }

    private suspend fun readScoped(key: String, workoutId: Long): String? {
        val raw = dao.getSetting(key) ?: return null
        val id = raw.substringBefore('|', missingDelimiterValue = "")
        return if (id.toLongOrNull() == workoutId) raw.substringAfter('|') else null
    }

    suspend fun getActiveWorkout(): WorkoutEntity? {
        val rawId = dao.getSetting(KEY_ACTIVE_WORKOUT) ?: return null
        val id = rawId.toLongOrNull() ?: return null
        return dao.getWorkoutById(id)
    }

    // --- Sauvegarde ---
    suspend fun exportBackup(): String {
        val backup = BackupFile(
            exportedAt = Clock.System.now().toEpochMilliseconds(),
            workouts = dao.getAllWorkouts().map {
                BackupWorkout(it.id, it.name, it.sportType.name, it.category, it.durationMinutes, ExerciseHelper.decode(it.detailsJson))
            },
            history = dao.getAllHistory().map {
                BackupHistory(it.id, it.workoutId, it.completedAt, it.workoutName, it.sportType?.name, it.category, it.durationSeconds, it.rpe, it.note)
            },
            settings = dao.getAllSettings().filter { BackupCodec.isExportedSetting(it.key) }.associate { it.key to it.value }
        )
        return BackupCodec.encode(backup)
    }

    /** Replaces every workout, history entry and preference. [backup] must come from [BackupCodec.decode]. */
    suspend fun importBackup(backup: BackupFile) {
        val workouts = backup.workouts.map {
            WorkoutEntity(it.id, it.name, SportType.valueOf(it.sportType), it.category.ifBlank { "Général" }, it.durationMinutes, ExerciseHelper.encode(it.exercises))
        }
        val history = backup.history.map {
            WorkoutHistoryEntity(it.id, it.workoutId, it.completedAt, it.workoutName, it.sportType?.let(SportType::valueOf), it.category, it.durationSeconds, it.rpe, it.note)
        }
        // Onboarding and seed flags are re-set so the app neither re-asks setup nor re-seeds samples.
        val settings = backup.settings.map { (k, v) -> AppSettingEntity(k, v) } + listOf(
            AppSettingEntity("onboarding_completed", "true"),
            AppSettingEntity(SEED_FLAG, "true")
        )
        dao.replaceAllData(workouts, history, settings)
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
    private fun getDefaultCategoriesForSport(sport: SportType): List<String> {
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
        dao.saveSetting(AppSettingEntity("categories_${sport.name}", InputSanitizer.joinLabels(categories)))
    }

    // --- 2. Catégories d'Exercices ---
    private fun getDefaultExerciseCategoriesForSport(sport: SportType): List<String> {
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
        dao.saveSetting(AppSettingEntity("exercise_cats_${sport.name}", InputSanitizer.joinLabels(categories)))
    }

    // --- Données initiales d'exemple ---
    suspend fun seedSampleDataIfEmpty() {
        if (dao.getSetting(SEED_FLAG) == "true") return
        if (dao.getWorkoutCount() > 0) {
            dao.saveSetting(AppSettingEntity(SEED_FLAG, "true"))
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

        dao.saveSetting(AppSettingEntity(SEED_FLAG, "true"))
    }
}