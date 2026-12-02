package io.github.naumanbutt2002.offlineassistant

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.naumanbutt2002.offlineassistant.chat.ChatViewModel
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.ui.AppNavHost
import io.github.naumanbutt2002.offlineassistant.ui.theme.OfflineAssistantTheme
import io.github.naumanbutt2002.offlineassistant.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {

    private val viewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash only while the model folders are scanned (a few ms), never while loading.
        installSplashScreen().setKeepOnScreenCondition { viewModel.state.value.modelState == ModelState.Scanning }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val dark = when (state.appearance.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // System bar icons follow the app's theme, which can differ from the phone's.
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            OfflineAssistantTheme(
                themeMode = state.appearance.themeMode,
                wallpaperColors = state.appearance.wallpaperColors,
            ) {
                AppNavHost(viewModel)
            }
        }
    }
}
