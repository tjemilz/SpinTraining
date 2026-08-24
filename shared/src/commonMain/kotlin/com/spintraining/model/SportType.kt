package com.spintraining.model

enum class SportType(
    val displayName: String,
    val tag: String,
    val subtext: String
) {
    MUSCULATION("Musculation", "GYM", "Force & Hypertrophie"),
    NATATION("Natation", "SWIM", "Endurance & Vitesse"),
    COURSE("Course à pied", "RUN", "VMA & Cardio"),
    AUTRE("Autre", "WOD", "Conditioning & Mobilité")
}