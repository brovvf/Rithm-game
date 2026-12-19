package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.PlayableSong

@Entity(
    tableName = "songs",
    indices = [Index(value = ["uriString"], unique = true)]
)
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uriString: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val bpm: Int = 0,
    val isDemo: Boolean = false,
    val demoKey: String? = null,
    val bestScoreEasy: Long = 0L,
    val bestScoreNormal: Long = 0L,
    val bestScoreHard: Long = 0L,
    val bestAccuracy: Float = 0f,
    val bestGrade: String = "",
    val bestCombo: Int = 0,
    val playCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L
) {
    fun toPlayableSong(): PlayableSong = PlayableSong(
        id = id,
        uriString = uriString,
        title = title,
        artist = artist,
        durationMs = durationMs,
        bpm = bpm,
        isDemo = isDemo,
        demoKey = demoKey,
        bestScoreEasy = bestScoreEasy,
        bestScoreNormal = bestScoreNormal,
        bestScoreHard = bestScoreHard,
        bestAccuracy = bestAccuracy,
        bestGrade = bestGrade,
        bestCombo = bestCombo,
        playCount = playCount
    )
}
