package com.example.model

import com.example.ui.theme.NotePalette

enum class Difficulty(
    val id: String,
    val labelRu: String,
    val minGapMs: Long,
    val onsetThreshold: Float,
    val chordChance: Float,
    val holdChance: Float,
    val baseScrollMs: Long,
    val maxNotesPerSecond: Float
) {
    EASY(
        id = "easy",
        labelRu = "Лёгкий",
        minGapMs = 360L,
        onsetThreshold = 1.48f,
        chordChance = 0.0f,
        holdChance = 0.28f,
        baseScrollMs = 1500L,
        maxNotesPerSecond = 2.6f
    ),
    NORMAL(
        id = "normal",
        labelRu = "Средний",
        minGapMs = 225L,
        onsetThreshold = 1.28f,
        chordChance = 0.14f,
        holdChance = 0.34f,
        baseScrollMs = 1150L,
        maxNotesPerSecond = 4.2f
    ),
    HARD(
        id = "hard",
        labelRu = "Сложный",
        minGapMs = 145L,
        onsetThreshold = 1.12f,
        chordChance = 0.26f,
        holdChance = 0.30f,
        baseScrollMs = 920L,
        maxNotesPerSecond = 6.2f
    );

    companion object {
        fun fromId(id: String): Difficulty = entries.find { it.id == id } ?: NORMAL
    }
}

enum class NoteState {
    UPCOMING,
    HOLDING,
    HIT,
    MISSED,
    HOLD_BROKEN
}

data class Note(
    val id: Int,
    val lane: Int, // 0..3
    val timeMs: Long,
    val durationMs: Long = 0L, // > 0 means Hold note
    val strength: Float = 0.5f, // 0..1 visual intensity
    var state: NoteState = NoteState.UPCOMING,
    var holdProgressMs: Long = 0L,
    var lastTickMs: Long = 0L
) {
    val isHold: Boolean get() = durationMs >= 260L
    val endTimeMs: Long get() = timeMs + durationMs
}

data class BeatMap(
    val notes: List<Note>,
    val durationMs: Long,
    val bpm: Int,
    val energyEnvelope: FloatArray, // sampled every envelopeStepMs
    val envelopeStepMs: Long = 50L,
    val beatTimesMs: List<Long> = emptyList()
) {
    val totalNotes: Int get() = notes.size
    val holdNotesCount: Int get() = notes.count { it.isHold }

    fun energyAt(timeMs: Long): Float {
        if (energyEnvelope.isEmpty() || timeMs < 0L) return 0f
        val idx = (timeMs / envelopeStepMs).toInt()
        if (idx >= energyEnvelope.size) return 0f
        return energyEnvelope[idx]
    }
}

enum class Judgment(val labelRu: String, val points: Int, val accuracyWeight: Float) {
    PERFECT("ИДЕАЛЬНО", 300, 1.0f),
    GREAT("ОТЛИЧНО", 200, 0.78f),
    GOOD("ХОРОШО", 100, 0.45f),
    MISS("МИМО", 0, 0.0f),
    HOLD_COMPLETE("ЗАЖАТИЕ!", 250, 1.0f)
}

enum class Grade(val symbol: String, val titleRu: String) {
    S("S", "Виртуоз"),
    A("A", "Блестяще"),
    B("B", "Хорошо"),
    C("C", "Неплохо"),
    D("D", "Ещё попытка");

    companion object {
        fun fromAccuracy(accuracy: Float): Grade = when {
            accuracy >= 94f -> S
            accuracy >= 85f -> A
            accuracy >= 72f -> B
            accuracy >= 55f -> C
            else -> D
        }
    }
}

data class GameStats(
    val score: Long = 0L,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val perfectCount: Int = 0,
    val greatCount: Int = 0,
    val goodCount: Int = 0,
    val missCount: Int = 0,
    val holdsCompleted: Int = 0,
    val totalJudged: Int = 0,
    val weightedAccuracySum: Float = 0f,
    val health: Float = 1.0f // 0..1 visual flow meter
) {
    val multiplier: Int
        get() = when {
            combo >= 50 -> 4
            combo >= 25 -> 3
            combo >= 10 -> 2
            else -> 1
        }

    val accuracy: Float
        get() = if (totalJudged == 0) 100f else (weightedAccuracySum / totalJudged * 100f).coerceIn(0f, 100f)

    val grade: Grade get() = Grade.fromAccuracy(accuracy)
}

data class GameSettings(
    val difficulty: Difficulty = Difficulty.NORMAL,
    val speedMultiplier: Float = 1.0f, // 0.7..1.6
    val audioOffsetMs: Int = 0, // -200..200
    val palette: NotePalette = NotePalette.NEON,
    val hapticsEnabled: Boolean = true,
    val screenShakeEnabled: Boolean = true,
    val hitSoundEnabled: Boolean = false,
    val keyHintsEnabled: Boolean = true
)

data class SongMetadata(
    val title: String,
    val artist: String,
    val durationMs: Long
)

data class PlayableSong(
    val id: Long,
    val uriString: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val bpm: Int,
    val isDemo: Boolean,
    val demoKey: String? = null,
    val bestScoreEasy: Long = 0L,
    val bestScoreNormal: Long = 0L,
    val bestScoreHard: Long = 0L,
    val bestAccuracy: Float = 0f,
    val bestGrade: String = "",
    val bestCombo: Int = 0,
    val playCount: Int = 0
) {
    fun bestScoreFor(difficulty: Difficulty): Long = when (difficulty) {
        Difficulty.EASY -> bestScoreEasy
        Difficulty.NORMAL -> bestScoreNormal
        Difficulty.HARD -> bestScoreHard
    }
}

sealed class GameResult {
    data class Finished(
        val song: PlayableSong,
        val difficulty: Difficulty,
        val stats: GameStats,
        val isNewRecord: Boolean,
        val totalNotes: Int,
        val totalHolds: Int
    ) : GameResult()
}
