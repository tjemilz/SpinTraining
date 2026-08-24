package com.spintraining.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface SportDetails {

    @Serializable
    data class Musculation(
        val bodyPart: String,
        val targetWeightKg: Double = 0.0,
        val restSeconds: Int = 90,
        val goal: String = "Hypertrophie"
    ) : SportDetails

    @Serializable
    data class Natation(
        val distanceMeters: Int,
        val restSeconds: Int = 30,
        val equipment: String = "Aucun",
        val repetitions: Int = 1
    ) : SportDetails

    @Serializable
    data class Course(
        val runType: String = "Endurance", // Renommé 'runType' pour éviter le conflit JSON
        val distanceMeters: Int = 0,
        val durationMinutes: Int = 30
    ) : SportDetails

    @Serializable
    data class Autre(
        val description: String = ""
    ) : SportDetails
}

data class Workout(
    val id: Long = 0,
    val name: String,
    val sportType: SportType,
    val durationMinutes: Int,
    val details: SportDetails
)