package com.spintraining

import com.spintraining.model.BackupCodec
import com.spintraining.model.BackupFile
import com.spintraining.model.BackupHistory
import com.spintraining.model.BackupWorkout
import com.spintraining.model.ExerciseBlock
import com.spintraining.model.InvalidBackupException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupTest {
    private val valid = BackupFile(
        exportedAt = 1_700_000_000_000,
        workouts = listOf(
            BackupWorkout(1, "Push", "MUSCULATION", "Push", 55, listOf(ExerciseBlock(phase = "Principal", title = "Développé couché", restSeconds = 90)))
        ),
        history = listOf(BackupHistory(1, 1, 1_700_000_000_000, "Push", "MUSCULATION", "Push", 3300, 8, "Bonne séance")),
        settings = mapOf("enabled_sports" to "MUSCULATION", "cycle_days" to "7", "categories_MUSCULATION" to "Push|Pull")
    )

    @Test
    fun roundTrip() {
        assertEquals(valid, BackupCodec.decode(BackupCodec.encode(valid)))
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val text = BackupCodec.encode(valid).replaceFirst("{", "{\"futureField\": 42,")
        assertEquals(valid, BackupCodec.decode(text))
    }

    @Test
    fun rejectsGarbageAndForeignJson() {
        assertFailsWith<InvalidBackupException> { BackupCodec.decode("not json") }
        assertFailsWith<InvalidBackupException> { BackupCodec.decode("{\"hello\": 1}") }
        assertFailsWith<InvalidBackupException> { BackupCodec.decode(BackupCodec.encode(valid.copy(format = "other-app"))) }
    }

    @Test
    fun rejectsNewerVersion() {
        assertFailsWith<InvalidBackupException> { BackupCodec.decode(BackupCodec.encode(valid.copy(version = BackupCodec.VERSION + 1))) }
    }

    @Test
    fun rejectsOutOfRangeValues() {
        val bad = listOf(
            valid.copy(workouts = valid.workouts.map { it.copy(sportType = "CURLING") }),
            valid.copy(workouts = valid.workouts + valid.workouts),
            valid.copy(workouts = valid.workouts.map { it.copy(name = " ") }),
            valid.copy(history = valid.history.map { it.copy(rpe = 11) }),
            valid.copy(history = valid.history.map { it.copy(durationSeconds = -1) }),
            valid.copy(settings = mapOf("active_workout_id" to "1")),
            valid.copy(settings = mapOf("onboarding_completed" to "true"))
        )
        bad.forEach { assertFailsWith<InvalidBackupException> { BackupCodec.decode(BackupCodec.encode(it)) } }
    }

    @Test
    fun onlyPreferencesAreExported() {
        assertTrue(BackupCodec.isExportedSetting("exercise_cats_NATATION"))
        assertFalse(BackupCodec.isExportedSetting("active_workout_progress"))
        assertFalse(BackupCodec.isExportedSetting("categories_CURLING"))
    }
}
