package com.bpareja.pomodorotec.wear.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Text
import com.bpareja.pomodorotec.wear.presentation.viewmodel.WearPomodoroViewModel

private val FocusColor = Color(0xFFE53935)
private val BreakColor = Color(0xFF43A047)

@Composable
fun WearPomodoroScreen(viewModel: WearPomodoroViewModel) {
    val hasPhoneState by viewModel.hasPhoneState.observeAsState(false)
    val phase by viewModel.phase.observeAsState(WearPomodoroViewModel.PHASE_FOCUS)
    val isRunning by viewModel.isRunning.observeAsState(false)
    val timeLeft by viewModel.timeLeft.observeAsState("25:00")
    val progress by viewModel.progress.observeAsState(0f)
    val completed by viewModel.completedPomodoros.observeAsState(0)

    if (!hasPhoneState) {
        WaitingForPhone()
        return
    }

    val isFocus = phase == WearPomodoroViewModel.PHASE_FOCUS
    val phaseColor = if (isFocus) FocusColor else BreakColor

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Anillo de progreso alrededor de la pantalla redonda
        CircularProgressIndicator(
            progress = progress,
            modifier = Modifier.fillMaxSize().padding(4.dp),
            indicatorColor = phaseColor,
            trackColor = phaseColor.copy(alpha = 0.2f),
            strokeWidth = 6.dp
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isFocus) "🎯 Concentración" else "☕ Descanso",
                color = phaseColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = timeLeft,
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isRunning) "🍅 x$completed" else "⏸ En pausa · 🍅 x$completed",
                color = Color.LightGray,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Terminar / reiniciar
                Button(
                    onClick = { viewModel.onReset() },
                    modifier = Modifier.size(ButtonDefaults.SmallButtonSize),
                    colors = ButtonDefaults.secondaryButtonColors()
                ) { Text("⏹") }

                // Iniciar / pausar / reanudar
                Button(
                    onClick = { viewModel.onPrimaryAction() },
                    modifier = Modifier.size(ButtonDefaults.DefaultButtonSize),
                    colors = ButtonDefaults.buttonColors(backgroundColor = phaseColor)
                ) { Text(if (isRunning) "⏸" else "▶", fontSize = 20.sp) }

                // Saltar descanso (solo en la fase de descanso)
                if (!isFocus) {
                    Button(
                        onClick = { viewModel.onSkipBreak() },
                        modifier = Modifier.size(ButtonDefaults.SmallButtonSize),
                        colors = ButtonDefaults.secondaryButtonColors()
                    ) { Text("⏭") }
                }
            }
        }
    }
}

/** Se muestra hasta que llegue el primer estado del teléfono. */
@Composable
private fun WaitingForPhone() {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "📱 Abre PomodoroTec en tu teléfono para controlarlo desde aquí",
            textAlign = TextAlign.Center,
            color = Color.LightGray,
            fontSize = 14.sp
        )
    }
}
