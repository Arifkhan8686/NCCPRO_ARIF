package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.local.StudioPreferences
import com.example.ui.navigation.NccProAppShell
import com.example.ui.theme.LocalNccProPalette
import com.example.ui.theme.NccProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val app = applicationContext as NccProApplication
        setContent {
            val preferences by app.preferencesDataStore.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = StudioPreferences(),
            )
            NccProTheme(
                themeMode = preferences.themeMode,
                accentColor = preferences.accentColor,
            ) {
                val isLight = LocalNccProPalette.current.isLight
                LaunchedEffect(isLight) {
                    if (isLight) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        )
                    }
                }
                NccProAppShell()
            }
        }
    }
}
