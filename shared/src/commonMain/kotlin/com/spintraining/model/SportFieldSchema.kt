package com.spintraining.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class FieldDefinition(
    val id: String,
    val label: String,          // Ex: "Temps visé"
    val unit: String = "",      // Ex: "min"
    val defaultValue: String = ""
)

@Serializable
data class SportSchema(
    val sportType: SportType,
    val fieldDefinitions: List<FieldDefinition>
)

object SportFieldSchemaHelper {
    private val json = Json { ignoreUnknownKeys = true }

    fun getDefaultSchema(sportType: SportType): List<FieldDefinition> {
        return when (sportType) {
            SportType.MUSCULATION -> listOf(
                FieldDefinition(id = "sets", label = "Séries", defaultValue = "4"),
                FieldDefinition(id = "reps", label = "Répétitions", defaultValue = "10"),
                FieldDefinition(id = "weight", label = "Poids", unit = "kg", defaultValue = "80")
            )
            SportType.NATATION -> listOf(
                FieldDefinition(id = "distance", label = "Distance", unit = "m", defaultValue = "100"),
                FieldDefinition(id = "target_time", label = "Temps visé", unit = "min", defaultValue = "01:20"),
                FieldDefinition(id = "gear", label = "Matériel", defaultValue = "Plaquettes")
            )
            SportType.COURSE -> listOf(
                FieldDefinition(id = "distance", label = "Distance", unit = "m", defaultValue = "5000"),
                FieldDefinition(id = "pace", label = "Allure", unit = "/km", defaultValue = "04:45"),
                FieldDefinition(id = "elevation", label = "Dénivelé", unit = "m", defaultValue = "50")
            )
            SportType.AUTRE -> listOf(
                FieldDefinition(id = "sets", label = "Séries", defaultValue = "4"),
                FieldDefinition(id = "reps", label = "Reps / Temps", defaultValue = "15")
            )
        }
    }

    fun encode(fields: List<FieldDefinition>): String = json.encodeToString(fields)

    fun decode(jsonString: String, sportType: SportType): List<FieldDefinition> {
        if (jsonString.isBlank()) return getDefaultSchema(sportType)
        return try {
            json.decodeFromString(jsonString)
        } catch (_: Exception) {
            getDefaultSchema(sportType)
        }
    }
}