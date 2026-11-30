package com.bpareja.pomodorotec.utils

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class DayStat(
    val dateKey: String,
    val dayShortLabel: String,
    val dayOfMonth: Int,
    val fullDateLabel: String,
    val minutes: Int,
    val sessions: Int,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class WeekBucketStat(
    val label: String,
    val rangeLabel: String,
    val minutes: Int,
    val sessions: Int
)

data class WeeklyStatsData(
    val weekOffset: Int,
    val periodLabel: String,
    val rangeSubtitle: String,
    val days: List<DayStat>,
    val totalMinutes: Int,
    val totalSessions: Int,
    val averageMinutesPerDay: Int,
    val activeDaysCount: Int,
    val bestDay: DayStat?,
    val previousWeekMinutes: Int,
    val deltaPercentage: Int?,
    val currentStreakDays: Int,
    val dailyGoalMinutes: Int
)

data class MonthlyStatsData(
    val monthOffset: Int,
    val monthLabel: String,
    val daysInMonth: List<DayStat>,
    val firstDayOffsetMonday: Int,
    val weeklyBuckets: List<WeekBucketStat>,
    val totalMinutes: Int,
    val totalSessions: Int,
    val averageMinutesPerActiveDay: Int,
    val activeDaysCount: Int,
    val bestDay: DayStat?,
    val previousMonthMinutes: Int,
    val deltaPercentage: Int?,
    val currentStreakDays: Int,
    val dailyGoalMinutes: Int
)

object StatsManager {

    private const val PREFS_NAME = "pomodoro_stats_prefs"
    private const val KEY_DAILY_GOAL = "daily_goal_minutes"
    private const val KEY_IS_DEMO = "is_demo_data"
    private const val DEFAULT_DAILY_GOAL_MINUTES = 100 // 4 sesiones de 25m

    private val spanishLocale = Locale("es", "PE")
    private val dayShortLabels = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

    fun recordCompletedSession(context: Context, durationMinutes: Int = 25) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = Calendar.getInstance()
        val key = formatDateKey(today)

        val currentDayMinutes = prefs.getInt("date_$key", 0)
        val currentDaySessions = getSessionsForKey(prefs, key, currentDayMinutes)

        prefs.edit()
            .putInt("date_$key", currentDayMinutes + durationMinutes)
            .putInt("sess_$key", currentDaySessions + 1)
            .putBoolean(KEY_IS_DEMO, false)
            .apply()
    }

    fun getDailyGoalMinutes(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_DAILY_GOAL, DEFAULT_DAILY_GOAL_MINUTES).coerceAtLeast(25)
    }

    fun setDailyGoalMinutes(context: Context, minutes: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_DAILY_GOAL, minutes.coerceIn(25, 300)).apply()
    }

    fun isDemoDataActive(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_IS_DEMO, false)
    }

    fun hasAnyRecordedStats(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.all.any { (key, value) ->
            key.startsWith("date_") && (value as? Int ?: 0) > 0
        }
    }

    fun getWeeklyStats(
        context: Context,
        weekOffset: Int = 0,
        referenceNow: Calendar = Calendar.getInstance()
    ): WeeklyStatsData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dailyGoal = getDailyGoalMinutes(context)
        return buildWeeklyStats(
            weekOffset = weekOffset,
            dailyGoalMinutes = dailyGoal,
            referenceNow = referenceNow,
            lookup = { dateKey ->
                val mins = prefs.getInt("date_$dateKey", 0)
                val sess = getSessionsForKey(prefs, dateKey, mins)
                mins to sess
            }
        )
    }

    fun getMonthlyStats(
        context: Context,
        monthOffset: Int = 0,
        referenceNow: Calendar = Calendar.getInstance()
    ): MonthlyStatsData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dailyGoal = getDailyGoalMinutes(context)
        return buildMonthlyStats(
            monthOffset = monthOffset,
            dailyGoalMinutes = dailyGoal,
            referenceNow = referenceNow,
            lookup = { dateKey ->
                val mins = prefs.getInt("date_$dateKey", 0)
                val sess = getSessionsForKey(prefs, dateKey, mins)
                mins to sess
            }
        )
    }

    /**
     * Genera datos de ejemplo realistas durante las últimas 6 semanas (hasta hoy)
     * para poder visualizar y demostrar el progreso semanal y mensual.
     */
    fun seedDemoData(context: Context, referenceNow: Calendar = Calendar.getInstance()) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()

        // Limpiar registros previos
        prefs.all.keys
            .filter { it.startsWith("date_") || it.startsWith("sess_") || it.startsWith("month_") }
            .forEach { editor.remove(it) }

        // Patrón realista de sesiones diarias (en bloques de 25m) para los últimos 45 días
        val patternSessions = intArrayOf(
            3, 4, 2, 5, 3, 1, 0, // semana actual hacia atrás (ajustado por offset)
            2, 3, 4, 2, 4, 2, 1,
            1, 2, 3, 1, 2, 0, 2,
            3, 2, 4, 3, 2, 1, 0,
            2, 1, 2, 3, 1, 2, 0,
            1, 2, 1, 2, 3, 0, 1,
            2, 1, 3
        )

        val todayStart = startOfDay(referenceNow)
        for (daysAgo in patternSessions.indices) {
            val sessions = patternSessions[daysAgo]
            if (sessions > 0) {
                val cal = (todayStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -daysAgo)
                }
                val key = formatDateKey(cal)
                editor.putInt("date_$key", sessions * 25)
                editor.putInt("sess_$key", sessions)
            }
        }

        editor.putBoolean(KEY_IS_DEMO, true)
        editor.apply()
    }

    fun clearAllStats(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith("date_") || it.startsWith("sess_") || it.startsWith("month_") }
            .forEach { editor.remove(it) }
        editor.putBoolean(KEY_IS_DEMO, false)
        editor.apply()
    }

    // ------------------- LÓGICA PURA TESTEABLE -------------------

    internal fun buildWeeklyStats(
        weekOffset: Int,
        dailyGoalMinutes: Int,
        referenceNow: Calendar,
        lookup: (String) -> Pair<Int, Int>
    ): WeeklyStatsData {
        val todayStart = startOfDay(referenceNow)
        val todayKey = formatDateKey(todayStart)

        val weekStart = startOfWeekMonday(todayStart).apply {
            add(Calendar.WEEK_OF_YEAR, weekOffset)
        }

        val fullDateFormatter = SimpleDateFormat("EEE d MMM", spanishLocale)
        val rangeDateFormatter = SimpleDateFormat("d MMM", spanishLocale)
        val yearFormatter = SimpleDateFormat("yyyy", spanishLocale)

        val days = mutableListOf<DayStat>()
        for (i in 0..6) {
            val dayCal = (weekStart.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, i)
            }
            val key = formatDateKey(dayCal)
            val isFuture = dayCal.after(todayStart)
            val (mins, sess) = if (isFuture) 0 to 0 else lookup(key)

            days.add(
                DayStat(
                    dateKey = key,
                    dayShortLabel = dayShortLabels[i],
                    dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH),
                    fullDateLabel = capitalizeFirst(fullDateFormatter.format(dayCal.time)),
                    minutes = mins,
                    sessions = sess,
                    isToday = key == todayKey,
                    isFuture = isFuture
                )
            )
        }

        val weekEnd = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
        val prevWeekStart = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
        var previousWeekMinutes = 0
        for (i in 0..6) {
            val dayCal = (prevWeekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
            if (!dayCal.after(todayStart)) {
                previousWeekMinutes += lookup(formatDateKey(dayCal)).first
            }
        }

        val totalMinutes = days.sumOf { it.minutes }
        val totalSessions = days.sumOf { it.sessions }
        val activeDays = days.count { it.minutes > 0 }
        val elapsedDaysInWeek = if (weekOffset == 0) {
            days.count { !it.isFuture }.coerceAtLeast(1)
        } else {
            7
        }
        val avgPerDay = totalMinutes / elapsedDaysInWeek
        val bestDay = days.filter { it.minutes > 0 }.maxByOrNull { it.minutes }

        val periodLabel = when (weekOffset) {
            0 -> "Esta semana"
            -1 -> "Semana pasada"
            else -> "${rangeDateFormatter.format(weekStart.time)} - ${rangeDateFormatter.format(weekEnd.time)}"
        }
        val rangeSubtitle = "${rangeDateFormatter.format(weekStart.time)} – ${rangeDateFormatter.format(weekEnd.time)} ${yearFormatter.format(weekEnd.time)}"

        return WeeklyStatsData(
            weekOffset = weekOffset,
            periodLabel = periodLabel,
            rangeSubtitle = rangeSubtitle,
            days = days,
            totalMinutes = totalMinutes,
            totalSessions = totalSessions,
            averageMinutesPerDay = avgPerDay,
            activeDaysCount = activeDays,
            bestDay = bestDay,
            previousWeekMinutes = previousWeekMinutes,
            deltaPercentage = calculateDeltaPercentage(totalMinutes, previousWeekMinutes),
            currentStreakDays = calculateCurrentStreak(todayStart, lookup),
            dailyGoalMinutes = dailyGoalMinutes
        )
    }

    internal fun buildMonthlyStats(
        monthOffset: Int,
        dailyGoalMinutes: Int,
        referenceNow: Calendar,
        lookup: (String) -> Pair<Int, Int>
    ): MonthlyStatsData {
        val todayStart = startOfDay(referenceNow)
        val todayKey = formatDateKey(todayStart)

        val monthStart = (todayStart.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        val maxDay = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)

        val monthTitleFormatter = SimpleDateFormat("MMMM yyyy", spanishLocale)
        val shortMonthFormatter = SimpleDateFormat("MMM", spanishLocale)
        val fullDateFormatter = SimpleDateFormat("EEE d MMM", spanishLocale)

        val daysInMonth = mutableListOf<DayStat>()
        for (dayNum in 1..maxDay) {
            val dayCal = (monthStart.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, dayNum)
            }
            val key = formatDateKey(dayCal)
            val isFuture = dayCal.after(todayStart)
            val (mins, sess) = if (isFuture) 0 to 0 else lookup(key)
            val mondayIndex = mondayBasedIndex(dayCal.get(Calendar.DAY_OF_WEEK))

            daysInMonth.add(
                DayStat(
                    dateKey = key,
                    dayShortLabel = dayShortLabels[mondayIndex],
                    dayOfMonth = dayNum,
                    fullDateLabel = capitalizeFirst(fullDateFormatter.format(dayCal.time)),
                    minutes = mins,
                    sessions = sess,
                    isToday = key == todayKey,
                    isFuture = isFuture
                )
            )
        }

        val firstDayOffsetMonday = mondayBasedIndex(monthStart.get(Calendar.DAY_OF_WEEK))
        val shortMonth = shortMonthFormatter.format(monthStart.time)
        val weeklyBuckets = daysInMonth.chunked(7).mapIndexed { index, chunk ->
            val firstNum = chunk.first().dayOfMonth
            val lastNum = chunk.last().dayOfMonth
            WeekBucketStat(
                label = "Sem ${index + 1}",
                rangeLabel = "$firstNum–$lastNum $shortMonth",
                minutes = chunk.sumOf { it.minutes },
                sessions = chunk.sumOf { it.sessions }
            )
        }

        // Minutos del mes anterior para comparativa
        val prevMonthStart = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val prevMaxDay = prevMonthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
        var previousMonthMinutes = 0
        for (dayNum in 1..prevMaxDay) {
            val dayCal = (prevMonthStart.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, dayNum)
            }
            if (!dayCal.after(todayStart)) {
                previousMonthMinutes += lookup(formatDateKey(dayCal)).first
            }
        }

        val totalMinutes = daysInMonth.sumOf { it.minutes }
        val totalSessions = daysInMonth.sumOf { it.sessions }
        val activeDays = daysInMonth.count { it.minutes > 0 }
        val avgPerActiveDay = if (activeDays > 0) totalMinutes / activeDays else 0
        val bestDay = daysInMonth.filter { it.minutes > 0 }.maxByOrNull { it.minutes }

        return MonthlyStatsData(
            monthOffset = monthOffset,
            monthLabel = capitalizeFirst(monthTitleFormatter.format(monthStart.time)),
            daysInMonth = daysInMonth,
            firstDayOffsetMonday = firstDayOffsetMonday,
            weeklyBuckets = weeklyBuckets,
            totalMinutes = totalMinutes,
            totalSessions = totalSessions,
            averageMinutesPerActiveDay = avgPerActiveDay,
            activeDaysCount = activeDays,
            bestDay = bestDay,
            previousMonthMinutes = previousMonthMinutes,
            deltaPercentage = calculateDeltaPercentage(totalMinutes, previousMonthMinutes),
            currentStreakDays = calculateCurrentStreak(todayStart, lookup),
            dailyGoalMinutes = dailyGoalMinutes
        )
    }

    internal fun calculateCurrentStreak(
        todayStart: Calendar,
        lookup: (String) -> Pair<Int, Int>
    ): Int {
        val cursor = todayStart.clone() as Calendar
        val todayMinutes = lookup(formatDateKey(cursor)).first
        if (todayMinutes <= 0) {
            // Si aún no hay sesión hoy, revisamos si la racha sigue viva hasta ayer
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        for (i in 0 until 365) {
            val mins = lookup(formatDateKey(cursor)).first
            if (mins > 0) {
                streak++
                cursor.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    internal fun calculateDeltaPercentage(current: Int, previous: Int): Int? {
        if (previous <= 0) return null
        return (((current - previous).toFloat() / previous.toFloat()) * 100f).roundToInt()
    }

    private fun getSessionsForKey(
        prefs: android.content.SharedPreferences,
        dateKey: String,
        minutes: Int
    ): Int {
        val sessKey = "sess_$dateKey"
        return if (prefs.contains(sessKey)) {
            prefs.getInt(sessKey, 0)
        } else if (minutes > 0) {
            (minutes / 25).coerceAtLeast(1)
        } else {
            0
        }
    }

    private fun startOfDay(cal: Calendar): Calendar {
        return (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun startOfWeekMonday(reference: Calendar): Calendar {
        val cal = startOfDay(reference)
        val diffFromMonday = -mondayBasedIndex(cal.get(Calendar.DAY_OF_WEEK))
        cal.add(Calendar.DAY_OF_YEAR, diffFromMonday)
        return cal
    }

    private fun mondayBasedIndex(calendarDayOfWeek: Int): Int {
        return when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    internal fun formatDateKey(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d_%02d_%02d", y, m, d)
    }

    private fun capitalizeFirst(text: String): String {
        return text.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString()
        }
    }
}
