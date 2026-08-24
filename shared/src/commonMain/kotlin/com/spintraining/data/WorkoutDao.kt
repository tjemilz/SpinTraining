package com.spintraining.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.spintraining.model.SportType
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM workouts WHERE sportType = :sport ORDER BY name ASC")
    fun getWorkoutsBySport(sport: SportType): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun getWorkoutById(id: Long): WorkoutEntity?

    @Query("SELECT COUNT(*) FROM workouts")
    suspend fun getWorkoutCount(): Int

    @Query("DELETE FROM workout_history")
    suspend fun clearWorkoutHistory()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Delete
    suspend fun deleteWorkout(workout: WorkoutEntity)

    @Query("""
        SELECT * FROM workouts 
        WHERE sportType = :sport 
        AND id NOT IN (
            SELECT workoutId FROM workout_history 
            WHERE completedAt >= :minTimestamp
        )
    """)
    suspend fun getAvailableWorkoutsForSpin(
        sport: SportType,
        minTimestamp: Long
    ): List<WorkoutEntity>

    @Insert
    suspend fun recordCompletion(history: WorkoutHistoryEntity)

    // --- Gestion des paramètres persistants ---
    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSetting(setting: AppSettingEntity)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    suspend fun deleteSetting(key: String)

    // --- Gestion des templates d'exercices ---
    @Query("SELECT * FROM exercise_templates WHERE sportType = :sport ORDER BY name ASC")
    fun getTemplatesBySport(sport: SportType): Flow<List<ExerciseTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: ExerciseTemplateEntity): Long

    @Delete
    suspend fun deleteTemplate(template: ExerciseTemplateEntity)

    @Query("SELECT COUNT(*) FROM exercise_templates")
    suspend fun getTemplateCount(): Int
}