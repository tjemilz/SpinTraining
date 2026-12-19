package com.spintraining.ui

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber

private val MONTHS = listOf(
    "janvier", "février", "mars", "avril", "mai", "juin",
    "juillet", "août", "septembre", "octobre", "novembre", "décembre"
)
private val MONTHS_SHORT = listOf(
    "janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."
)
private val DAYS_SHORT = listOf("lun.", "mar.", "mer.", "jeu.", "ven.", "sam.", "dim.")

internal val WEEKDAY_INITIALS = listOf("L", "M", "M", "J", "V", "S", "D")

internal fun monthName(month: Int): String = MONTHS[month - 1]

internal fun formatDuration(seconds: Long): String {
    val minutes = seconds / 60
    return if (minutes < 60) "$minutes min" else "${minutes / 60}h${(minutes % 60).toString().padStart(2, '0')}"
}

/** "ven. 19 déc. · 18:30" */
internal fun formatSessionDate(dt: LocalDateTime): String {
    val day = DAYS_SHORT[dt.dayOfWeek.isoDayNumber - 1]
    val month = MONTHS_SHORT[dt.monthNumber - 1]
    return "$day ${dt.dayOfMonth} $month · ${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
}

internal fun formatDayTitle(date: LocalDate): String =
    "${DAYS_SHORT[date.dayOfWeek.isoDayNumber - 1]} ${date.dayOfMonth} ${monthName(date.monthNumber)}"

internal fun rpeLabel(rpe: Int): String = when (rpe) {
    1, 2 -> "Très facile"
    3, 4 -> "Facile"
    5, 6 -> "Modéré"
    7, 8 -> "Difficile"
    9 -> "Très difficile"
    else -> "Maximal"
}
