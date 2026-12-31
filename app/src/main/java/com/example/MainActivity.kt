package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.ThreatLensApp
import com.example.ui.theme.ThreatLensTheme
import com.example.ui.viewmodel.AppContainer
import com.example.ui.viewmodel.ThreatLensViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        val container = AppContainer(applicationContext)

        setContent {
            ThreatLensTheme {
                val threatViewModel: ThreatLensViewModel = viewModel(
                    factory = ThreatLensViewModel.factory(container)
                )
                ThreatLensApp(viewModel = threatViewModel)
            }
        }
    }
}
