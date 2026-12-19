package com.spintraining.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
data class BackupWorkout(
    val id: Long,
    val name: String,
    val sportType: String,
    val category: String,
    val durationMinutes: Int,
    val exercises: List<ExerciseBlock> = emptyList()
)

@Serializable
data class BackupHistory(
    val id: Long,
    val workoutId: Long,
    val completedAt: Long,
    val workoutName: String = "",
    val sportType: String? = null,
    val category: String = "",
    val durationSeconds: Int? = null,
    val rpe: Int? = null,
    val note: String = ""
)

@Serializable
data class BackupFile(
    val format: String = BackupCodec.FORMAT,
    val version: Int = BackupCodec.VERSION,
    val exportedAt: Long,
    val workouts: List<BackupWorkout>,
    val history: List<BackupHistory>,
    val settings: Map<String, String>
)

class InvalidBackupException(message: String) : Exception(message)

object BackupCodec {
    const val FORMAT = "spintraining-backup"
    const val VERSION = 1
    const val MAX_FILE_BYTES = 5 * 1024 * 1024

    private const val MAX_WORKOUTS = 5_000
    private const val MAX_HISTORY = 100_000
    private const val MAX_TEXT = 2_000

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val sportNames = SportType.entries.map { it.name }.toSet()

    /** Only user preferences travel in a backup; session state (active_*) and internal flags do not. */
    fun isExportedSetting(key: String): Boolean =
        key == "enabled_sports" ||
            key == "cycle_days" ||
            sportNames.any { key == "categories_$it" || key == "exercise_cats_$it" }

    fun encode(backup: BackupFile): String = json.encodeToString(BackupFile.serializer(), backup)

    /** Parses and fully validates; throws [InvalidBackupException] with a user-facing message. */
    fun decode(text: String): BackupFile {
        val backup = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: SerializationException) {
            throw InvalidBackupException("Ce fichier n'est pas une sauvegarde SpinTraining valide.")
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException("Ce fichier n'est pas une sauvegarde SpinTraining valide.")
        }
        validate(backup)
        return backup
    }

    private fun validate(b: BackupFile) {
        fun fail(reason: String): Nothing = throw InvalidBackupException("Sauvegarde invalide : $reason.")

        if (b.format != FORMAT) fail("format inconnu")
        if (b.version > VERSION) fail("créée par une version plus récente de l'application")
        if (b.workouts.size > MAX_WORKOUTS || b.history.size > MAX_HISTORY) fail("trop de données")
        if (b.workouts.map { it.id }.toSet().size != b.workouts.size) fail("séances en double")
        if (b.history.map { it.id }.toSet().size != b.history.size) fail("historique en double")

        b.workouts.forEach { w ->
            if (w.id <= 0) fail("identifiant de séance incorrect")
            if (w.name.isBlank() || w.name.length > MAX_TEXT) fail("nom de séance incorrect")
            if (w.sportType !in sportNames) fail("discipline inconnue « ${w.sportType.take(30)} »")
            if (w.durationMinutes !in 0..600) fail("durée de séance incorrecte")
            if (w.category.length > MAX_TEXT || w.exercises.size > WorkoutTextParser.MAX_BLOCKS) fail("séance « ${w.name.take(30)} » trop longue")
        }
        b.history.forEach { h ->
            if (h.id <= 0 || h.completedAt < 0) fail("entrée d'historique incorrecte")
            if (h.sportType != null && h.sportType !in sportNames) fail("discipline inconnue dans l'historique")
            if (h.rpe != null && h.rpe !in 1..10) fail("ressenti hors de l'échelle 1 à 10")
            if (h.durationSeconds != null && h.durationSeconds < 0) fail("durée négative dans l'historique")
            if (h.note.length > MAX_TEXT || h.workoutName.length > MAX_TEXT) fail("texte trop long dans l'historique")
        }
        b.settings.forEach { (key, value) ->
            if (!isExportedSetting(key)) fail("réglage inconnu « ${key.take(30)} »")
            if (value.length > MAX_TEXT) fail("réglage trop long")
        }
    }
}
