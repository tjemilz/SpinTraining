package com.spintraining.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ExerciseBlock(
    val id: String = "",
    val phase: String = "Série", // Catégorie / Phase dynamique (ex: Échauffement, Série, Jambes, Pyramide...)
    val title: String,
    val details: String = "",
    val restSeconds: Int? = null
)

object ExerciseHelper {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun encode(exercises: List<ExerciseBlock>): String {
        return json.encodeToString(exercises)
    }

    fun decode(jsonString: String): List<ExerciseBlock> {
        if (jsonString.isBlank()) return emptyList()
        return try {
            json.decodeFromString(jsonString)
        } catch (_: Exception) {
            emptyList()
        }
    }
}