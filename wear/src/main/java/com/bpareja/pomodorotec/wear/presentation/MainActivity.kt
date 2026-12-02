package com.bpareja.pomodorotec.wear.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bpareja.pomodorotec.wear.presentation.theme.PomodoroTecTheme
import com.bpareja.pomodorotec.wear.presentation.ui.WearPomodoroScreen
import com.bpareja.pomodorotec.wear.presentation.viewmodel.WearPomodoroViewModel

class MainActivity : ComponentActivity() {

    // AndroidViewModel: se crea con la fábrica por defecto y recibe el Application
    private val viewModel: WearPomodoroViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContent {
            WearApp(viewModel)
        }
    }
}

@Composable
fun WearApp(viewModel: WearPomodoroViewModel) {
    PomodoroTecTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            WearPomodoroScreen(viewModel = viewModel)
        }
    }
}
