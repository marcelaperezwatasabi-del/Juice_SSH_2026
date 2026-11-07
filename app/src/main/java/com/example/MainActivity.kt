package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.preferences.AppThemeMode
import com.example.ui.screens.DeckScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TermuxDeckTheme
import com.example.ui.viewmodel.DeckViewModel

enum class TermuxDeckScreen {
    DECK,
    SETTINGS,
    HISTORY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: DeckViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.DARK)

            TermuxDeckTheme(themeMode = themeMode) {
                TermuxDeckApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun TermuxDeckApp(
    viewModel: DeckViewModel,
    modifier: Modifier = Modifier
) {
    var currentScreen by rememberSaveable { mutableStateOf(TermuxDeckScreen.DECK) }

    Crossfade(
        targetState = currentScreen,
        modifier = modifier.fillMaxSize(),
        label = "screen_transition"
    ) { screen ->
        when (screen) {
            TermuxDeckScreen.DECK -> {
                DeckScreen(
                    viewModel = viewModel,
                    onNavigateToSettings = { currentScreen = TermuxDeckScreen.SETTINGS },
                    onNavigateToHistory = { currentScreen = TermuxDeckScreen.HISTORY }
                )
            }
            TermuxDeckScreen.SETTINGS -> {
                BackHandler {
                    currentScreen = TermuxDeckScreen.DECK
                }
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { currentScreen = TermuxDeckScreen.DECK }
                )
            }
            TermuxDeckScreen.HISTORY -> {
                BackHandler {
                    currentScreen = TermuxDeckScreen.DECK
                }
                HistoryScreen(
                    viewModel = viewModel,
                    onNavigateBack = { currentScreen = TermuxDeckScreen.DECK }
                )
            }
        }
    }
}
