package com.example

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioBeatAnalyzer
import com.example.audio.DemoSongGenerator
import com.example.data.RhythmPianoDatabase
import com.example.data.SettingsRepository
import com.example.data.SongRepository
import com.example.model.BeatMap
import com.example.model.Difficulty
import com.example.model.GameResult
import com.example.model.GameSettings
import com.example.model.GameStats
import com.example.model.PlayableSong
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class AppDestination {
    data object Home : AppDestination()
    data class Analyzing(
        val song: PlayableSong,
        val difficulty: Difficulty,
        val progress: Float
    ) : AppDestination()
    data class Playing(
        val song: PlayableSong,
        val audioUri: Uri,
        val beatMap: BeatMap,
        val difficulty: Difficulty,
        val sessionId: Long
    ) : AppDestination()
    data class Results(
        val result: GameResult.Finished
    ) : AppDestination()
}

class RhythmViewModel(application: Application) : AndroidViewModel(application) {

    private val db = RhythmPianoDatabase.getInstance(application)
    private val songRepository = SongRepository(db.songDao())
    private val settingsRepository = SettingsRepository(application)

    val songs: StateFlow<List<PlayableSong>> = songRepository.allSongs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settings: StateFlow<GameSettings> = settingsRepository.settings

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Home)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private var analyzeJob: Job? = null
    private var sessionCounter = 0L

    init {
        viewModelScope.launch {
            songRepository.ensureDemoSongsSeeded()
        }
    }

    fun openSettings() {
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        settingsRepository.update(transform)
    }

    fun setDifficulty(difficulty: Difficulty) {
        settingsRepository.update { it.copy(difficulty = difficulty) }
    }

    fun onAudioFilePicked(uri: Uri) {
        val ctx = getApplication<Application>()
        try {
            ctx.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Some providers don't support persistable permissions; still playable this session
        }

        val displayName = resolveDisplayName(uri)
        viewModelScope.launch {
            try {
                val metadata = AudioBeatAnalyzer.extractMetadata(ctx, uri, displayName)
                val savedSong = songRepository.upsertImportedSong(
                    uriString = uri.toString(),
                    title = metadata.title,
                    artist = metadata.artist,
                    durationMs = metadata.durationMs
                )
                startSong(savedSong)
            } catch (_: Exception) {
                _errorMessage.value = ctx.getString(R.string.error_load_audio)
            }
        }
    }

    fun startSong(song: PlayableSong, difficulty: Difficulty = settings.value.difficulty) {
        analyzeJob?.cancel()
        _destination.value = AppDestination.Analyzing(song, difficulty, 0f)

        val ctx = getApplication<Application>()
        analyzeJob = viewModelScope.launch {
            try {
                val audioUri = if (song.isDemo && song.demoKey != null) {
                    val file = DemoSongGenerator.getOrCreateDemoFile(ctx, song.demoKey)
                    Uri.fromFile(file)
                } else {
                    Uri.parse(song.uriString)
                }

                val beatMap = AudioBeatAnalyzer.analyzeAudio(
                    context = ctx,
                    uri = audioUri,
                    difficulty = difficulty,
                    onProgress = { progress ->
                        val current = _destination.value
                        if (current is AppDestination.Analyzing && current.song.id == song.id) {
                            _destination.value = current.copy(progress = progress)
                        }
                    }
                )

                songRepository.updateBpm(song.id, beatMap.bpm, beatMap.durationMs)
                val updatedSong = song.copy(
                    bpm = beatMap.bpm,
                    durationMs = if (beatMap.durationMs > 0L) beatMap.durationMs else song.durationMs
                )

                sessionCounter++
                _destination.value = AppDestination.Playing(
                    song = updatedSong,
                    audioUri = audioUri,
                    beatMap = beatMap,
                    difficulty = difficulty,
                    sessionId = sessionCounter
                )
            } catch (_: Exception) {
                _errorMessage.value = ctx.getString(R.string.error_load_audio)
                _destination.value = AppDestination.Home
            }
        }
    }

    fun restartCurrentGame() {
        val current = _destination.value
        when (current) {
            is AppDestination.Playing -> {
                sessionCounter++
                _destination.value = current.copy(sessionId = sessionCounter)
            }
            is AppDestination.Results -> {
                startSong(current.result.song, current.result.difficulty)
            }
            else -> Unit
        }
    }

    fun onGameFinished(song: PlayableSong, difficulty: Difficulty, beatMap: BeatMap, stats: GameStats) {
        viewModelScope.launch {
            val isNewRecord = songRepository.recordResult(song.id, difficulty, stats)
            _destination.value = AppDestination.Results(
                GameResult.Finished(
                    song = song,
                    difficulty = difficulty,
                    stats = stats,
                    isNewRecord = isNewRecord,
                    totalNotes = beatMap.totalNotes,
                    totalHolds = beatMap.holdNotesCount
                )
            )
        }
    }

    fun navigateHome() {
        analyzeJob?.cancel()
        _destination.value = AppDestination.Home
    }

    fun deleteSong(song: PlayableSong) {
        if (song.isDemo) return
        viewModelScope.launch {
            songRepository.deleteSong(song.id)
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        val ctx = getApplication<Application>()
        return try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0) ?: "track.mp3"
                    } else {
                        "track.mp3"
                    }
                } ?: uri.lastPathSegment ?: "track.mp3"
        } catch (_: Exception) {
            uri.lastPathSegment ?: "track.mp3"
        }
    }

    override fun onCleared() {
        super.onCleared()
        analyzeJob?.cancel()
    }
}
