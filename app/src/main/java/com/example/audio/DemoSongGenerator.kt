package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Synthesizes two rich, musical piano demo WAV files into cache storage so users
 * can immediately try tap notes, hold notes, and visual effects before picking
 * their own MP3 files. Runs through the exact same AudioBeatAnalyzer & MediaPlayer.
 */
object DemoSongGenerator {

    data class DemoSpec(
        val key: String,
        val title: String,
        val artist: String,
        val bpm: Int,
        val durationMs: Long
    )

    val DEMOS = listOf(
        DemoSpec(
            key = "moonlight_waltz",
            title = "Неоновый Вальс",
            artist = "Демо-мелодия",
            bpm = 116,
            durationMs = 46_000L
        ),
        DemoSpec(
            key = "night_pulse",
            title = "Ночной Импульс",
            artist = "Демо-мелодия",
            bpm = 132,
            durationMs = 44_000L
        )
    )

    private const val SAMPLE_RATE = 22050

    suspend fun getOrCreateDemoFile(context: Context, key: String): File =
        withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "demo_$key.wav")
            if (file.exists() && file.length() > 1024L) {
                return@withContext file
            }
            val spec = DEMOS.find { it.key == key } ?: DEMOS.first()
            val numSamples = ((spec.durationMs * SAMPLE_RATE) / 1000L).toInt()
            val pcm = FloatArray(numSamples)

            if (key == "night_pulse") {
                synthesizeNightPulse(pcm, spec.bpm)
            } else {
                synthesizeNeonWaltz(pcm, spec.bpm)
            }

            // Normalize softly
            var peak = 0.01f
            for (v in pcm) {
                val a = kotlin.math.abs(v)
                if (a > peak) peak = a
            }
            val gain = 0.85f / peak
            val bytes = ByteArray(numSamples * 2)
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until numSamples) {
                val s = (pcm[i] * gain).coerceIn(-1f, 1f)
                bb.putShort((s * 32767f).toInt().toShort())
            }

            writeWav(file, bytes, SAMPLE_RATE, 1, 16)
            file
        }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun addPianoNote(
        buf: FloatArray,
        startSec: Double,
        durationSec: Double,
        midi: Int,
        velocity: Float
    ) {
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val endIdx = ((startSec + durationSec + 0.4) * SAMPLE_RATE).toInt().coerceAtMost(buf.size)
        if (startIdx >= buf.size || startIdx < 0) return

        val freq = midiToFreq(midi)
        val twoPiF = 2.0 * PI * freq
        val decayRate = if (durationSec > 0.7) 1.55 else 3.2

        for (i in startIdx until endIdx) {
            val t = (i - startIdx).toDouble() / SAMPLE_RATE
            val attack = (t / 0.012).coerceAtMost(1.0)
            val release = if (t > durationSec) {
                exp(-((t - durationSec) * 7.5))
            } else {
                1.0
            }
            val env = attack * exp(-t * decayRate) * release
            val harmonic =
                sin(twoPiF * t) * 0.62 +
                    sin(twoPiF * 2.0 * t) * 0.24 * exp(-t * 2.0) +
                    sin(twoPiF * 3.0 * t) * 0.11 * exp(-t * 4.0) +
                    sin(twoPiF * 4.0 * t) * 0.05 * exp(-t * 6.0)
            buf[i] += (harmonic * env * velocity).toFloat()
        }
    }

    private fun addSoftKick(buf: FloatArray, startSec: Double, velocity: Float) {
        val startIdx = (startSec * SAMPLE_RATE).toInt()
        val len = (0.18 * SAMPLE_RATE).toInt()
        val endIdx = (startIdx + len).coerceAtMost(buf.size)
        if (startIdx < 0 || startIdx >= buf.size) return

        var phase = 0.0
        for (i in startIdx until endIdx) {
            val t = (i - startIdx).toDouble() / SAMPLE_RATE
            val f = 50.0 + 110.0 * exp(-t * 28.0)
            phase += 2.0 * PI * f / SAMPLE_RATE
            val env = exp(-t * 14.0)
            buf[i] += (sin(phase) * env * velocity).toFloat()
        }
    }

    private fun synthesizeNeonWaltz(buf: FloatArray, bpm: Int) {
        val beat = 60.0 / bpm
        // Dreamy A-minor / F / C / G progression
        val chords = listOf(
            intArrayOf(45, 57, 60, 64), // Am
            intArrayOf(41, 53, 57, 60), // F
            intArrayOf(48, 55, 60, 64), // C
            intArrayOf(43, 55, 59, 62)  // G
        )
        val melody = listOf(
            listOf(0.0 to (72 to 1.8), 2.0 to (71 to 0.8), 3.0 to (69 to 0.9)),
            listOf(0.0 to (69 to 1.4), 1.5 to (72 to 0.6), 2.0 to (74 to 1.8)),
            listOf(0.0 to (76 to 1.8), 2.0 to (74 to 0.8), 3.0 to (72 to 0.9)),
            listOf(0.0 to (71 to 1.6), 2.0 to (67 to 0.8), 3.0 to (69 to 0.9))
        )

        var bar = 0
        var barTime = 0.6
        while (barTime < buf.size.toDouble() / SAMPLE_RATE - 2.0) {
            val chord = chords[bar % chords.size]
            val mel = melody[bar % melody.size]

            // Sustained warm bass
            addPianoNote(buf, barTime, beat * 3.6, chord[0], 0.36f)
            // Soft kick pulse on beats 0 & 2
            addSoftKick(buf, barTime, 0.30f)
            if (bar >= 2) {
                addSoftKick(buf, barTime + beat * 2.0, 0.25f)
            }

            // Arpeggio accompaniment
            for (b in 0..3) {
                val note = chord[1 + (b % 3)]
                addPianoNote(buf, barTime + b * beat, beat * 0.85, note, 0.22f)
                if (bar >= 4 && b % 2 == 1) {
                    addPianoNote(buf, barTime + (b + 0.5) * beat, beat * 0.45, note + 12, 0.14f)
                }
            }

            // Expressive melody with long held notes!
            for ((offsetBeats, pair) in mel) {
                val (midi, lenBeats) = pair
                addPianoNote(buf, barTime + offsetBeats * beat, lenBeats * beat, midi, 0.40f)
            }

            bar++
            barTime += beat * 4.0
        }
    }

    private fun synthesizeNightPulse(buf: FloatArray, bpm: Int) {
        val beat = 60.0 / bpm
        val progression = listOf(
            intArrayOf(40, 52, 55, 59), // Em
            intArrayOf(48, 55, 60, 64), // C
            intArrayOf(43, 55, 59, 62), // G
            intArrayOf(45, 52, 57, 62)  // Dsus/A
        )
        val hooks = listOf(
            listOf(0.0 to (76 to 0.5), 0.5 to (74 to 0.5), 1.0 to (71 to 1.0), 2.0 to (76 to 1.6)),
            listOf(0.0 to (72 to 0.5), 0.5 to (76 to 0.5), 1.0 to (79 to 1.0), 2.0 to (76 to 1.6)),
            listOf(0.0 to (74 to 0.5), 0.5 to (71 to 0.5), 1.0 to (67 to 1.0), 2.0 to (74 to 1.6)),
            listOf(0.0 to (71 to 0.5), 0.5 to (74 to 0.5), 1.0 to (76 to 1.5), 3.0 to (74 to 0.8))
        )

        var bar = 0
        var barTime = 0.6
        while (barTime < buf.size.toDouble() / SAMPLE_RATE - 2.0) {
            val chord = progression[bar % progression.size]
            val hook = hooks[bar % hooks.size]

            // Four-on-the-floor punchy pulse
            for (b in 0..3) {
                addSoftKick(buf, barTime + b * beat, 0.38f)
                addPianoNote(buf, barTime + b * beat, beat * 0.48, chord[0], 0.32f)
                addPianoNote(
                    buf,
                    barTime + (b + 0.5) * beat,
                    beat * 0.38,
                    chord[1 + (b % 3)],
                    0.22f
                )
            }

            if (bar >= 1) {
                for ((offsetBeats, pair) in hook) {
                    val (midi, lenBeats) = pair
                    val lift = if (bar >= 6) 12 else 0
                    addPianoNote(
                        buf,
                        barTime + offsetBeats * beat,
                        lenBeats * beat,
                        midi + (if (lift > 0 && offsetBeats == 2.0) 0 else 0),
                        0.40f
                    )
                    if (bar >= 4 && offsetBeats == 2.0) {
                        addPianoNote(
                            buf,
                            barTime + offsetBeats * beat,
                            lenBeats * beat,
                            midi + 4,
                            0.20f
                        )
                    }
                }
            }

            bar++
            barTime += beat * 4.0
        }
    }

    private fun writeWav(
        file: File,
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + pcmData.size)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * bitsPerSample / 8).toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray())
        header.putInt(pcmData.size)

        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmData)
        }
    }
}
