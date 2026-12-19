package com.spintraining

import com.spintraining.model.BackupCodec
import com.spintraining.model.BackupFile
import com.spintraining.model.BackupHistory
import com.spintraining.model.BackupWorkout
import com.spintraining.model.ExerciseBlock
import com.spintraining.model.InputSanitizer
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
            valid.copy(settings = mapOf("onboarding_completed" to "true")),
            valid.copy(settings = mapOf("cycle_days" to "0")),
            valid.copy(settings = mapOf("cycle_days" to "abc")),
            valid.copy(settings = mapOf("enabled_sports" to "MUSCULATION,CURLING")),
            valid.copy(settings = mapOf("categories_NATATION" to List(51) { "c$it" }.joinToString("|"))),
            valid.copy(workouts = valid.workouts.map { w -> w.copy(exercises = listOf(ExerciseBlock(title = "x".repeat(2_001)))) }),
            valid.copy(workouts = valid.workouts.map { w -> w.copy(exercises = listOf(ExerciseBlock(title = "x", restSeconds = -30))) })
        )
        bad.forEach { assertFailsWith<InvalidBackupException> { BackupCodec.decode(BackupCodec.encode(it)) } }
    }

    @Test
    fun onlyPreferencesAreExported() {
        assertTrue(BackupCodec.isExportedSetting("exercise_cats_NATATION"))
        assertFalse(BackupCodec.isExportedSetting("active_workout_progress"))
        assertFalse(BackupCodec.isExportedSetting("categories_CURLING"))
    }

    @Test
    fun importedTextIsSanitized() {
        val dirty = valid.copy(
            workouts = valid.workouts.map {
                it.copy(
                    name = "Push\u202E gnp.exe" + "x".repeat(500),
                    category = "Push|Pull",
                    exercises = listOf(ExerciseBlock(phase = "Prin:cipal", title = "Dips\u0000", restSeconds = 20_000))
                )
            },
            history = valid.history.map { it.copy(note = "a\r\nb\u0007") },
            settings = mapOf("categories_MUSCULATION" to "Push|Push| |Pull")
        )
        val clean = BackupCodec.decode(BackupCodec.encode(dirty))
        val w = clean.workouts.single()
        assertEquals(InputSanitizer.MAX_NAME, w.name.length)
        assertFalse(w.name.contains('\u202E'))
        assertEquals("PushPull", w.category)
        assertEquals(ExerciseBlock(phase = "Principal", title = "Dips", restSeconds = InputSanitizer.MAX_REST_SECONDS), w.exercises.single())
        assertEquals("a\nb", clean.history.single().note)
        assertEquals("Push|Pull", clean.settings["categories_MUSCULATION"])
    }
}
