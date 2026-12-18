package com.spintraining.data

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

@Entity(tableName = "workout_history")
data class WorkoutHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val workoutId: Long,
    val completedAt: Long
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey
    val key: String,
    val value: String
)
