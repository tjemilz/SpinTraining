package com.spintraining.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.spintraining.model.SportType

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val sportType: SportType,
    val category: String = "Général",
    val durationMinutes: Int,
    val detailsJson: String = ""
)

/**
 * One completed session. Name, sport and category are copied at completion time so the
 * history survives edits or deletion of the workout.
 */
@Entity(tableName = "workout_history")
data class WorkoutHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val workoutId: Long,
    val completedAt: Long,
    @ColumnInfo(defaultValue = "''")
    val workoutName: String = "",
    val sportType: SportType? = null,
    @ColumnInfo(defaultValue = "''")
    val category: String = "",
    val durationSeconds: Int? = null,
    val rpe: Int? = null,
    @ColumnInfo(defaultValue = "''")
    val note: String = ""
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey
    val key: String,
    val value: String
)
