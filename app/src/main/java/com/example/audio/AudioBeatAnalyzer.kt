package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.model.BeatMap
import com.example.model.Difficulty
import com.example.model.Note
import com.example.model.SongMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Decodes local MP3/M4A/WAV/OGG audio streams via MediaExtractor + MediaCodec
 * into mono PCM frames, detects rhythmic onsets (low-band punch + mid/high flux),
 * estimates BPM, extracts an energy envelope for the reactive background visualizer,
 * and generates a fun, playable 4-lane piano chart with both tap and hold notes.
 */
object AudioBeatAnalyzer {

    private const val FRAME_MS = 25L // 40 analysis frames per second
    private const val ENVELOPE_STEP_MS = 50L
    private const val TIMEOUT_US = 10_000L

    fun extractMetadata(context: Context, uri: Uri, fallbackName: String): SongMetadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: fallbackName.substringBeforeLast('.')
                    .replace('_', ' ')
                    .trim()
                    .ifBlank { "Мой трек" }
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
                ?: "Локальный MP3"
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            SongMetadata(title = title, artist = artist, durationMs = durationMs)
        } catch (_: Exception) {
            SongMetadata(
                title = fallbackName.substringBeforeLast('.').ifBlank { "Мой трек" },
                artist = "Локальный MP3",
                durationMs = 0L
            )
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private data class AnalysisFrame(
        val timeMs: Long,
        val totalRms: Float,
        val lowRms: Float,
        val highRms: Float,
        val zeroCrossingRate: Float
    )

    suspend fun analyzeAudio(
        context: Context,
        uri: Uri,
        difficulty: Difficulty,
        onProgress: (Float) -> Unit
    ): BeatMap = withContext(Dispatchers.Default) {
        val frames = ArrayList<AnalysisFrame>(4096)
        var detectedDurationMs = 0L

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)

            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }

            if (audioTrackIndex < 0 || format == null) {
                throw IllegalStateException("Аудиодорожка не найдена в файле")
            }

            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44100
            }
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                2
            }
            val totalDurationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            detectedDurationMs = totalDurationUs / 1000L

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var isInputEOS = false
            var isOutputEOS = false

            // Simple 1-pole low-pass filter (~220Hz cutoff) to separate bass/kick from melody/snare
            val lpAlpha = (2.0 * Math.PI * 220.0 / sampleRate).coerceIn(0.01, 0.5).toFloat()
            var lpState = 0f

            val samplesPerFrame = ((sampleRate * FRAME_MS) / 1000L).toInt().coerceAtLeast(1)
            var frameSamples = 0
            var totalSq = 0.0
            var lowSq = 0.0
            var highSq = 0.0
            var zeroCrossings = 0
            var prevSample = 0f
            var totalMonoSamples = 0L
            var lastProgressEmit = 0L

            var pcmEncoding = AudioFormatHelper.ENCODING_PCM_16BIT

            while (!isOutputEOS) {
                if (!isInputEOS) {
                    val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex)
                        if (inBuffer != null) {
                            val sampleSize = extractor.readSampleData(inBuffer, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIndex, 0, 0, 0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                isInputEOS = true
                            } else {
                                codec.queueInputBuffer(
                                    inIndex, 0, sampleSize, extractor.sampleTime, 0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = codec.outputFormat
                        if (outFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIndex >= 0 -> {
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            isOutputEOS = true
                        }
                        val outBuffer = codec.getOutputBuffer(outIndex)
                        if (outBuffer != null && bufferInfo.size > 0) {
                            outBuffer.position(bufferInfo.offset)
                            outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            outBuffer.order(ByteOrder.LITTLE_ENDIAN)

                            val ch = channelCount.coerceAtLeast(1)
                            if (pcmEncoding == AudioFormatHelper.ENCODING_PCM_FLOAT) {
                                val floatCount = bufferInfo.size / 4
                                val frameCount = floatCount / ch
                                var i = 0
                                while (i < frameCount) {
                                    var mono = 0f
                                    for (c in 0 until ch) {
                                        mono += outBuffer.float
                                    }
                                    mono /= ch
                                    lpState += lpAlpha * (mono - lpState)
                                    val hp = mono - lpState
                                    totalSq += (mono * mono)
                                    lowSq += (lpState * lpState)
                                    highSq += (hp * hp)
                                    if ((mono >= 0f) != (prevSample >= 0f)) zeroCrossings++
                                    prevSample = mono
                                    frameSamples++
                                    totalMonoSamples++

                                    if (frameSamples >= samplesPerFrame) {
                                        val timeMs = (totalMonoSamples * 1000L) / sampleRate
                                        frames.add(
                                            AnalysisFrame(
                                                timeMs = timeMs,
                                                totalRms = sqrt(totalSq / frameSamples).toFloat(),
                                                lowRms = sqrt(lowSq / frameSamples).toFloat(),
                                                highRms = sqrt(highSq / frameSamples).toFloat(),
                                                zeroCrossingRate = zeroCrossings.toFloat() / frameSamples
                                            )
                                        )
                                        frameSamples = 0
                                        totalSq = 0.0
                                        lowSq = 0.0
                                        highSq = 0.0
                                        zeroCrossings = 0
                                    }
                                    i++
                                }
                            } else {
                                val shortCount = bufferInfo.size / 2
                                val frameCount = shortCount / ch
                                var i = 0
                                while (i < frameCount) {
                                    var mono = 0f
                                    for (c in 0 until ch) {
                                        mono += outBuffer.short / 32768f
                                    }
                                    mono /= ch
                                    lpState += lpAlpha * (mono - lpState)
                                    val hp = mono - lpState
                                    totalSq += (mono * mono)
                                    lowSq += (lpState * lpState)
                                    highSq += (hp * hp)
                                    if ((mono >= 0f) != (prevSample >= 0f)) zeroCrossings++
                                    prevSample = mono
                                    frameSamples++
                                    totalMonoSamples++

                                    if (frameSamples >= samplesPerFrame) {
                                        val timeMs = (totalMonoSamples * 1000L) / sampleRate
                                        frames.add(
                                            AnalysisFrame(
                                                timeMs = timeMs,
                                                totalRms = sqrt(totalSq / frameSamples).toFloat(),
                                                lowRms = sqrt(lowSq / frameSamples).toFloat(),
                                                highRms = sqrt(highSq / frameSamples).toFloat(),
                                                zeroCrossingRate = zeroCrossings.toFloat() / frameSamples
                                            )
                                        )
                                        frameSamples = 0
                                        totalSq = 0.0
                                        lowSq = 0.0
                                        highSq = 0.0
                                        zeroCrossings = 0
                                    }
                                    i++
                                }
                            }

                            if (totalDurationUs > 0L) {
                                val now = bufferInfo.presentationTimeUs
                                if (now - lastProgressEmit > 250_000L) {
                                    lastProgressEmit = now
                                    onProgress((now.toFloat() / totalDurationUs).coerceIn(0f, 0.92f))
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                    }
                }
            }

            if (detectedDurationMs <= 0L && frames.isNotEmpty()) {
                detectedDurationMs = frames.last().timeMs
            }
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }

        onProgress(0.95f)
        val beatMap = buildBeatMap(frames, detectedDurationMs, difficulty)
        onProgress(1.0f)
        beatMap
    }

    private fun buildBeatMap(
        frames: List<AnalysisFrame>,
        durationMs: Long,
        difficulty: Difficulty
    ): BeatMap {
        if (frames.size < 16 || durationMs <= 0L) {
            return BeatMap(
                notes = emptyList(),
                durationMs = max(durationMs, 1000L),
                bpm = 120,
                energyEnvelope = FloatArray(1) { 0f }
            )
        }

        // Normalize RMS values across track
        val maxTotal = frames.maxOf { it.totalRms }.coerceAtLeast(1e-4f)
        val maxLow = frames.maxOf { it.lowRms }.coerceAtLeast(1e-4f)
        val maxHigh = frames.maxOf { it.highRms }.coerceAtLeast(1e-4f)

        // Build 50ms energy envelope for smooth background equalizer
        val envSize = ((durationMs / ENVELOPE_STEP_MS).toInt() + 1).coerceAtLeast(1)
        val envelope = FloatArray(envSize)
        val envCounts = IntArray(envSize)
        for (f in frames) {
            val idx = (f.timeMs / ENVELOPE_STEP_MS).toInt().coerceIn(0, envSize - 1)
            envelope[idx] += (f.totalRms / maxTotal)
            envCounts[idx]++
        }
        for (i in 0 until envSize) {
            if (envCounts[i] > 0) envelope[i] = (envelope[i] / envCounts[i]).coerceIn(0f, 1f)
        }

        // Compute spectral-flux onset strength function
        val flux = FloatArray(frames.size)
        for (i in 1 until frames.size) {
            val prev = frames[i - 1]
            val cur = frames[i]
            val dLow = max(0f, (cur.lowRms - prev.lowRms) / maxLow)
            val dHigh = max(0f, (cur.highRms - prev.highRms) / maxHigh)
            val dTotal = max(0f, (cur.totalRms - prev.totalRms) / maxTotal)
            flux[i] = dLow * 1.15f + dHigh * 0.95f + dTotal * 0.6f
        }

        // Local adaptive threshold window (~0.6s each side -> 24 frames)
        val winRadius = 20
        val rawOnsets = ArrayList<Pair<Int, Float>>() // (frameIdx, normalized strength)
        var minFluxGap = (difficulty.minGapMs / FRAME_MS).toInt().coerceAtLeast(4)
        var lastOnsetFrame = -minFluxGap

        for (i in 2 until frames.size - 2) {
            // Skip very quiet intros/outros
            if (frames[i].timeMs < 550L || frames[i].timeMs > durationMs - 650L) continue
            val normEnergy = frames[i].totalRms / maxTotal
            if (normEnergy < 0.08f) continue

            // Local peak check
            val valCur = flux[i]
            if (valCur <= flux[i - 1] || valCur < flux[i + 1]) continue

            val start = max(0, i - winRadius)
            val end = min(frames.size - 1, i + winRadius)
            var mean = 0f
            var count = 0
            for (j in start..end) {
                mean += flux[j]
                count++
            }
            mean /= max(1, count)
            val threshold = mean * difficulty.onsetThreshold + 0.032f

            if (valCur >= threshold && (i - lastOnsetFrame) >= minFluxGap) {
                val strength = ((valCur / (mean * 2.4f + 0.05f))).coerceIn(0.15f, 1.0f)
                rawOnsets.add(i to strength)
                lastOnsetFrame = i
            }
        }

        // Estimate BPM from inter-onset intervals
        val bpm = estimateBpm(rawOnsets.map { frames[it.first].timeMs })
        val beatIntervalMs = (60_000f / bpm).toLong().coerceIn(320L, 860L)

        // Build subtle scrolling measure bars anchored to detected strong onset
        val anchorMs = rawOnsets.firstOrNull()?.let { frames[it.first].timeMs } ?: 500L
        val beatTimes = ArrayList<Long>()
        var bt = anchorMs % beatIntervalMs
        while (bt < durationMs) {
            if (bt >= 0L) beatTimes.add(bt)
            bt += beatIntervalMs
        }

        // Cap note density to keep chart fun and playable (avoid chaotic spam on loud rock/EDM)
        val filteredOnsets = enforceMaxDensity(rawOnsets, frames, difficulty)

        // Convert onsets into 4-lane notes with smart Hold Notes & Chords!
        val notes = ArrayList<Note>(filteredOnsets.size)
        val laneFreeAtMs = LongArray(4) { -1000L }
        var lastLane = 1
        var direction = 1
        var noteId = 1

        // Pre-calculate smoothed energy at each frame to identify sustained notes for holds
        val smoothTotal = FloatArray(frames.size)
        for (i in frames.indices) {
            val s = max(0, i - 2)
            val e = min(frames.size - 1, i + 2)
            var sum = 0f
            for (k in s..e) sum += frames[k].totalRms / maxTotal
            smoothTotal[i] = sum / (e - s + 1)
        }

        var consecutiveHolds = 0

        for (idx in filteredOnsets.indices) {
            val (frameIdx, strength) = filteredOnsets[idx]
            val frame = frames[frameIdx]
            val timeMs = frame.timeMs
            val nextTimeMs = if (idx + 1 < filteredOnsets.size) {
                frames[filteredOnsets[idx + 1].first].timeMs
            } else {
                durationMs - 500L
            }
            val gapToNextMs = nextTimeMs - timeMs

            // Determine lane using spectral brightness (zero-crossing rate) + musical flow
            val zcrNorm = (frame.zeroCrossingRate * 6.5f).coerceIn(0f, 1f)
            val bassHeavy = (frame.lowRms / maxLow) > (frame.highRms / maxHigh) * 1.15f
            val preferredLane = when {
                bassHeavy -> if (lastLane == 0) 1 else 0
                else -> (zcrNorm * 3.6f).roundToInt().coerceIn(0, 3)
            }

            // Build candidate lane order avoiding occupied hold lanes and excessive repeats
            val lane = pickBestLane(
                preferred = preferredLane,
                lastLane = lastLane,
                direction = direction,
                timeMs = timeMs,
                laneFreeAtMs = laneFreeAtMs,
                seed = idx + frameIdx
            )

            if (lane != null) {
                if (lane > lastLane) direction = 1 else if (lane < lastLane) direction = -1
                lastLane = lane

                // Decide if this note should be a HOLD note (зажатие)!
                var holdDurationMs = 0L
                val canHold = consecutiveHolds < 2 && gapToNextMs >= 430L
                if (canHold) {
                    // Check how long energy stays sustained after this onset
                    val baseEnergy = smoothTotal[frameIdx].coerceAtLeast(0.15f)
                    val maxPossibleHold = min(
                        gapToNextMs - (if (difficulty == Difficulty.HARD) 90L else 140L),
                        2100L
                    )
                    var sustainedEndMs = timeMs
                    var fCursor = frameIdx + 1
                    while (fCursor < frames.size && frames[fCursor].timeMs - timeMs <= maxPossibleHold) {
                        if (smoothTotal[fCursor] >= baseEnergy * 0.48f && smoothTotal[fCursor] >= 0.14f) {
                            sustainedEndMs = frames[fCursor].timeMs
                            fCursor++
                        } else {
                            break
                        }
                    }
                    val sustainedLength = sustainedEndMs - timeMs
                    val deterministicRoll = ((idx * 37 + frameIdx * 13) % 100) / 100f
                    val shouldHold = sustainedLength >= 330L && (
                        deterministicRoll < difficulty.holdChance ||
                            gapToNextMs >= beatIntervalMs * 1.45f
                        )
                    if (shouldHold) {
                        // Snap hold duration nicely toward a musical grid
                        val snapped = max(320L, min(sustainedLength, maxPossibleHold))
                        holdDurationMs = (snapped / 25L) * 25L
                    }
                }

                // On Hard/Normal, occasionally add a chord (second simultaneous key) on strong beats
                // OR add a simultaneous tap on another lane while holding a long note!
                val isHoldNote = holdDurationMs >= 260L
                if (isHoldNote) {
                    consecutiveHolds++
                    notes.add(
                        Note(
                            id = noteId++,
                            lane = lane,
                            timeMs = timeMs,
                            durationMs = holdDurationMs,
                            strength = strength
                        )
                    )
                    laneFreeAtMs[lane] = timeMs + holdDurationMs + 140L
                } else {
                    consecutiveHolds = 0
                    notes.add(
                        Note(
                            id = noteId++,
                            lane = lane,
                            timeMs = timeMs,
                            durationMs = 0L,
                            strength = strength
                        )
                    )
                    laneFreeAtMs[lane] = timeMs + difficulty.minGapMs

                    val chordRoll = ((idx * 53 + frameIdx * 7) % 100) / 100f
                    if (strength > 0.68f && chordRoll < difficulty.chordChance) {
                        val chordLane = listOf((lane + 2) % 4, (lane + 3) % 4, (lane + 1) % 4)
                            .firstOrNull { laneFreeAtMs[it] <= timeMs }
                        if (chordLane != null) {
                            notes.add(
                                Note(
                                    id = noteId++,
                                    lane = chordLane,
                                    timeMs = timeMs,
                                    durationMs = 0L,
                                    strength = strength * 0.9f
                                )
                            )
                            laneFreeAtMs[chordLane] = timeMs + difficulty.minGapMs
                        }
                    }
                }
            }
        }

        // If a song is super ambient/quiet and yielded too few notes, supplement with gentle BPM grid notes
        val minExpectedNotes = (durationMs / 1600L).toInt().coerceAtLeast(8)
        if (notes.size < minExpectedNotes && durationMs > 4000L) {
            val existingTimes = notes.map { it.timeMs }.toSet()
            var t = 1000L
            var step = 0
            while (t < durationMs - 800L) {
                if (existingTimes.none { abs(it - t) < beatIntervalMs / 2 }) {
                    val lane = ((step % 4) + (if ((step / 4) % 2 == 0) 0 else 1)) % 4
                    val isHold = (step % 5 == 0) && t + 500L < durationMs - 800L
                    notes.add(
                        Note(
                            id = noteId++,
                            lane = lane,
                            timeMs = t,
                            durationMs = if (isHold) min(beatIntervalMs, 700L) else 0L,
                            strength = 0.55f
                        )
                    )
                }
                t += beatIntervalMs * if (difficulty == Difficulty.EASY) 2 else 1
                step++
            }
            notes.sortBy { it.timeMs }
        }

        return BeatMap(
            notes = notes,
            durationMs = durationMs,
            bpm = bpm,
            energyEnvelope = envelope,
            envelopeStepMs = ENVELOPE_STEP_MS,
            beatTimesMs = beatTimes
        )
    }

    private fun pickBestLane(
        preferred: Int,
        lastLane: Int,
        direction: Int,
        timeMs: Long,
        laneFreeAtMs: LongArray,
        seed: Int
    ): Int? {
        val candidates = ArrayList<Int>(4)
        // Prefer stepping gracefully instead of repeating the same lane constantly
        val desired = if (preferred == lastLane) {
            val next = lastLane + direction
            if (next in 0..3) next else (lastLane - direction).coerceIn(0, 3)
        } else {
            preferred
        }
        candidates.add(desired)
        val order = listOf((desired + 1) % 4, (desired + 3) % 4, (desired + 2) % 4, preferred)
        for (o in order) {
            if (o !in candidates) candidates.add(o)
        }

        // First pass: free lane that isn't identical to lastLane if possible
        val freeDiff = candidates.firstOrNull { it != lastLane && laneFreeAtMs[it] <= timeMs }
        if (freeDiff != null) return freeDiff

        // Second pass: any free lane (including repeating lastLane if musically clean)
        val anyFree = candidates.firstOrNull { laneFreeAtMs[it] <= timeMs }
        if (anyFree != null) return anyFree

        // Otherwise fallback to pseudo-rotated check
        val fallback = (seed % 4)
        return if (laneFreeAtMs[fallback] <= timeMs) fallback else null
    }

    private fun enforceMaxDensity(
        rawOnsets: List<Pair<Int, Float>>,
        frames: List<AnalysisFrame>,
        difficulty: Difficulty
    ): List<Pair<Int, Float>> {
        if (rawOnsets.isEmpty()) return emptyList()
        val maxInWindow = (difficulty.maxNotesPerSecond * 2f).roundToInt().coerceAtLeast(2)
        val windowMs = 2000L
        val result = ArrayList<Pair<Int, Float>>(rawOnsets.size)
        val recentTimes = ArrayDeque<Long>()

        for (onset in rawOnsets) {
            val t = frames[onset.first].timeMs
            while (recentTimes.isNotEmpty() && t - recentTimes.first() > windowMs) {
                recentTimes.removeFirst()
            }
            if (recentTimes.size < maxInWindow || onset.second > 0.88f) {
                result.add(onset)
                recentTimes.addLast(t)
            }
        }
        return result
    }

    private fun estimateBpm(onsetTimesMs: List<Long>): Int {
        if (onsetTimesMs.size < 6) return 120
        val buckets = IntArray(200) // BPM 60..259 -> index = bpm - 60
        val maxCheck = min(onsetTimesMs.size, 220)
        for (i in 0 until maxCheck) {
            for (j in i + 1 until min(maxCheck, i + 6)) {
                val dt = onsetTimesMs[j] - onsetTimesMs[i]
                if (dt in 280L..1200L) {
                    var bpm = (60_000.0 / dt).roundToInt()
                    while (bpm < 78) bpm *= 2
                    while (bpm > 176) bpm /= 2
                    if (bpm in 60..200) {
                        buckets[bpm - 60] += 1
                        if (bpm - 61 >= 0) buckets[bpm - 61] += 1
                        if (bpm - 59 < buckets.size) buckets[bpm - 59] += 1
                    }
                }
            }
        }
        var bestIdx = 60 // 120 BPM fallback
        var bestCount = 0
        for (i in 18..116) { // 78..176 BPM
            if (buckets[i] > bestCount) {
                bestCount = buckets[i]
                bestIdx = i
            }
        }
        return bestIdx + 60
    }

    private object AudioFormatHelper {
        const val ENCODING_PCM_16BIT = 2
        const val ENCODING_PCM_FLOAT = 4
    }
}
