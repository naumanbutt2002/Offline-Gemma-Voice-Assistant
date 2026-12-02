package io.github.naumanbutt2002.offlineassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.naumanbutt2002.offlineassistant.ui.ChatScreen
import io.github.naumanbutt2002.offlineassistant.ui.theme.OfflineAssistantTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            OfflineAssistantTheme {
                ChatScreen()
            }
        }
    }
}
