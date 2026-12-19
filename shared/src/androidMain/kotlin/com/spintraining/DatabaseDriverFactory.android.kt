@file:JvmName("AndroidDatabaseFactory")
package com.spintraining.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

fun createWorkoutRepository(context: Context): WorkoutRepository {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("spintraining.db")

    val database = Room.databaseBuilder<AppDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
        .addMigrations(*ALL_MIGRATIONS)
        // Only a downgrade (older APK over newer data) may drop tables; upgrades must migrate.
        .fallbackToDestructiveMigrationOnDowngrade(true)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    return WorkoutRepository(database.workoutDao())
}