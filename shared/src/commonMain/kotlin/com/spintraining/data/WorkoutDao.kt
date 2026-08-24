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

    // Récupération des catégories distinctes pour les filtres
    @Query("SELECT DISTINCT category FROM workouts WHERE sportType = :sport ORDER BY category ASC")
    fun getCategoriesBySport(sport: SportType): Flow<List<String>>

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun getWorkoutById(id: Long): WorkoutEntity?

    @Query("SELECT COUNT(*) FROM workouts")
    suspend fun getWorkoutCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Delete
    suspend fun deleteWorkout(workout: WorkoutEntity)

    // Tirage toutes catégories confondues
    @Query("""
        SELECT * FROM workouts 
        WHERE sportType = :sport 
        AND id NOT IN (
            SELECT workoutId FROM workout_history 
            WHERE completedAt >= :minTimestamp
        )
        ORDER BY id DESC
    """)
    suspend fun getAvailableWorkoutsForSpin(
        sport: SportType,
        minTimestamp: Long
    ): List<WorkoutEntity>

    // Tirage filtré par catégorie
    @Query("""
        SELECT * FROM workouts 
        WHERE sportType = :sport 
        AND category = :category
        AND id NOT IN (
            SELECT workoutId FROM workout_history 
            WHERE completedAt >= :minTimestamp
        )
        ORDER BY id DESC
    """)
    suspend fun getAvailableWorkoutsForSpinWithCategory(
        sport: SportType,
        category: String,
        minTimestamp: Long
    ): List<WorkoutEntity>

    // --- Historique & Cycle ---
    @Insert
    suspend fun recordCompletion(history: WorkoutHistoryEntity)

    @Query("DELETE FROM workout_history")
    suspend fun clearWorkoutHistory()

    // --- Paramètres persistants ---
    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSetting(setting: AppSettingEntity)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    suspend fun deleteSetting(key: String)
}