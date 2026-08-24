package com.spintraining.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ExerciseField(
    val label: String,      // Ex: "Distance", "Temps visé", "Poids", "Séries", "Allure"
    val value: String,      // Ex: "100", "01:15", "80", "4", "04:30"
    val unit: String = ""   // Ex: "m", "min", "kg", "/km"
) {
    val displayFormatted: String
        get() = if (unit.isNotBlank()) "$value $unit" else value
}

@Serializable
data class Exercise(
    val id: String = "",
    val name: String,
    val fields: List<ExerciseField> = emptyList(),
    val restSeconds: Int = 60
)

object ExerciseHelper {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(exercises: List<Exercise>): String {
        return json.encodeToString(exercises)
    }

    fun decode(jsonString: String): List<Exercise> {
        if (jsonString.isBlank()) return emptyList()
        return try {
            json.decodeFromString(jsonString)
        } catch (_: Exception) {
            emptyList()
        }
    }
}