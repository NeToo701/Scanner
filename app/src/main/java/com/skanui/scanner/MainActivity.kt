package com.skanui.scanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skanui.scanner.ui.AppNavHost
import com.skanui.scanner.ui.theme.SkanuiTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val settingsRepository = skanui.settings
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            SkanuiTheme(mode = settings.theme) {
                AppNavHost()
            }
        }
    }
}
