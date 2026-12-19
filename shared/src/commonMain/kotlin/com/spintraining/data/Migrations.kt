package com.spintraining.data

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** v5: snapshot of the workout + session feedback on each history row. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE workout_history ADD COLUMN workoutName TEXT NOT NULL DEFAULT ''")
        connection.execSQL("ALTER TABLE workout_history ADD COLUMN sportType TEXT")
        connection.execSQL("ALTER TABLE workout_history ADD COLUMN category TEXT NOT NULL DEFAULT ''")
        connection.execSQL("ALTER TABLE workout_history ADD COLUMN durationSeconds INTEGER")
        connection.execSQL("ALTER TABLE workout_history ADD COLUMN rpe INTEGER")
        connection.execSQL("ALTER TABLE workout_history ADD COLUMN note TEXT NOT NULL DEFAULT ''")
        // Rows whose workout was already deleted keep an empty snapshot.
        connection.execSQL(
            """
            UPDATE workout_history SET
                workoutName = COALESCE((SELECT w.name FROM workouts w WHERE w.id = workout_history.workoutId), ''),
                sportType = (SELECT w.sportType FROM workouts w WHERE w.id = workout_history.workoutId),
                category = COALESCE((SELECT w.category FROM workouts w WHERE w.id = workout_history.workoutId), '')
            """.trimIndent()
        )
    }
}

val ALL_MIGRATIONS = arrayOf(MIGRATION_4_5)
