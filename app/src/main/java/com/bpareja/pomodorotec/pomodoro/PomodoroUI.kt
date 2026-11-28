package com.bpareja.pomodorotec.pomodoro

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bpareja.pomodorotec.ui.theme.DeepPurple
import com.bpareja.pomodorotec.ui.theme.LavenderBackground
import com.bpareja.pomodorotec.ui.theme.LilacPastel
import com.bpareja.pomodorotec.ui.theme.MalvaPurple
import com.bpareja.pomodorotec.ui.theme.PastelPink
import com.bpareja.pomodorotec.ui.theme.PomodoroTecTheme
import com.bpareja.pomodorotec.ui.theme.SoftViolet
import com.bpareja.pomodorotec.ui.theme.WarmWhite
import kotlin.math.sin

@Composable
fun PomodoroScreen(viewModel: PomodoroViewModel = viewModel()) {
    // Estados observables: la lógica sigue siendo exactamente la del ViewModel
    val timeLeft by viewModel.timeLeft.observeAsState("25:00")
    val isRunning by viewModel.isRunning.observeAsState(false)
    val currentPhase by viewModel.currentPhase.observeAsState(Phase.FOCUS)
    val isSkipBreakButtonVisible by viewModel.isSkipBreakButtonVisible.observeAsState(false)
    var isDarkTheme by remember { mutableStateOf(false) }
    val progress by viewModel.progress.observeAsState(0f)

    PomodoroTecTheme(darkTheme = isDarkTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            LavenderBackground,
                            WarmWhite,
                            PastelPink.copy(alpha = 0.35f)
                        )
                    )
                )
        ) {
            KawaiiBackground()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TopBar(
                    isDarkTheme = isDarkTheme,
                    onDarkThemeChange = { isDarkTheme = it },
                    onUpdate = { viewModel.updateDurations(25, 5) }
                )

                Spacer(Modifier.height(6.dp))
                KawaiiStudyScene()
                Spacer(Modifier.height(2.dp))
                TitleCapsule()
                Spacer(Modifier.height(12.dp))
                TimerCloud(timeLeft = timeLeft, phase = currentPhase)
                Spacer(Modifier.height(12.dp))
                ProgressSection(progress = progress)

                Spacer(Modifier.weight(1f, fill = true))

                ActionButtons(
                    isRunning = isRunning,
                    onStart = { viewModel.startFocusSession() },
                    onReset = { viewModel.resetTimer() }
                )

                if (isSkipBreakButtonVisible) {
                    Spacer(Modifier.height(10.dp))
                    SkipBreakButton(onClick = { PomodoroViewModel.skipBreak() })
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun TopBar(
    isDarkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onUpdate: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onUpdate,
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .height(36.dp)
                .shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = SoftViolet, spotColor = SoftViolet)
        ) {
            Text("Actualizar", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Modo oscuro",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.width(6.dp))
            Switch(
                checked = isDarkTheme,
                onCheckedChange = onDarkThemeChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MalvaPurple,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = LilacPastel
                )
            )
        }
    }
}

@Composable
private fun KawaiiStudyScene() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(186.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(168.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(LilacPastel.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
        Text("♥", color = PastelPink, fontSize = 22.sp, modifier = Modifier.offset(x = (-78).dp, y = (-58).dp))
        Text("✦", color = SoftViolet, fontSize = 20.sp, modifier = Modifier.offset(x = (86).dp, y = (-40).dp))
        Text("🐾", fontSize = 18.sp, modifier = Modifier.offset(x = (-88).dp, y = (52).dp))
        Text("✦", color = SoftViolet, fontSize = 14.sp, modifier = Modifier.offset(x = (78).dp, y = (56).dp))
        KawaiiCat()
    }
}

@Composable
private fun KawaiiCat() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(42.dp)) {
            CatEar()
            CatEar()
        }
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(WarmWhite)
                .border(2.dp, LilacPastel, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                Box(Modifier.size(11.dp).clip(CircleShape).background(DeepPurple))
                Box(Modifier.size(11.dp).clip(CircleShape).background(DeepPurple))
            }
            Text(
                "ω",
                color = MalvaPurple,
                fontSize = 16.sp,
                modifier = Modifier.offset(y = 14.dp)
            )
            Text("•", color = PastelPink, fontSize = 26.sp, modifier = Modifier.offset(x = (-30).dp, y = 12.dp))
            Text("•", color = PastelPink, fontSize = 26.sp, modifier = Modifier.offset(x = 30.dp, y = 12.dp))
        }
        Box(
            modifier = Modifier
                .width(126.dp)
                .height(56.dp)
                .shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = SoftViolet, spotColor = SoftViolet)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(LilacPastel, SoftViolet)))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("🐾", fontSize = 20.sp)
        }
    }
}

@Composable
private fun CatEar() {
    Canvas(modifier = Modifier.size(30.dp)) {
        val path = Path().apply {
            moveTo(0f, size.height)
            lineTo(size.width / 2, 0f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, WarmWhite)
        drawPath(path, LilacPastel, style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun TitleCapsule() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(LilacPastel, PastelPink.copy(alpha = 0.7f))
                )
            )
            .border(1.dp, SoftViolet.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            .padding(horizontal = 22.dp, vertical = 6.dp)
    ) {
        Text(
            "Pomodoro ♥",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun TimerCloud(timeLeft: String, phase: Phase) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(36.dp), ambientColor = SoftViolet, spotColor = SoftViolet)
            .clip(RoundedCornerShape(36.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, LilacPastel, RoundedCornerShape(36.dp))
            .padding(vertical = 18.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when (phase) {
                    Phase.FOCUS -> "🐾 Concentración"
                    Phase.BREAK -> "🐾 Descanso"
                },
                color = MalvaPurple,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = timeLeft,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 56.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
            Text("✦   ✦", color = SoftViolet, fontSize = 12.sp)
        }
        Text(
            "✦",
            color = PastelPink,
            fontSize = 16.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 10.dp)
        )
        Text(
            "♥",
            color = PastelPink,
            fontSize = 14.sp,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 10.dp)
        )
    }
}

@Composable
private fun ProgressSection(progress: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✦", color = SoftViolet, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            CustomProgressBar(progress = progress, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text("✦", color = SoftViolet, fontSize = 14.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${(progress * 100).toInt()}%",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CustomProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val value = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .height(16.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, LilacPastel, RoundedCornerShape(10.dp))
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(value)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.horizontalGradient(listOf(SoftViolet, MalvaPurple)))
                .shimmerEffect()
        )
    }
}

@Composable
fun Modifier.shimmerEffect(): Modifier = composed {
    val transition = rememberInfiniteTransition()
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ), label = ""
    )
    background(
        brush = Brush.linearGradient(
            colors = listOf(
                SoftViolet.copy(alpha = 0.85f),
                PastelPink.copy(alpha = 0.85f),
                SoftViolet.copy(alpha = 0.85f)
            ),
            start = Offset(x = translateAnim - 1000, y = 0f),
            end = Offset(x = translateAnim, y = 0f)
        )
    )
}

@Composable
private fun ActionButtons(
    isRunning: Boolean,
    onStart: () -> Unit,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ) {
        JellyButton("▶  Iniciar", onStart, enabled = !isRunning)
        JellyButton("↻  Reiniciar", onReset, enabled = true)
    }
}

@Composable
private fun JellyButton(label: String, onClick: () -> Unit, enabled: Boolean) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MalvaPurple,
            contentColor = Color.White,
            disabledContainerColor = LilacPastel.copy(alpha = 0.7f),
            disabledContentColor = DeepPurple.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .width(140.dp)
            .height(52.dp)
            .shadow(6.dp, RoundedCornerShape(28.dp), ambientColor = SoftViolet, spotColor = SoftViolet)
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SkipBreakButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PastelPink,
            contentColor = DeepPurple
        ),
        modifier = Modifier
            .height(42.dp)
            .shadow(5.dp, RoundedCornerShape(24.dp), ambientColor = SoftViolet, spotColor = SoftViolet)
    ) {
        Text("Saltar descanso ✨", fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BoxScope.KawaiiBackground() {
    Box(
        Modifier
            .size(220.dp)
            .offset(x = (-90).dp, y = (-70).dp)
            .clip(CircleShape)
            .background(SoftViolet.copy(alpha = 0.10f))
    )
    Box(
        Modifier
            .size(180.dp)
            .offset(x = 240.dp, y = 140.dp)
            .clip(CircleShape)
            .background(PastelPink.copy(alpha = 0.14f))
    )
    Text(
        "♥",
        color = PastelPink.copy(alpha = 0.5f),
        fontSize = 26.sp,
        modifier = Modifier.align(Alignment.TopEnd).padding(end = 30.dp, top = 100.dp)
    )
    Text(
        "🐾",
        color = SoftViolet.copy(alpha = 0.35f),
        fontSize = 20.sp,
        modifier = Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 150.dp)
    )
    AnimatedWave(
        color = SoftViolet.copy(alpha = 0.18f),
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .align(Alignment.BottomCenter)
    )
}

@Composable
fun AnimatedWave(
    color: Color,
    modifier: Modifier = Modifier,
    amplitude: Float = 20f,
    waveLength: Float = 200f,
    animationDurationMillis: Int = 2000
) {
    val infiniteTransition = rememberInfiniteTransition()
    val animatedOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(animationDurationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val path = Path().apply {
            moveTo(0f, height / 2)
            for (x in 0..width.toInt()) {
                val y = height / 2 + amplitude * sin(
                    2 * Math.PI * (x / waveLength) + animatedOffset
                ).toFloat()
                lineTo(x.toFloat(), y)
            }
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(path = path, color = color.copy(alpha = 0.6f))
    }
}
