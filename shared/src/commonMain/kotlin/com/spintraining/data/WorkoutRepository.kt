package com.spintraining.data

import com.spintraining.model.Exercise
import com.spintraining.model.ExerciseField
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.FieldDefinition
import com.spintraining.model.SportFieldSchemaHelper
import com.spintraining.model.SportType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock

class WorkoutRepository(private val dao: WorkoutDao) {

    // --- Gestion des séances ---
    fun getWorkoutsBySport(sport: SportType): Flow<List<WorkoutEntity>> {
        return dao.getWorkoutsBySport(sport)
    }

    suspend fun getAvailableWorkouts(sport: SportType, minTimestamp: Long): List<WorkoutEntity> {
        return dao.getAvailableWorkoutsForSpin(sport, minTimestamp)
    }

    suspend fun resetCycle() {
        dao.clearWorkoutHistory()
        clearActiveWorkout()
    }

    suspend fun saveWorkout(
        id: Long = 0,
        name: String,
        sportType: SportType,
        durationMinutes: Int,
        exercises: List<Exercise>
    ) {
        val entity = WorkoutEntity(
            id = id,
            name = name,
            sportType = sportType,
            durationMinutes = durationMinutes,
            detailsJson = ExerciseHelper.encode(exercises)
        )
        dao.insertWorkout(entity)
    }

    suspend fun addWorkout(
        name: String,
        sportType: SportType,
        durationMinutes: Int,
        exercises: List<Exercise>
    ) = saveWorkout(0, name, sportType, durationMinutes, exercises)

    suspend fun deleteWorkout(workout: WorkoutEntity) {
        dao.deleteWorkout(workout)
    }

    suspend fun spinWorkout(sport: SportType, cycleDays: Int = 7): WorkoutEntity? {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val cycleDurationMs = cycleDays.toLong() * 24 * 60 * 60 * 1000
        val minTimestampThreshold = nowMs - cycleDurationMs

        val availableWorkouts = dao.getAvailableWorkoutsForSpin(sport, minTimestampThreshold)
        return if (availableWorkouts.isNotEmpty()) availableWorkouts.random() else null
    }

    suspend fun completeWorkout(workoutId: Long) {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        dao.recordCompletion(WorkoutHistoryEntity(workoutId = workoutId, completedAt = nowMs))
        clearActiveWorkout()
    }

    // --- Gestion de la séance en cours (Session Recovery) ---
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

    // --- Persistance des réglages & Onboarding ---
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

    // --- Templates d'exercices prédéfinis ---
    fun getTemplatesBySport(sport: SportType): Flow<List<ExerciseTemplateEntity>> {
        return dao.getTemplatesBySport(sport)
    }

    suspend fun saveTemplate(template: ExerciseTemplateEntity) {
        dao.insertTemplate(template)
    }

    suspend fun deleteTemplate(template: ExerciseTemplateEntity) {
        dao.deleteTemplate(template)
    }

    suspend fun seedDefaultTemplatesIfEmpty() {
        if (dao.getSetting("templates_seed_done") == "true") return
        if (dao.getTemplateCount() > 0) {
            dao.saveSetting(AppSettingEntity("templates_seed_done", "true"))
            return
        }

        val defaultTemplates = listOf(
            // GYM
            ExerciseTemplateEntity(name = "Développé couché barre", sportType = SportType.MUSCULATION, defaultSets = 4, defaultReps = 8, defaultWeightKg = 80.0, defaultRestSeconds = 90),
            ExerciseTemplateEntity(name = "Développé incliné haltères", sportType = SportType.MUSCULATION, defaultSets = 3, defaultReps = 10, defaultWeightKg = 24.0, defaultRestSeconds = 75),
            ExerciseTemplateEntity(name = "Squat barre arrière", sportType = SportType.MUSCULATION, defaultSets = 4, defaultReps = 6, defaultWeightKg = 100.0, defaultRestSeconds = 120),
            ExerciseTemplateEntity(name = "Tractions pronation", sportType = SportType.MUSCULATION, defaultSets = 4, defaultReps = 8, defaultWeightKg = 0.0, defaultRestSeconds = 90),
            ExerciseTemplateEntity(name = "Dips lestés", sportType = SportType.MUSCULATION, defaultSets = 3, defaultReps = 10, defaultWeightKg = 10.0, defaultRestSeconds = 60),
            // SWIM
            ExerciseTemplateEntity(name = "100m Crawl régulier", sportType = SportType.NATATION, defaultSets = 5, defaultDistanceMeters = 100, defaultRestSeconds = 30),
            ExerciseTemplateEntity(name = "50m Sprint max", sportType = SportType.NATATION, defaultSets = 4, defaultDistanceMeters = 50, defaultRestSeconds = 45),
            ExerciseTemplateEntity(name = "Échauffement 4 nages", sportType = SportType.NATATION, defaultSets = 1, defaultDistanceMeters = 400, defaultRestSeconds = 60),
            // RUN
            ExerciseTemplateEntity(name = "Fractionné 30s/30s", sportType = SportType.COURSE, defaultSets = 10, defaultRestSeconds = 30),
            ExerciseTemplateEntity(name = "Bloc allure 10km (1000m)", sportType = SportType.COURSE, defaultSets = 4, defaultDistanceMeters = 1000, defaultRestSeconds = 90),
            ExerciseTemplateEntity(name = "Footing continu récupération", sportType = SportType.COURSE, defaultSets = 1, defaultDistanceMeters = 5000, defaultRestSeconds = 0),
            // WOD
            ExerciseTemplateEntity(name = "Burpees", sportType = SportType.AUTRE, defaultSets = 4, defaultReps = 15, defaultRestSeconds = 45),
            ExerciseTemplateEntity(name = "Kettlebell Swing", sportType = SportType.AUTRE, defaultSets = 4, defaultReps = 20, defaultWeightKg = 20.0, defaultRestSeconds = 45)
        )

        for (tpl in defaultTemplates) {
            dao.insertTemplate(tpl)
        }

        dao.saveSetting(AppSettingEntity("templates_seed_done", "true"))
    }

    // --- Gestion du schéma de champs configuré par l'utilisateur ---
    suspend fun getSportFieldSchema(sport: SportType): List<FieldDefinition> {
        val rawJson = dao.getSetting("schema_${sport.name}") ?: return SportFieldSchemaHelper.getDefaultSchema(sport)
        return SportFieldSchemaHelper.decode(rawJson, sport)
    }

    suspend fun saveSportFieldSchema(sport: SportType, fields: List<FieldDefinition>) {
        val json = SportFieldSchemaHelper.encode(fields)
        dao.saveSetting(AppSettingEntity("schema_${sport.name}", json))
    }

    // --- Données initiales (format dynamique) ---
    suspend fun seedSampleDataIfEmpty() {
        if (dao.getSetting("initial_seed_done") == "true") return
        if (dao.getWorkoutCount() > 0) {
            dao.saveSetting(AppSettingEntity("initial_seed_done", "true"))
            return
        }

        val gymExercises = ExerciseHelper.encode(
            listOf(
                Exercise(
                    name = "Développé couché barre",
                    fields = listOf(
                        ExerciseField("Séries", "4"),
                        ExerciseField("Répétitions", "8"),
                        ExerciseField("Poids", "80", "kg")
                    ),
                    restSeconds = 90
                ),
                Exercise(
                    name = "Dips lestés",
                    fields = listOf(
                        ExerciseField("Séries", "3"),
                        ExerciseField("Répétitions", "10"),
                        ExerciseField("Poids", "10", "kg")
                    ),
                    restSeconds = 60
                )
            )
        )

        val swimExercises = ExerciseHelper.encode(
            listOf(
                Exercise(
                    name = "Séries 100m Crawl allure 1000m",
                    fields = listOf(
                        ExerciseField("Distance", "100", "m"),
                        ExerciseField("Temps visé", "01:20", "min"),
                        ExerciseField("Matériel", "Plaquettes")
                    ),
                    restSeconds = 30
                ),
                Exercise(
                    name = "Sprint 50m Crawl max",
                    fields = listOf(
                        ExerciseField("Distance", "50", "m"),
                        ExerciseField("Temps visé", "00:32", "min"),
                        ExerciseField("Matériel", "Palmes")
                    ),
                    restSeconds = 45
                )
            )
        )

        val initialList = listOf(
            WorkoutEntity(name = "Pectoraux & Triceps Force", sportType = SportType.MUSCULATION, durationMinutes = 50, detailsJson = gymExercises),
            WorkoutEntity(name = "Vitesse & Cadence Crawl", sportType = SportType.NATATION, durationMinutes = 45, detailsJson = swimExercises)
        )

        for (item in initialList) {
            dao.insertWorkout(item)
        }

        dao.saveSetting(AppSettingEntity("initial_seed_done", "true"))
    }
}