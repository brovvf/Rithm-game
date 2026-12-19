package com.example.data

import android.content.Context
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.ui.theme.NotePalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("rhythm_piano_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private fun load(): GameSettings = GameSettings(
        difficulty = Difficulty.fromId(prefs.getString(KEY_DIFFICULTY, Difficulty.NORMAL.id) ?: Difficulty.NORMAL.id),
        speedMultiplier = prefs.getFloat(KEY_SPEED, 1.0f).coerceIn(0.7f, 1.6f),
        audioOffsetMs = prefs.getInt(KEY_OFFSET, 0).coerceIn(-200, 200),
        palette = NotePalette.fromId(prefs.getString(KEY_PALETTE, NotePalette.NEON.id) ?: NotePalette.NEON.id),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        screenShakeEnabled = prefs.getBoolean(KEY_SHAKE, true),
        hitSoundEnabled = prefs.getBoolean(KEY_HIT_SOUND, false),
        keyHintsEnabled = prefs.getBoolean(KEY_HINTS, true)
    )

    fun update(transform: (GameSettings) -> GameSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_DIFFICULTY, next.difficulty.id)
            .putFloat(KEY_SPEED, next.speedMultiplier)
            .putInt(KEY_OFFSET, next.audioOffsetMs)
            .putString(KEY_PALETTE, next.palette.id)
            .putBoolean(KEY_HAPTICS, next.hapticsEnabled)
            .putBoolean(KEY_SHAKE, next.screenShakeEnabled)
            .putBoolean(KEY_HIT_SOUND, next.hitSoundEnabled)
            .putBoolean(KEY_HINTS, next.keyHintsEnabled)
            .apply()
    }

    private companion object {
        const val KEY_DIFFICULTY = "difficulty"
        const val KEY_SPEED = "speed_multiplier"
        const val KEY_OFFSET = "audio_offset_ms"
        const val KEY_PALETTE = "note_palette"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_SHAKE = "screen_shake_enabled"
        const val KEY_HIT_SOUND = "hit_sound_enabled"
        const val KEY_HINTS = "key_hints_enabled"
    }
}
