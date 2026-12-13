package com.nutrice.pos

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nutrice.pos.ui.AppShell
import com.nutrice.pos.ui.StartupOpening
import com.nutrice.pos.ui.theme.NutriceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // white status bar icons in light and dark mode: every screen's top is purple
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            NutriceTheme {
                StartupOpening(freshLaunch = savedInstanceState == null) {
                    AppShell()
                }
            }
        }
    }
}
