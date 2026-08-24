package com.spintraining.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object SportDetailsHelper {
    private val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "_type" // Modifie le discriminant par sécurité
    }

    fun encode(details: SportDetails): String {
        return json.encodeToString(details)
    }

    fun decode(jsonString: String, sportType: SportType): SportDetails {
        if (jsonString.isBlank()) {
            return when (sportType) {
                SportType.MUSCULATION -> SportDetails.Musculation(bodyPart = "Général")
                SportType.NATATION -> SportDetails.Natation(distanceMeters = 500)
                SportType.COURSE -> SportDetails.Course(runType = "Footing")
                SportType.AUTRE -> SportDetails.Autre()
            }
        }
        return try {
            json.decodeFromString<SportDetails>(jsonString)
        } catch (_: Exception) {
            when (sportType) {
                SportType.MUSCULATION -> SportDetails.Musculation(bodyPart = "Général")
                SportType.NATATION -> SportDetails.Natation(distanceMeters = 500)
                SportType.COURSE -> SportDetails.Course(runType = "Footing")
                SportType.AUTRE -> SportDetails.Autre()
            }
        }
    }
}