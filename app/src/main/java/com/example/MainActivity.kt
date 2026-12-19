package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AnalyzingScreen
import com.example.ui.GameScreen
import com.example.ui.HomeScreen
import com.example.ui.ResultsScreen
import com.example.ui.SettingsSheet
import com.example.ui.theme.RhythmPianoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            RhythmPianoTheme {
                val vm: RhythmViewModel = viewModel()
                val destination by vm.destination.collectAsStateWithLifecycle()
                val songs by vm.songs.collectAsStateWithLifecycle()
                val settings by vm.settings.collectAsStateWithLifecycle()
                val showSettings by vm.showSettings.collectAsStateWithLifecycle()
                val errorMessage by vm.errorMessage.collectAsStateWithLifecycle()

                val snackbarHostState = remember { SnackbarHostState() }

                val audioPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        vm.onAudioFilePicked(uri)
                    }
                }

                val launchMp3Picker = {
                    audioPicker.launch(arrayOf("audio/mpeg", "audio/*"))
                }

                LaunchedEffect(errorMessage) {
                    val msg = errorMessage
                    if (msg != null) {
                        snackbarHostState.showSnackbar(msg)
                        vm.clearError()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = destination,
                        animationSpec = tween(260),
                        label = "screenTransition"
                    ) { dest ->
                        when (dest) {
                            is AppDestination.Home -> {
                                HomeScreen(
                                    songs = songs,
                                    selectedDifficulty = settings.difficulty,
                                    palette = settings.palette,
                                    onSelectDifficulty = vm::setDifficulty,
                                    onPickMp3 = launchMp3Picker,
                                    onPlaySong = { vm.startSong(it) },
                                    onDeleteSong = vm::deleteSong,
                                    onOpenSettings = vm::openSettings
                                )
                            }
                            is AppDestination.Analyzing -> {
                                AnalyzingScreen(
                                    song = dest.song,
                                    difficulty = dest.difficulty,
                                    progress = dest.progress,
                                    palette = settings.palette,
                                    onCancel = vm::navigateHome
                                )
                            }
                            is AppDestination.Playing -> {
                                GameScreen(
                                    song = dest.song,
                                    audioUri = dest.audioUri,
                                    beatMap = dest.beatMap,
                                    difficulty = dest.difficulty,
                                    sessionId = dest.sessionId,
                                    settings = settings,
                                    onFinished = { stats ->
                                        vm.onGameFinished(dest.song, dest.difficulty, dest.beatMap, stats)
                                    },
                                    onRestart = vm::restartCurrentGame,
                                    onExit = vm::navigateHome
                                )
                            }
                            is AppDestination.Results -> {
                                ResultsScreen(
                                    result = dest.result,
                                    palette = settings.palette,
                                    onReplay = vm::restartCurrentGame,
                                    onHome = vm::navigateHome,
                                    onPickAnotherMp3 = launchMp3Picker
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp)
                    )
                }

                if (showSettings) {
                    SettingsSheet(
                        settings = settings,
                        onUpdateSettings = vm::updateSettings,
                        onDismiss = vm::closeSettings
                    )
                }
            }
        }
    }
}
