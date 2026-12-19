package com.example.data

import com.example.audio.DemoSongGenerator
import com.example.model.Difficulty
import com.example.model.GameStats
import com.example.model.PlayableSong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

class SongRepository(private val songDao: SongDao) {

    val allSongs: Flow<List<PlayableSong>> =
        songDao.observeAllSongs().map { list -> list.map { it.toPlayableSong() } }

    suspend fun ensureDemoSongsSeeded() {
        for (demo in DemoSongGenerator.DEMOS) {
            val uriKey = "demo://${demo.key}"
            if (songDao.getSongByUri(uriKey) == null) {
                songDao.insertSong(
                    SongEntity(
                        uriString = uriKey,
                        title = demo.title,
                        artist = demo.artist,
                        durationMs = demo.durationMs,
                        bpm = demo.bpm,
                        isDemo = true,
                        demoKey = demo.key,
                        addedAt = 0L
                    )
                )
            }
        }
    }

    suspend fun upsertImportedSong(
        uriString: String,
        title: String,
        artist: String,
        durationMs: Long
    ): PlayableSong {
        val existing = songDao.getSongByUri(uriString)
        if (existing != null) {
            val updated = existing.copy(
                title = title,
                artist = artist,
                durationMs = if (durationMs > 0L) durationMs else existing.durationMs,
                lastPlayedAt = System.currentTimeMillis()
            )
            songDao.updateSong(updated)
            return updated.toPlayableSong()
        }
        val entity = SongEntity(
            uriString = uriString,
            title = title,
            artist = artist,
            durationMs = durationMs,
            isDemo = false,
            lastPlayedAt = System.currentTimeMillis()
        )
        val newId = songDao.insertSong(entity)
        return (songDao.getSongById(newId) ?: entity.copy(id = newId)).toPlayableSong()
    }

    suspend fun updateBpm(songId: Long, bpm: Int, durationMs: Long) {
        val entity = songDao.getSongById(songId) ?: return
        songDao.updateSong(
            entity.copy(
                bpm = bpm,
                durationMs = if (durationMs > 0L) durationMs else entity.durationMs
            )
        )
    }

    suspend fun recordResult(
        songId: Long,
        difficulty: Difficulty,
        stats: GameStats
    ): Boolean {
        val entity = songDao.getSongById(songId) ?: return false
        val previousBest = when (difficulty) {
            Difficulty.EASY -> entity.bestScoreEasy
            Difficulty.NORMAL -> entity.bestScoreNormal
            Difficulty.HARD -> entity.bestScoreHard
        }
        val isNewRecord = stats.score > previousBest
        val updated = entity.copy(
            bestScoreEasy = if (difficulty == Difficulty.EASY) max(entity.bestScoreEasy, stats.score) else entity.bestScoreEasy,
            bestScoreNormal = if (difficulty == Difficulty.NORMAL) max(entity.bestScoreNormal, stats.score) else entity.bestScoreNormal,
            bestScoreHard = if (difficulty == Difficulty.HARD) max(entity.bestScoreHard, stats.score) else entity.bestScoreHard,
            bestAccuracy = max(entity.bestAccuracy, stats.accuracy),
            bestGrade = if (stats.score >= previousBest || entity.bestGrade.isBlank()) stats.grade.symbol else entity.bestGrade,
            bestCombo = max(entity.bestCombo, stats.maxCombo),
            playCount = entity.playCount + 1,
            lastPlayedAt = System.currentTimeMillis()
        )
        songDao.updateSong(updated)
        return isNewRecord
    }

    suspend fun deleteSong(songId: Long) {
        songDao.deleteSongById(songId)
    }
}
