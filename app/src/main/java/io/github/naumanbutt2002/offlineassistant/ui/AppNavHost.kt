package io.github.naumanbutt2002.offlineassistant.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.naumanbutt2002.offlineassistant.chat.ChatViewModel
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.ui.chat.ChatScreen
import io.github.naumanbutt2002.offlineassistant.ui.firstrun.FirstRunScreen
import io.github.naumanbutt2002.offlineassistant.ui.settings.LicensesScreen
import io.github.naumanbutt2002.offlineassistant.ui.settings.SettingsScreen

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val LICENSES = "licenses"
}

/**
 * Home shows the chat once a model is ready, and the first-run flow (welcome, import, loading,
 * load error) otherwise. Settings and licences are full screens on top.
 */
@Composable
fun AppNavHost(viewModel: ChatViewModel) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsStateWithLifecycle()

    NavHost(navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            val openSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } }
            if (state.modelState is ModelState.Ready && state.import == null) {
                ChatScreen(state = state, viewModel = viewModel, onOpenSettings = openSettings)
            } else {
                FirstRunScreen(state = state, viewModel = viewModel, onOpenSettings = openSettings)
            }
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                state = state,
                viewModel = viewModel,
                // dropUnlessResumed: a second tap during the exit animation must not pop Home too.
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenLicenses = { navController.navigate(Routes.LICENSES) { launchSingleTop = true } },
                // Import progress is shown full screen on Home.
                onImportStarted = { navController.popBackStack(Routes.HOME, inclusive = false) },
            )
        }
        composable(Routes.LICENSES) {
            LicensesScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }
    }
}
