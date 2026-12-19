package com.spintraining.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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
    suspend fun recordCompletion(history: WorkoutHistoryEntity): Long

    @Query("SELECT * FROM workout_history ORDER BY completedAt DESC")
    fun observeHistory(): Flow<List<WorkoutHistoryEntity>>

    @Query("SELECT * FROM workout_history WHERE id = :id")
    suspend fun getHistoryEntry(id: Long): WorkoutHistoryEntity?

    @Query("UPDATE workout_history SET rpe = :rpe, note = :note WHERE id = :id")
    suspend fun updateFeedback(id: Long, rpe: Int?, note: String)

    @Query("DELETE FROM workout_history WHERE id = :id")
    suspend fun deleteHistoryEntry(id: Long)

    @Query("DELETE FROM workout_history")
    suspend fun clearWorkoutHistory()

    // --- Sauvegarde ---
    @Query("SELECT * FROM workouts")
    suspend fun getAllWorkouts(): List<WorkoutEntity>

    @Query("SELECT * FROM workout_history ORDER BY completedAt ASC")
    suspend fun getAllHistory(): List<WorkoutHistoryEntity>

    @Query("SELECT * FROM app_settings")
    suspend fun getAllSettings(): List<AppSettingEntity>

    @Query("DELETE FROM workouts")
    suspend fun deleteAllWorkouts()

    @Query("DELETE FROM app_settings")
    suspend fun deleteAllSettings()

    @Insert
    suspend fun insertWorkouts(workouts: List<WorkoutEntity>)

    @Insert
    suspend fun insertHistory(history: List<WorkoutHistoryEntity>)

    @Insert
    suspend fun insertSettings(settings: List<AppSettingEntity>)

    /** All-or-nothing: a failure while inserting rolls back the deletions. */
    @Transaction
    suspend fun replaceAllData(
        workouts: List<WorkoutEntity>,
        history: List<WorkoutHistoryEntity>,
        settings: List<AppSettingEntity>
    ) {
        deleteAllWorkouts()
        clearWorkoutHistory()
        deleteAllSettings()
        insertWorkouts(workouts)
        insertHistory(history)
        insertSettings(settings)
    }

    // --- Paramètres persistants ---
    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSetting(setting: AppSettingEntity)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    suspend fun deleteSetting(key: String)
}