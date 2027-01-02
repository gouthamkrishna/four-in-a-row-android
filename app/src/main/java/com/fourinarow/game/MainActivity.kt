package com.fourinarow.game

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fourinarow.game.playgames.PlayGamesManager
import com.fourinarow.game.ui.FourInARowScreen
import com.fourinarow.game.ui.GameViewModel
import com.fourinarow.game.ui.ThemePreference
import com.fourinarow.game.ui.theme.FourInARowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: GameViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (uiState.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            // Check automatic Google Play Games Services v2 authentication on launch
            LaunchedEffect(Unit) {
                PlayGamesManager.checkAuthentication(this@MainActivity) { pgState ->
                    viewModel.onUpdatePlayGamesState(pgState)
                }
            }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            FourInARowTheme(darkTheme = useDarkTheme) {
                FourInARowScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPlayGamesSignIn = {
                        viewModel.onSetPlayGamesDialogVisible(false)
                        PlayGamesManager.signIn(this@MainActivity) { pgState ->
                            viewModel.onUpdatePlayGamesState(pgState)
                        }
                    }
                )
            }
        }
    }
}
