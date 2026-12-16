package com.trovelab.puddingdock

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.trovelab.puddingdock.demo.PuddingDemo
import com.trovelab.puddingdock.ui.theme.PuddingDockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkTheme by rememberSaveable { mutableStateOf(systemDark) }
            var dynamicColor by rememberSaveable { mutableStateOf(false) }
            PuddingDockTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor,
            ) {
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as Activity).window
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !darkTheme
                        controller.isAppearanceLightNavigationBars = !darkTheme
                    }
                }
                PuddingDemo(
                    darkTheme = darkTheme,
                    onDarkThemeChange = { darkTheme = it },
                    dynamicColor = dynamicColor,
                    onDynamicColorChange = { dynamicColor = it },
                )
            }
        }
    }
}
