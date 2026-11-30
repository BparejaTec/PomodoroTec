package com.bpareja.pomodorotec.pomodoro

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bpareja.pomodorotec.utils.DayStat
import com.bpareja.pomodorotec.utils.MonthlyStatsData
import com.bpareja.pomodorotec.utils.WeekBucketStat
import com.bpareja.pomodorotec.utils.WeeklyStatsData
import kotlin.math.ceil

private enum class StatsPeriod(val label: String) {
    WEEKLY("Semanal"),
    MONTHLY("Mensual")
}

@Composable
fun StatsScreen(
    viewModel: PomodoroViewModel,
    modifier: Modifier = Modifier
) {
    val statsVersion by viewModel.statsVersion.observeAsState(0)

    var selectedPeriod by remember { mutableStateOf(StatsPeriod.WEEKLY) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val weeklyStats = remember(statsVersion, weekOffset) {
        viewModel.getWeeklyStats(weekOffset)
    }
    val monthlyStats = remember(statsVersion, monthOffset) {
        viewModel.getMonthlyStats(monthOffset)
    }
    val hasAnyStats = remember(statsVersion) {
        viewModel.hasAnyStats()
    }
    val isDemoActive = remember(statsVersion) {
        viewModel.isDemoStatsActive()
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cabecera principal de Estadísticas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Estadísticas",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (isDemoActive) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Demo",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Text(
                    text = "Tu progreso semanal y mensual",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Opciones de estadísticas",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Meta diaria (${weeklyStats.dailyGoalMinutes}m)") },
                        onClick = {
                            showMenu = false
                            showGoalDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Cargar datos de ejemplo") },
                        onClick = {
                            showMenu = false
                            viewModel.seedDemoStats()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reiniciar estadísticas") },
                        onClick = {
                            showMenu = false
                            viewModel.clearAllStats()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Selector Semanal / Mensual
        PeriodSegmentedControl(
            selected = selectedPeriod,
            onSelect = { selectedPeriod = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Navegador de período (< Esta semana / Noviembre 2026 >)
        PeriodNavigator(
            title = if (selectedPeriod == StatsPeriod.WEEKLY) weeklyStats.periodLabel else monthlyStats.monthLabel,
            subtitle = if (selectedPeriod == StatsPeriod.WEEKLY) weeklyStats.rangeSubtitle else "${monthlyStats.activeDaysCount} días con actividad",
            canGoNext = if (selectedPeriod == StatsPeriod.WEEKLY) weekOffset < 0 else monthOffset < 0,
            onPrevious = {
                if (selectedPeriod == StatsPeriod.WEEKLY) weekOffset-- else monthOffset--
            },
            onNext = {
                if (selectedPeriod == StatsPeriod.WEEKLY && weekOffset < 0) weekOffset++
                else if (selectedPeriod == StatsPeriod.MONTHLY && monthOffset < 0) monthOffset++
            }
        )

        // Banner amigable cuando no hay datos todavía
        if (!hasAnyStats) {
            Spacer(modifier = Modifier.height(12.dp))
            EmptyStatsBanner(onSeedDemo = { viewModel.seedDemoStats() })
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = selectedPeriod,
            label = "stats_period_transition"
        ) { period ->
            when (period) {
                StatsPeriod.WEEKLY -> WeeklyStatsContent(stats = weeklyStats)
                StatsPeriod.MONTHLY -> MonthlyStatsContent(stats = monthlyStats)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showGoalDialog) {
        DailyGoalDialog(
            currentGoalMinutes = weeklyStats.dailyGoalMinutes,
            onSelectGoal = {
                viewModel.setDailyGoalMinutes(it)
                showGoalDialog = false
            },
            onDismiss = { showGoalDialog = false }
        )
    }
}

@Composable
private fun PeriodSegmentedControl(
    selected: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        StatsPeriod.entries.forEach { period ->
            val isSelected = period == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else Color.Transparent
                    )
                    .clickable { onSelect(period) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = period.label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PeriodNavigator(
    title: String,
    subtitle: String,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Período anterior",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onNext,
                enabled = canGoNext
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Período siguiente",
                    tint = if (canGoNext) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                )
            }
        }
    }
}

@Composable
private fun EmptyStatsBanner(onSeedDemo: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Sin sesiones registradas aún",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Completa un Pomodoro o carga datos de ejemplo para probar las gráficas.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
            Button(
                onClick = onSeedDemo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Demo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ======================= VISTA SEMANAL =======================

@Composable
private fun WeeklyStatsContent(stats: WeeklyStatsData) {
    val defaultSelectedIndex = remember(stats) {
        val todayIdx = stats.days.indexOfFirst { it.isToday }
        when {
            todayIdx >= 0 && stats.days[todayIdx].minutes > 0 -> todayIdx
            stats.bestDay != null -> stats.days.indexOfFirst { it.dateKey == stats.bestDay.dateKey }.coerceAtLeast(0)
            todayIdx >= 0 -> todayIdx
            else -> 0
        }
    }
    var selectedDayIndex by remember(stats.weekOffset, stats.totalMinutes) {
        mutableIntStateOf(defaultSelectedIndex)
    }
    val selectedDay = stats.days.getOrNull(selectedDayIndex)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Tarjeta Hero con total, delta y racha
        HeroSummaryCard(
            label = "Total enfocado en la semana",
            totalMinutes = stats.totalMinutes,
            totalSessions = stats.totalSessions,
            deltaPercentage = stats.deltaPercentage,
            currentStreakDays = stats.currentStreakDays
        )

        // Tarjetas secundarias: Promedio y Mejor día
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiMiniCard(
                title = "Promedio diario",
                value = formatMinutesCompact(stats.averageMinutesPerDay),
                subtitle = "${stats.activeDaysCount} de 7 días activos",
                modifier = Modifier.weight(1f)
            )
            KpiMiniCard(
                title = "Mejor día",
                value = stats.bestDay?.let { "${it.dayShortLabel} · ${formatMinutesCompact(it.minutes)}" } ?: "—",
                subtitle = stats.bestDay?.let { "${it.sessions} ${if (it.sessions == 1) "sesión" else "sesiones"}" } ?: "Sin registros",
                modifier = Modifier.weight(1f)
            )
        }

        // Gráfico de barras semanal interactivo
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progreso diario",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    // Badge con detalle de meta diaria
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Meta: ${stats.dailyGoalMinutes}m",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Detalle del día seleccionado
                if (selectedDay != null) {
                    SelectedDayDetailStrip(day = selectedDay, dailyGoalMinutes = stats.dailyGoalMinutes)
                }

                Spacer(modifier = Modifier.height(14.dp))

                InteractiveWeeklyBarChart(
                    days = stats.days,
                    dailyGoalMinutes = stats.dailyGoalMinutes,
                    selectedIndex = selectedDayIndex,
                    onSelectDay = { selectedDayIndex = it }
                )
            }
        }

        // Tarjeta de cumplimiento de meta semanal
        GoalCompletionCard(
            days = stats.days,
            dailyGoalMinutes = stats.dailyGoalMinutes
        )
    }
}

@Composable
private fun InteractiveWeeklyBarChart(
    days: List<DayStat>,
    dailyGoalMinutes: Int,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit
) {
    val rawMax = maxOf(
        days.maxOfOrNull { it.minutes } ?: 0,
        dailyGoalMinutes,
        50
    )
    // Redondear techo a múltiplo de 25 para escala limpia
    val maxScale = (ceil(rawMax / 25.0).toInt() * 25).coerceAtLeast(50)
    val midScale = maxScale / 2

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val labelMutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    val animatedRatios = days.mapIndexed { idx, day ->
        val target = if (maxScale > 0) (day.minutes.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f) else 0f
        animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 550, delayMillis = idx * 40, easing = FastOutSlowInEasing),
            label = "weekly_bar_$idx"
        ).value
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Eje Y
            Column(
                modifier = Modifier
                    .width(36.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("${maxScale}m", fontSize = 10.sp, color = labelMutedColor)
                Text("${midScale}m", fontSize = 10.sp, color = labelMutedColor)
                Text("0m", fontSize = 10.sp, color = labelMutedColor)
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Zona de barras + líneas guía + línea de meta
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    // Líneas guía horizontales (arriba, mitad, base)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, 2f),
                        end = Offset(w, 2f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, h / 2f),
                        end = Offset(w, h / 2f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, h - 1f),
                        end = Offset(w, h - 1f),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Línea de Meta Diaria
                    val goalRatio = (dailyGoalMinutes.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f)
                    val goalY = h - (h * goalRatio)
                    drawLine(
                        color = tertiaryColor.copy(alpha = 0.85f),
                        start = Offset(0f, goalY),
                        end = Offset(w, goalY),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                // Barras clickeables
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEachIndexed { index, day ->
                        val ratio = animatedRatios[index]
                        val isSelected = index == selectedIndex
                        val reachedGoal = day.minutes >= dailyGoalMinutes

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onSelectDay(index) },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                // Valor encima si hay espacio y está seleccionado o tiene datos
                                if (day.minutes > 0 && isSelected) {
                                    Text(
                                        text = "${day.minutes}m",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (reachedGoal) tertiaryColor else primaryColor,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }

                                val barColor = when {
                                    day.minutes == 0 -> emptyBarColor
                                    reachedGoal && isSelected -> tertiaryColor
                                    reachedGoal -> tertiaryColor.copy(alpha = 0.78f)
                                    isSelected -> primaryColor
                                    else -> primaryColor.copy(alpha = 0.62f)
                                }

                                val minHeightFraction = if (day.minutes > 0) ratio.coerceAtLeast(0.05f) else 0.03f
                                Box(
                                    modifier = Modifier
                                        .width(if (isSelected) 24.dp else 20.dp)
                                        .fillMaxHeight(minHeightFraction)
                                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                        .background(barColor)
                                        .then(
                                            if (isSelected && day.minutes > 0) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)
                                                )
                                            } else Modifier
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Fila fija de etiquetas X (separada para evitar cualquier desalineación como ocurría con "Jue")
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(44.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                days.forEachIndexed { index, day ->
                    val isSelected = index == selectedIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectDay(index) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = day.dayShortLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                day.isToday -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        day.isToday -> MaterialTheme.colorScheme.primary
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                        else -> Color.Transparent
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedDayDetailStrip(day: DayStat, dailyGoalMinutes: Int) {
    val goalReached = day.minutes >= dailyGoalMinutes
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (day.isToday) "${day.fullDateLabel} (Hoy)" else day.fullDateLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            text = if (day.minutes > 0) {
                val goalTag = if (goalReached) " · Meta cumplida" else ""
                "${day.minutes} min · ${day.sessions} ses.$goalTag"
            } else if (day.isFuture) {
                "Próximo día"
            } else {
                "0 min registrados"
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (goalReached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun GoalCompletionCard(days: List<DayStat>, dailyGoalMinutes: Int) {
    val daysMeetingGoal = days.count { it.minutes >= dailyGoalMinutes }
    val today = days.firstOrNull { it.isToday }
    val todayProgress = if (today != null && dailyGoalMinutes > 0) {
        (today.minutes.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedGoalProgress by animateFloatAsState(
        targetValue = todayProgress,
        animationSpec = tween(durationMillis = 600),
        label = "goal_progress"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cumplimiento de meta diaria",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$daysMeetingGoal / 7 días",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (today != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Progreso de hoy",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${today.minutes} / ${dailyGoalMinutes} min (${(todayProgress * 100).toInt()}%)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedGoalProgress)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (today.minutes >= dailyGoalMinutes) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.primary
                            )
                    )
                }
            }
        }
    }
}

// ======================= VISTA MENSUAL =======================

@Composable
private fun MonthlyStatsContent(stats: MonthlyStatsData) {
    var selectedBucketIndex by remember(stats.monthOffset, stats.totalMinutes) {
        mutableIntStateOf(
            stats.weeklyBuckets.indexOfLast { it.minutes > 0 }.coerceAtLeast(0)
        )
    }

    val defaultHeatmapDay = remember(stats) {
        stats.daysInMonth.firstOrNull { it.isToday }
            ?: stats.bestDay
            ?: stats.daysInMonth.firstOrNull()
    }
    var selectedHeatmapDay by remember(stats.monthOffset, stats.totalMinutes) {
        mutableStateOf(defaultHeatmapDay)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Hero mensual
        HeroSummaryCard(
            label = "Total enfocado en ${stats.monthLabel}",
            totalMinutes = stats.totalMinutes,
            totalSessions = stats.totalSessions,
            deltaPercentage = stats.deltaPercentage,
            currentStreakDays = stats.currentStreakDays
        )

        // KPIs mensuales
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiMiniCard(
                title = "Prom. día activo",
                value = formatMinutesCompact(stats.averageMinutesPerActiveDay),
                subtitle = "${stats.activeDaysCount} días con foco",
                modifier = Modifier.weight(1f)
            )
            KpiMiniCard(
                title = "Día récord del mes",
                value = stats.bestDay?.let { "${it.dayOfMonth} · ${formatMinutesCompact(it.minutes)}" } ?: "—",
                subtitle = stats.bestDay?.let { "${it.sessions} ${if (it.sessions == 1) "sesión" else "sesiones"}" } ?: "Sin registros",
                modifier = Modifier.weight(1f)
            )
        }

        // Gráfico 1: Evolución por semanas del mes (Barras + Línea de tendencia)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Evolución semanal del mes",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val selectedBucket = stats.weeklyBuckets.getOrNull(selectedBucketIndex)
                if (selectedBucket != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedBucket.label} (${selectedBucket.rangeLabel})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${formatMinutesCompact(selectedBucket.minutes)} · ${selectedBucket.sessions} ses.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                MonthlyTrendBarChart(
                    buckets = stats.weeklyBuckets,
                    selectedIndex = selectedBucketIndex,
                    onSelect = { selectedBucketIndex = it }
                )
            }
        }

        // Gráfico 2: Mapa de calor mensual (Calendario de actividad)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calendario de actividad",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${stats.activeDaysCount} días activos",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (selectedHeatmapDay != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SelectedDayDetailStrip(
                        day = selectedHeatmapDay!!,
                        dailyGoalMinutes = stats.dailyGoalMinutes
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                MonthlyHeatmapCalendar(
                    days = stats.daysInMonth,
                    firstDayOffsetMonday = stats.firstDayOffsetMonday,
                    selectedDateKey = selectedHeatmapDay?.dateKey,
                    onSelectDay = { selectedHeatmapDay = it }
                )
            }
        }
    }
}

@Composable
private fun MonthlyTrendBarChart(
    buckets: List<WeekBucketStat>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    if (buckets.isEmpty()) return

    val maxMinutes = (buckets.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(100)
    val maxScale = (ceil(maxMinutes / 50.0).toInt() * 50).coerceAtLeast(100)

    val primaryColor = MaterialTheme.colorScheme.primary
    val trendColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val labelMutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val animatedRatios = buckets.mapIndexed { idx, bucket ->
        val target = (bucket.minutes.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f)
        animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 600, delayMillis = idx * 60, easing = FastOutSlowInEasing),
            label = "monthly_bucket_$idx"
        ).value
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(formatMinutesCompact(maxScale), fontSize = 10.sp, color = labelMutedColor)
                Text(formatMinutesCompact(maxScale / 2), fontSize = 10.sp, color = labelMutedColor)
                Text("0m", fontSize = 10.sp, color = labelMutedColor)
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Fondo de cuadrícula + línea de tendencia superpuesta
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    drawLine(gridColor, Offset(0f, 2f), Offset(w, 2f), 1.dp.toPx(), pathEffect = dash)
                    drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), 1.dp.toPx(), pathEffect = dash)
                    drawLine(gridColor, Offset(0f, h - 1f), Offset(w, h - 1f), 1.dp.toPx())

                    // Dibujar barras y calcular centros para la línea de tendencia
                    val count = buckets.size
                    val slotWidth = w / count
                    val barWidth = (slotWidth * 0.42f).coerceAtMost(36.dp.toPx())
                    val points = mutableListOf<Offset>()

                    buckets.forEachIndexed { idx, bucket ->
                        val ratio = animatedRatios[idx]
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val barHeight = if (bucket.minutes > 0) (h * ratio).coerceAtLeast(8.dp.toPx()) else 4.dp.toPx()
                        val topY = h - barHeight

                        val isSelected = idx == selectedIndex
                        val barColor = when {
                            bucket.minutes == 0 -> emptyBarColor
                            isSelected -> primaryColor
                            else -> primaryColor.copy(alpha = 0.55f)
                        }

                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(centerX - barWidth / 2f, topY),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )

                        points.add(Offset(centerX, topY))
                    }

                    // Línea de tendencia conectando las semanas
                    if (points.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = trendColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Puntos sobre cada barra
                    points.forEachIndexed { idx, pt ->
                        val isSelected = idx == selectedIndex
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = if (isSelected) primaryColor else trendColor,
                            radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
                            center = pt
                        )
                    }
                }

                // Zonas táctiles invisibles para seleccionar cada semana
                Row(modifier = Modifier.fillMaxSize()) {
                    buckets.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onSelect(idx) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Etiquetas X
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(50.dp))
            Row(modifier = Modifier.weight(1f)) {
                buckets.forEachIndexed { idx, bucket ->
                    val isSelected = idx == selectedIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(idx) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = bucket.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = if (bucket.minutes > 0) formatMinutesCompact(bucket.minutes) else "0m",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyHeatmapCalendar(
    days: List<DayStat>,
    firstDayOffsetMonday: Int,
    selectedDateKey: String?,
    onSelectDay: (DayStat) -> Unit
) {
    val weekHeaders = listOf("L", "M", "X", "J", "V", "S", "D")
    val totalCells = firstDayOffsetMonday + days.size
    val rows = ceil(totalCells / 7.0).toInt()

    val primaryColor = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    val futureColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Cabeceras L..D
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weekHeaders.forEach { header ->
                Text(
                    text = header,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Celdas del calendario
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    val dayIndex = cellIndex - firstDayOffsetMonday
                    val day = days.getOrNull(dayIndex)

                    if (day == null) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val isSelected = day.dateKey == selectedDateKey
                        val cellColor = when {
                            day.isFuture -> futureColor
                            day.minutes <= 0 -> emptyColor
                            day.minutes <= 25 -> primaryColor.copy(alpha = 0.25f)
                            day.minutes <= 50 -> primaryColor.copy(alpha = 0.50f)
                            day.minutes < 100 -> primaryColor.copy(alpha = 0.75f)
                            else -> primaryColor
                        }
                        val textColor = when {
                            day.isFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            day.minutes >= 75 -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cellColor)
                                .then(
                                    when {
                                        isSelected -> Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        day.isToday -> Modifier.border(
                                            width = 1.5.dp,
                                            color = primaryColor,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        else -> Modifier
                                    }
                                )
                                .clickable { onSelectDay(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.dayOfMonth.toString(),
                                fontSize = 11.sp,
                                fontWeight = if (day.isToday || isSelected || day.minutes > 0) FontWeight.Bold else FontWeight.Normal,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Leyenda de intensidad
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Menos",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            listOf(
                emptyColor,
                primaryColor.copy(alpha = 0.25f),
                primaryColor.copy(alpha = 0.50f),
                primaryColor.copy(alpha = 0.75f),
                primaryColor
            ).forEach { color ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "Más",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ======================= COMPONENTES COMPARTIDOS =======================

@Composable
private fun HeroSummaryCard(
    label: String,
    totalMinutes: Int,
    totalSessions: Int,
    deltaPercentage: Int?,
    currentStreakDays: Int
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(gradient)
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = formatMinutesCompact(totalMinutes),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "$totalSessions ${if (totalSessions == 1) "sesión completada" else "sesiones completadas"}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Badge de racha
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StreakFlameIcon(
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$currentStreakDays d racha",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    // Badge de comparativa vs período anterior
                    if (deltaPercentage != null) {
                        val sign = if (deltaPercentage >= 0) "+" else ""
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$sign$deltaPercentage% vs ant.",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DailyGoalDialog(
    currentGoalMinutes: Int,
    onSelectGoal: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(50, 75, 100, 150, 200)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Meta diaria de enfoque", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Elige cuántos minutos diarios quieres alcanzar como objetivo:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                options.forEach { goal ->
                    val isCurrent = goal == currentGoalMinutes
                    val sessions = goal / 25
                    if (isCurrent) {
                        Button(
                            onClick = { onSelectGoal(goal) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("$goal min ($sessions sesiones) · Actual", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onSelectGoal(goal) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("$goal min ($sessions sesiones)")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun TimerTabIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension * 0.36f
        val center = Offset(size.width / 2f, size.height * 0.56f)
        // Botón superior
        drawLine(
            color = color,
            start = Offset(center.x - radius * 0.35f, size.height * 0.12f),
            end = Offset(center.x + radius * 0.35f, size.height * 0.12f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Aro del reloj
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = stroke)
        )
        // Manecillas
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, center.y - radius * 0.55f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x + radius * 0.45f, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun StatsTabIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val barWidth = size.width * 0.18f
        val baseY = size.height * 0.85f
        val heights = listOf(0.35f, 0.65f, 0.48f)
        val xPositions = listOf(0.18f, 0.44f, 0.70f)

        heights.forEachIndexed { i, hRatio ->
            val h = size.height * hRatio
            val left = size.width * xPositions[i]
            drawRoundRect(
                color = color,
                topLeft = Offset(left, baseY - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun StreakFlameIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.52f, h * 0.05f)
            cubicTo(w * 0.85f, h * 0.35f, w * 0.92f, h * 0.68f, w * 0.52f, h * 0.95f)
            cubicTo(w * 0.12f, h * 0.80f, w * 0.15f, h * 0.45f, w * 0.38f, h * 0.30f)
            cubicTo(w * 0.36f, h * 0.48f, w * 0.48f, h * 0.50f, w * 0.52f, h * 0.05f)
            close()
        }
        drawPath(path = path, color = color)
    }
}

internal fun formatMinutesCompact(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "0m"
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
        hours > 0 -> "${hours}h"
        else -> "${mins}m"
    }
}
