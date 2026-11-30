package com.bpareja.pomodorotec

import com.bpareja.pomodorotec.pomodoro.formatMinutesCompact
import com.bpareja.pomodorotec.utils.StatsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class StatsManagerTest {

    private fun calOf(year: Int, monthZeroBased: Int, day: Int): Calendar {
        return Calendar.getInstance().apply {
            set(year, monthZeroBased, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    @Test
    fun buildWeeklyStats_aggregatesCurrentWeekAndDelta() {
        // Lunes 30 Nov 2026 (Calendar.NOVEMBER = 10)
        val today = calOf(2026, Calendar.NOVEMBER, 30)
        val store = mapOf(
            "2026_11_30" to (75 to 3), // Hoy lunes
            "2026_11_23" to (50 to 2)  // Lunes pasado
        )

        val stats = StatsManager.buildWeeklyStats(
            weekOffset = 0,
            dailyGoalMinutes = 100,
            referenceNow = today,
            lookup = { store[it] ?: (0 to 0) }
        )

        assertEquals("Esta semana", stats.periodLabel)
        assertEquals(7, stats.days.size)
        assertEquals(75, stats.totalMinutes)
        assertEquals(3, stats.totalSessions)
        assertEquals(1, stats.activeDaysCount)
        assertEquals(50, stats.previousWeekMinutes)
        assertEquals(50, stats.deltaPercentage) // (75 - 50) / 50 = +50%
        assertTrue(stats.days.first().isToday)
        assertTrue(stats.days.drop(1).all { it.isFuture })
    }

    @Test
    fun buildMonthlyStats_computesCalendarOffsetAndWeeklyBuckets() {
        // Miércoles 25 Nov 2026 -> 1 Nov 2026 fue Domingo (offset = 6 desde Lunes)
        val today = calOf(2026, Calendar.NOVEMBER, 25)
        val store = mapOf(
            "2026_11_02" to (50 to 2),
            "2026_11_10" to (100 to 4),
            "2026_11_24" to (75 to 3),
            "2026_11_29" to (100 to 4) // Día futuro: no debe contarse aún
        )

        val monthly = StatsManager.buildMonthlyStats(
            monthOffset = 0,
            dailyGoalMinutes = 100,
            referenceNow = today,
            lookup = { store[it] ?: (0 to 0) }
        )

        assertEquals(30, monthly.daysInMonth.size)
        assertEquals(6, monthly.firstDayOffsetMonday)
        assertEquals(5, monthly.weeklyBuckets.size) // 1-7, 8-14, 15-21, 22-28, 29-30
        assertEquals(225, monthly.totalMinutes)
        assertEquals(9, monthly.totalSessions)
        assertEquals(3, monthly.activeDaysCount)
        assertEquals(75, monthly.averageMinutesPerActiveDay)
        assertEquals(10, monthly.bestDay?.dayOfMonth)
        assertNull(monthly.deltaPercentage) // sin datos en octubre
    }

    @Test
    fun calculateCurrentStreak_keepsStreakAliveIfTodayIsZeroButYesterdayActive() {
        val today = calOf(2026, Calendar.NOVEMBER, 30)
        val store = mapOf(
            "2026_11_29" to (50 to 2),
            "2026_11_28" to (25 to 1),
            "2026_11_27" to (75 to 3)
        )

        val streak = StatsManager.calculateCurrentStreak(today) { store[it] ?: (0 to 0) }
        assertEquals(3, streak)
    }

    @Test
    fun formatMinutesCompact_formatsHoursAndMinutesCleanly() {
        assertEquals("0m", formatMinutesCompact(0))
        assertEquals("25m", formatMinutesCompact(25))
        assertEquals("2h", formatMinutesCompact(120))
        assertEquals("5h 25m", formatMinutesCompact(325))
    }
}
