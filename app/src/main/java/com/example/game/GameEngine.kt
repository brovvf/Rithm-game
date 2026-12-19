package com.example.game

import com.example.model.BeatMap
import com.example.model.Difficulty
import com.example.model.GameStats
import com.example.model.Judgment
import com.example.model.Note
import com.example.model.NoteState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var x: Float, // normalized 0..1 across canvas width
    var y: Float, // normalized 0..1 across canvas height
    var vx: Float,
    var vy: Float,
    var size: Float, // dp-equivalent factor
    var life: Float, // 0..1
    var maxLife: Float,
    var lane: Int,
    var isDiamond: Boolean = false,
    var isGold: Boolean = false
)

data class Shockwave(
    var lane: Int,
    var progress: Float = 0f, // 0..1
    var speed: Float = 2.6f,
    var isPerfect: Boolean = false,
    var isHoldBurst: Boolean = false
)

data class FloatingJudgment(
    var text: String,
    var lane: Int,
    var age: Float = 0f,
    var maxAge: Float = 0.62f,
    var judgment: Judgment
)

data class SpeedLine(
    var x: Float,
    var y: Float,
    var length: Float,
    var speed: Float,
    var alpha: Float
)

data class EngineCallbacks(
    val onHitFeedback: (lane: Int, judgment: Judgment, isHoldTail: Boolean) -> Unit = { _, _, _ -> },
    val onStatsChanged: (GameStats) -> Unit = {},
    val onSongFinished: (GameStats) -> Unit = {}
)

/**
 * Pure Kotlin real-time 4-key vertical rhythm engine.
 * Handles multi-touch press/release, hold-note progress & tick scoring,
 * timing windows, particles, shockwaves, floating judgments, fever & shake.
 */
class GameEngine(
    val beatMap: BeatMap,
    val difficulty: Difficulty,
    private val callbacks: EngineCallbacks = EngineCallbacks()
) {
    // Timing windows (ms)
    private val perfectWindowMs = 75L
    private val greatWindowMs = 140L
    private val goodWindowMs = 205L
    private val missAfterMs = 225L
    private val holdTickIntervalMs = 55L
    private val holdTickPoints = 18

    // Clone notes fresh for this session so retries always start clean
    val notes: List<Note> = beatMap.notes.map {
        it.copy(state = NoteState.UPCOMING, holdProgressMs = 0L, lastTickMs = 0L)
    }

    var stats: GameStats = GameStats()
        private set

    // Lane input state
    val lanePressed = BooleanArray(4)
    val lanePressFlash = FloatArray(4) // 0..1 decaying glow
    val laneKeyDepth = FloatArray(4) // 0..1 physical depression animation
    private val laneHoldPointers = Array<MutableSet<Long>>(4) { mutableSetOf() }
    private val pointerToHoldNote = HashMap<Long, Note>()
    private val pointerToLane = HashMap<Long, Int>()

    // Visual effects pools
    val particles = ArrayList<Particle>(180)
    val shockwaves = ArrayList<Shockwave>(24)
    val judgments = ArrayList<FloatingJudgment>(12)
    val speedLines = ArrayList<SpeedLine>(20)

    var shakeIntensity: Float = 0f
        private set
    var comboBounce: Float = 0f
        private set
    var ambientEnergy: Float = 0f
        private set
    var feverIntensity: Float = 0f
        private set
    var missVignette: Float = 0f
        private set
    var hitLineYNorm: Float = 0.84f

    var songTimeMs: Long = 0L
        private set
    var elapsedVisualSec: Float = 0f
        private set
    var isFinished: Boolean = false
        private set

    private var lastHitSparkAccum = FloatArray(4)
    private var nextMissScanIdx = 0
    private val rng = Random(System.currentTimeMillis())

    init {
        repeat(16) {
            speedLines.add(
                SpeedLine(
                    x = rng.nextFloat(),
                    y = rng.nextFloat(),
                    length = 0.06f + rng.nextFloat() * 0.14f,
                    speed = 0.9f + rng.nextFloat() * 1.1f,
                    alpha = 0.15f + rng.nextFloat() * 0.35f
                )
            )
        }
    }

    fun onPointerDown(pointerId: Long, lane: Int, currentSongMs: Long) {
        if (lane !in 0..3 || isFinished) return
        pointerToLane[pointerId] = lane
        laneHoldPointers[lane].add(pointerId)
        lanePressed[lane] = true
        lanePressFlash[lane] = 1.0f

        // Find closest upcoming hittable note in this lane
        val candidate = findBestNoteInLane(lane, currentSongMs) ?: return
        val delta = abs(candidate.timeMs - currentSongMs)
        val judgment = when {
            delta <= perfectWindowMs -> Judgment.PERFECT
            delta <= greatWindowMs -> Judgment.GREAT
            delta <= goodWindowMs -> Judgment.GOOD
            else -> return
        }

        if (candidate.isHold) {
            candidate.state = NoteState.HOLDING
            candidate.holdProgressMs = max(0L, currentSongMs - candidate.timeMs)
            candidate.lastTickMs = currentSongMs
            pointerToHoldNote[pointerId] = candidate
            recordJudgment(judgment, lane, isHoldTail = false, isHoldStart = true)
            spawnHitBurst(lane, judgment, intense = true)
        } else {
            candidate.state = NoteState.HIT
            recordJudgment(judgment, lane, isHoldTail = false, isHoldStart = false)
            spawnHitBurst(lane, judgment, intense = judgment == Judgment.PERFECT)
        }
    }

    fun onPointerMove(pointerId: Long, newLane: Int) {
        val oldLane = pointerToLane[pointerId] ?: return
        // If finger is actively holding a hold note, keep it gracefully locked unless moved > 1 lane away
        val heldNote = pointerToHoldNote[pointerId]
        if (heldNote != null) {
            if (abs(newLane - heldNote.lane) >= 2) {
                releaseHold(pointerId, heldNote, songTimeMs)
            }
            return
        }
        if (newLane in 0..3 && newLane != oldLane) {
            laneHoldPointers[oldLane].remove(pointerId)
            lanePressed[oldLane] = laneHoldPointers[oldLane].isNotEmpty()
            laneHoldPointers[newLane].add(pointerId)
            lanePressed[newLane] = true
            pointerToLane[pointerId] = newLane
        }
    }

    fun onPointerUp(pointerId: Long, currentSongMs: Long) {
        val lane = pointerToLane.remove(pointerId)
        if (lane != null && lane in 0..3) {
            laneHoldPointers[lane].remove(pointerId)
            lanePressed[lane] = laneHoldPointers[lane].isNotEmpty()
        }
        val heldNote = pointerToHoldNote.remove(pointerId)
        if (heldNote != null && heldNote.state == NoteState.HOLDING) {
            releaseHold(pointerId, heldNote, currentSongMs)
        }
    }

    fun releaseAllPointers() {
        pointerToLane.clear()
        pointerToHoldNote.clear()
        for (i in 0..3) {
            laneHoldPointers[i].clear()
            lanePressed[i] = false
        }
    }

    private fun releaseHold(pointerId: Long, note: Note, currentSongMs: Long) {
        pointerToHoldNote.remove(pointerId)
        if (note.state != NoteState.HOLDING) return
        val heldMs = (currentSongMs - note.timeMs).coerceAtLeast(0L)
        val ratio = heldMs.toFloat() / note.durationMs.coerceAtLeast(1L)
        when {
            ratio >= 0.86f -> completeHold(note)
            ratio >= 0.65f -> {
                note.state = NoteState.HIT
                stats = stats.copy(
                    score = stats.score + 120L * stats.multiplier,
                    holdsCompleted = stats.holdsCompleted + 1
                )
                spawnHitBurst(note.lane, Judgment.GOOD, intense = false)
                judgments.add(FloatingJudgment(Judgment.GOOD.labelRu, note.lane, judgment = Judgment.GOOD))
                callbacks.onHitFeedback(note.lane, Judgment.GOOD, true)
                callbacks.onStatsChanged(stats)
            }
            else -> {
                note.state = NoteState.HOLD_BROKEN
                missVignette = 0.65f
                shakeIntensity = max(shakeIntensity, 0.35f)
                stats = stats.copy(
                    combo = 0,
                    health = (stats.health - 0.08f).coerceAtLeast(0.15f)
                )
                judgments.add(FloatingJudgment(Judgment.MISS.labelRu, note.lane, judgment = Judgment.MISS))
                callbacks.onHitFeedback(note.lane, Judgment.MISS, false)
                callbacks.onStatsChanged(stats)
            }
        }
    }

    private fun completeHold(note: Note) {
        note.state = NoteState.HIT
        note.holdProgressMs = note.durationMs
        val newCombo = stats.combo + 1
        stats = stats.copy(
            score = stats.score + Judgment.HOLD_COMPLETE.points.toLong() * stats.multiplier,
            combo = newCombo,
            maxCombo = max(stats.maxCombo, newCombo),
            holdsCompleted = stats.holdsCompleted + 1,
            health = (stats.health + 0.06f).coerceAtMost(1f)
        )
        comboBounce = 1.0f
        shakeIntensity = max(shakeIntensity, 0.28f)
        shockwaves.add(Shockwave(lane = note.lane, speed = 2.1f, isPerfect = true, isHoldBurst = true))
        spawnHitBurst(note.lane, Judgment.HOLD_COMPLETE, intense = true)
        judgments.add(
            FloatingJudgment(Judgment.HOLD_COMPLETE.labelRu, note.lane, judgment = Judgment.HOLD_COMPLETE)
        )
        callbacks.onHitFeedback(note.lane, Judgment.HOLD_COMPLETE, true)
        callbacks.onStatsChanged(stats)
    }

    private fun findBestNoteInLane(lane: Int, currentSongMs: Long): Note? {
        var best: Note? = null
        var bestDiff = Long.MAX_VALUE
        for (i in nextMissScanIdx until notes.size) {
            val n = notes[i]
            if (n.timeMs > currentSongMs + goodWindowMs + 40L) break
            if (n.lane != lane || n.state != NoteState.UPCOMING) continue
            val diff = abs(n.timeMs - currentSongMs)
            if (diff <= goodWindowMs && diff < bestDiff) {
                bestDiff = diff
                best = n
            }
        }
        return best
    }

    fun update(currentSongMs: Long, dtSec: Float) {
        val dt = dtSec.coerceIn(0f, 0.05f)
        songTimeMs = currentSongMs
        elapsedVisualSec += dt

        // Smooth ambient audio energy
        val targetEnergy = beatMap.energyAt(currentSongMs)
        ambientEnergy += (targetEnergy - ambientEnergy) * min(1f, dt * 12f)

        // Target fever intensity from multiplier
        val targetFever = when (stats.multiplier) {
            4 -> 1.0f
            3 -> 0.65f
            2 -> 0.30f
            else -> 0f
        }
        feverIntensity += (targetFever - feverIntensity) * min(1f, dt * 4f)

        // Key visual animations & lane flash decay
        for (i in 0..3) {
            val targetDepth = if (lanePressed[i]) 1f else 0f
            laneKeyDepth[i] += (targetDepth - laneKeyDepth[i]) * min(1f, dt * 24f)
            lanePressFlash[i] = max(0f, lanePressFlash[i] - dt * 3.8f)
        }

        shakeIntensity = max(0f, shakeIntensity - dt * 3.6f)
        comboBounce = max(0f, comboBounce - dt * 4.5f)
        missVignette = max(0f, missVignette - dt * 2.4f)

        // Advance active hold notes and emit continuous scoring & sparks!
        var anyHoldStatsDirty = false
        for (i in nextMissScanIdx until notes.size) {
            val note = notes[i]
            if (note.timeMs > currentSongMs + 1200L) break

            if (note.state == NoteState.HOLDING) {
                note.holdProgressMs = (currentSongMs - note.timeMs).coerceIn(0L, note.durationMs)
                lanePressFlash[note.lane] = max(lanePressFlash[note.lane], 0.72f)

                if (currentSongMs - note.lastTickMs >= holdTickIntervalMs) {
                    note.lastTickMs = currentSongMs
                    stats = stats.copy(
                        score = stats.score + holdTickPoints.toLong() * stats.multiplier
                    )
                    anyHoldStatsDirty = true
                }

                lastHitSparkAccum[note.lane] += dt
                if (lastHitSparkAccum[note.lane] >= 0.032f) {
                    lastHitSparkAccum[note.lane] = 0f
                    spawnHoldSpark(note.lane)
                }

                if (currentSongMs >= note.endTimeMs - 55L) {
                    // Remove pointer binding gracefully
                    val matchingPtr = pointerToHoldNote.entries.firstOrNull { it.value.id == note.id }?.key
                    if (matchingPtr != null) pointerToHoldNote.remove(matchingPtr)
                    completeHold(note)
                    anyHoldStatsDirty = false
                }
            } else if (note.state == NoteState.UPCOMING && currentSongMs - note.timeMs > missAfterMs) {
                note.state = NoteState.MISSED
                recordJudgment(Judgment.MISS, note.lane, isHoldTail = false, isHoldStart = false)
            }
        }

        if (anyHoldStatsDirty) {
            callbacks.onStatsChanged(stats)
        }

        // Advance miss scan cursor past finished notes
        while (nextMissScanIdx < notes.size) {
            val n = notes[nextMissScanIdx]
            if (n.state == NoteState.HIT || n.state == NoteState.MISSED || n.state == NoteState.HOLD_BROKEN) {
                nextMissScanIdx++
            } else {
                break
            }
        }

        // Update particles
        var pIdx = particles.size - 1
        while (pIdx >= 0) {
            val p = particles[pIdx]
            p.life += dt
            if (p.life >= p.maxLife) {
                particles.removeAt(pIdx)
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vy += 0.42f * dt // gentle gravity pull
                p.vx *= (1f - dt * 1.6f)
            }
            pIdx--
        }

        // Update shockwaves
        var sIdx = shockwaves.size - 1
        while (sIdx >= 0) {
            val sw = shockwaves[sIdx]
            sw.progress += sw.speed * dt
            if (sw.progress >= 1f) {
                shockwaves.removeAt(sIdx)
            }
            sIdx--
        }

        // Update floating judgments
        var jIdx = judgments.size - 1
        while (jIdx >= 0) {
            val j = judgments[jIdx]
            j.age += dt
            if (j.age >= j.maxAge) {
                judgments.removeAt(jIdx)
            }
            jIdx--
        }

        // Update speed lines for fever
        for (line in speedLines) {
            line.y += line.speed * (0.45f + feverIntensity * 1.15f) * dt
            if (line.y > 1.15f) {
                line.y = -line.length - rng.nextFloat() * 0.2f
                line.x = if (rng.nextBoolean()) rng.nextFloat() * 0.14f else 0.86f + rng.nextFloat() * 0.14f
            }
        }

        // Check song completion
        if (!isFinished && notes.isNotEmpty()) {
            val lastEnd = notes.maxOf { it.endTimeMs }
            if (currentSongMs >= max(beatMap.durationMs - 100L, lastEnd + 700L)) {
                isFinished = true
                callbacks.onSongFinished(stats)
            }
        }
    }

    fun finishEarlyIfAudioEnded() {
        if (!isFinished) {
            isFinished = true
            callbacks.onSongFinished(stats)
        }
    }

    private fun recordJudgment(
        judgment: Judgment,
        lane: Int,
        isHoldTail: Boolean,
        isHoldStart: Boolean
    ) {
        val isMiss = judgment == Judgment.MISS
        val newCombo = if (isMiss) 0 else stats.combo + 1
        val newMaxCombo = max(stats.maxCombo, newCombo)
        val mult = when {
            newCombo >= 50 -> 4
            newCombo >= 25 -> 3
            newCombo >= 10 -> 2
            else -> 1
        }
        val pts = if (isHoldStart) (judgment.points / 2) else judgment.points
        val deltaHealth = when (judgment) {
            Judgment.PERFECT, Judgment.HOLD_COMPLETE -> 0.045f
            Judgment.GREAT -> 0.025f
            Judgment.GOOD -> 0.01f
            Judgment.MISS -> -0.09f
        }

        stats = stats.copy(
            score = stats.score + pts.toLong() * mult,
            combo = newCombo,
            maxCombo = newMaxCombo,
            perfectCount = stats.perfectCount + if (judgment == Judgment.PERFECT) 1 else 0,
            greatCount = stats.greatCount + if (judgment == Judgment.GREAT) 1 else 0,
            goodCount = stats.goodCount + if (judgment == Judgment.GOOD) 1 else 0,
            missCount = stats.missCount + if (isMiss) 1 else 0,
            totalJudged = stats.totalJudged + 1,
            weightedAccuracySum = stats.weightedAccuracySum + judgment.accuracyWeight,
            health = (stats.health + deltaHealth).coerceIn(0.10f, 1.0f)
        )

        if (isMiss) {
            missVignette = 0.7f
            shakeIntensity = max(shakeIntensity, 0.42f)
        } else {
            comboBounce = if (judgment == Judgment.PERFECT) 1.0f else 0.55f
            if (judgment == Judgment.PERFECT) {
                shakeIntensity = max(shakeIntensity, 0.22f)
            }
        }

        // Keep floating judgments tidy
        if (judgments.size > 6) judgments.removeAt(0)
        judgments.add(FloatingJudgment(judgment.labelRu, lane, judgment = judgment))

        callbacks.onHitFeedback(lane, judgment, isHoldTail)
        callbacks.onStatsChanged(stats)
    }

    private fun spawnHitBurst(lane: Int, judgment: Judgment, intense: Boolean) {
        val cx = (lane + 0.5f) / 4f
        val cy = hitLineYNorm
        val count = if (intense) 18 else 10
        val isGold = judgment == Judgment.HOLD_COMPLETE || stats.multiplier == 4

        shockwaves.add(
            Shockwave(
                lane = lane,
                speed = if (intense) 2.5f else 3.1f,
                isPerfect = judgment == Judgment.PERFECT || judgment == Judgment.HOLD_COMPLETE,
                isHoldBurst = judgment == Judgment.HOLD_COMPLETE
            )
        )

        if (particles.size > 160) {
            particles.subList(0, count.coerceAtMost(particles.size)).clear()
        }

        for (i in 0 until count) {
            val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
            val speed = (if (intense) 0.22f else 0.14f) + rng.nextFloat() * (if (intense) 0.52f else 0.32f)
            particles.add(
                Particle(
                    x = cx + (rng.nextFloat() - 0.5f) * 0.06f,
                    y = cy + (rng.nextFloat() - 0.5f) * 0.015f,
                    vx = cos(angle) * speed * 0.6f,
                    vy = sin(angle) * speed - 0.18f,
                    size = (if (intense) 5f else 3.5f) + rng.nextFloat() * 5.5f,
                    life = 0f,
                    maxLife = 0.34f + rng.nextFloat() * 0.28f,
                    lane = lane,
                    isDiamond = i % 3 == 0,
                    isGold = isGold && i % 2 == 0
                )
            )
        }
    }

    private fun spawnHoldSpark(lane: Int) {
        val cx = (lane + 0.5f) / 4f
        if (particles.size > 175) return
        particles.add(
            Particle(
                x = cx + (rng.nextFloat() - 0.5f) * 0.14f,
                y = hitLineYNorm - rng.nextFloat() * 0.02f,
                vx = (rng.nextFloat() - 0.5f) * 0.18f,
                vy = -0.35f - rng.nextFloat() * 0.32f,
                size = 3.2f + rng.nextFloat() * 4.5f,
                life = 0f,
                maxLife = 0.28f + rng.nextFloat() * 0.22f,
                lane = lane,
                isDiamond = rng.nextBoolean(),
                isGold = stats.multiplier >= 3 && rng.nextFloat() > 0.5f
            )
        )
    }
}
