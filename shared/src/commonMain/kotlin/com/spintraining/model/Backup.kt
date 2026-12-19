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
    // Validation bounds are looser than the app's input limits: values in between are truncated, not rejected,
    // so backups made before those limits existed still restore.
    private const val MAX_REST_SECONDS = 24 * 3_600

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
        return sanitize(backup)
    }

    /** After validation: brings every text to the limits the app itself enforces on input. */
    private fun sanitize(b: BackupFile): BackupFile = b.copy(
        workouts = b.workouts.map { w ->
            w.copy(
                name = InputSanitizer.clean(w.name, InputSanitizer.MAX_NAME),
                category = InputSanitizer.cleanLabel(w.category),
                exercises = w.exercises.map(InputSanitizer::cleanBlock).filter { it.title.isNotBlank() }
            )
        },
        history = b.history.map { h ->
            h.copy(
                workoutName = InputSanitizer.clean(h.workoutName, InputSanitizer.MAX_NAME),
                category = InputSanitizer.cleanLabel(h.category),
                note = InputSanitizer.clean(h.note, InputSanitizer.MAX_NOTE, allowNewlines = true)
            )
        },
        settings = b.settings.mapValues { (key, value) ->
            if (key.startsWith("categories_") || key.startsWith("exercise_cats_")) InputSanitizer.joinLabels(value.split('|')) else value
        }
    )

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
            w.exercises.forEach { e ->
                if (e.phase.length > MAX_TEXT || e.title.length > MAX_TEXT || e.details.length > MAX_TEXT) fail("bloc trop long dans « ${w.name.take(30)} »")
                if (e.restSeconds != null && e.restSeconds !in 0..MAX_REST_SECONDS) fail("temps de repos incorrect dans « ${w.name.take(30)} »")
            }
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
            when {
                key == "cycle_days" -> if (value.toIntOrNull() !in 1..365) fail("durée de cycle incorrecte")
                key == "enabled_sports" -> {
                    val sports = value.split(',')
                    if (sports.isEmpty() || sports.any { it !in sportNames }) fail("discipline inconnue dans les réglages")
                }
                else -> if (value.split('|').size > InputSanitizer.MAX_LABELS_PER_LIST) fail("trop de catégories")
            }
        }
    }
}
