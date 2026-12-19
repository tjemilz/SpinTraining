package com.spintraining.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime

/** Minimal view of a completed session, decoupled from the Room entity. */
data class SessionRecord(
    val completedAt: Long,
    val sport: SportType?,
    val durationSeconds: Int?
)

data class MonthStats(
    val sessions: Int,
    val totalSeconds: Long,
    val perSport: Map<SportType?, Int>,
    /** Day of month -> sports trained that day (in first-seen order). */
    val trainingDays: Map<Int, List<SportType?>>
)

object HistoryStats {

    fun localDate(epochMs: Long, tz: TimeZone): LocalDate =
        Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(tz).date

    /** Epoch day of the Monday starting the ISO week containing [date]. */
    fun weekStart(date: LocalDate): Int = date.toEpochDays() - (date.dayOfWeek.isoDayNumber - 1)

    /**
     * Consecutive ISO weeks (Monday-Sunday) with at least one session, ending at the current week.
     * A current week without a session yet does not break the streak: it still counts from last week.
     */
    fun weekStreak(timestamps: List<Long>, nowMs: Long, tz: TimeZone): Int {
        val weeks = timestamps.map { weekStart(localDate(it, tz)) }.toSet()
        var week = weekStart(localDate(nowMs, tz))
        if (week !in weeks) week -= 7
        var streak = 0
        while (week in weeks) {
            streak++
            week -= 7
        }
        return streak
    }

    fun monthStats(records: List<SessionRecord>, year: Int, month: Int, tz: TimeZone): MonthStats {
        val inMonth = records
            .sortedBy { it.completedAt }
            .map { it to localDate(it.completedAt, tz) }
            .filter { (_, d) -> d.year == year && d.monthNumber == month }

        val days = linkedMapOf<Int, MutableList<SportType?>>()
        inMonth.forEach { (r, d) ->
            val sports = days.getOrPut(d.dayOfMonth) { mutableListOf() }
            if (r.sport !in sports) sports.add(r.sport)
        }

        return MonthStats(
            sessions = inMonth.size,
            totalSeconds = inMonth.sumOf { (r, _) -> (r.durationSeconds ?: 0).toLong() },
            perSport = inMonth.groupingBy { (r, _) -> r.sport }.eachCount(),
            trainingDays = days
        )
    }
}
