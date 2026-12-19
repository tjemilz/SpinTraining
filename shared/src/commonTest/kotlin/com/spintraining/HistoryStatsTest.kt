package com.spintraining

import com.spintraining.model.HistoryStats
import com.spintraining.model.SessionRecord
import com.spintraining.model.SportType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryStatsTest {
    private val paris = TimeZone.of("Europe/Paris")

    private fun at(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0, tz: TimeZone = paris): Long =
        LocalDateTime(y, m, d, h, min).toInstant(tz).toEpochMilliseconds()

    @Test
    fun noSessionsMeansNoStreak() {
        assertEquals(0, HistoryStats.weekStreak(emptyList(), at(2026, 12, 19), paris))
    }

    @Test
    fun consecutiveWeeksAcrossYearBoundary() {
        // ISO weeks: Mon 22/12/2025, Mon 29/12/2025, Mon 05/01/2026
        val sessions = listOf(at(2025, 12, 23), at(2025, 12, 31), at(2026, 1, 6))
        assertEquals(3, HistoryStats.weekStreak(sessions, at(2026, 1, 8), paris))
    }

    @Test
    fun emptyCurrentWeekKeepsStreakAlive() {
        val sessions = listOf(at(2026, 12, 2), at(2026, 12, 9))
        // Monday 14/12: nothing yet this week, last two weeks trained
        assertEquals(2, HistoryStats.weekStreak(sessions, at(2026, 12, 14), paris))
    }

    @Test
    fun gapBreaksStreak() {
        val sessions = listOf(at(2026, 11, 18), at(2026, 12, 9), at(2026, 12, 16))
        assertEquals(2, HistoryStats.weekStreak(sessions, at(2026, 12, 17), paris))
    }

    @Test
    fun sundayNightBelongsToItsLocalWeek() {
        // Weeks are computed in local time: Sunday 23:30 still belongs to the week ending that Sunday.
        val sundayNight = at(2026, 12, 13, 23, 30)
        assertEquals(1, HistoryStats.weekStreak(listOf(sundayNight), at(2026, 12, 13, 23, 45), paris))
        assertEquals(0, HistoryStats.weekStreak(listOf(sundayNight), at(2026, 12, 21), paris))
    }

    @Test
    fun monthStatsAggregates() {
        val records = listOf(
            SessionRecord(at(2026, 12, 1), SportType.NATATION, 2700),
            SessionRecord(at(2026, 12, 1, 18), SportType.MUSCULATION, 3600),
            SessionRecord(at(2026, 12, 1, 19), SportType.NATATION, null),
            SessionRecord(at(2026, 12, 15), SportType.COURSE, 1800),
            SessionRecord(at(2026, 11, 30), SportType.COURSE, 1800)
        )
        val stats = HistoryStats.monthStats(records, 2026, 12, paris)
        assertEquals(4, stats.sessions)
        assertEquals(8100L, stats.totalSeconds)
        assertEquals(mapOf<SportType?, Int>(SportType.NATATION to 2, SportType.MUSCULATION to 1, SportType.COURSE to 1), stats.perSport)
        assertEquals(listOf(SportType.NATATION, SportType.MUSCULATION), stats.trainingDays[1])
        assertEquals(setOf(1, 15), stats.trainingDays.keys)
    }
}
