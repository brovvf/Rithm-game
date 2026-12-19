package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Low-latency subtle glass-piano tap feedback sound per lane using SoundPool.
 * Generates tiny harmonic WAV ticks into cache on demand.
 */
class HitSoundPlayer(context: Context) {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val laneSoundIds = IntArray(4)

    init {
        val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50) // C5, E5, G5, C6
        for (lane in 0..3) {
            val file = File(context.cacheDir, "hit_chime_$lane.wav")
            if (!file.exists()) {
                writeChimeWav(file, freqs[lane])
            }
            laneSoundIds[lane] = soundPool.load(file.absolutePath, 1)
        }
    }

    fun playLane(lane: Int, volume: Float = 0.28f) {
        val id = laneSoundIds[lane.coerceIn(0, 3)]
        if (id != 0) {
            soundPool.play(id, volume, volume, 1, 0, 1.0f)
        }
    }

    fun release() {
        soundPool.release()
    }

    private fun writeChimeWav(file: File, freq: Double) {
        val sampleRate = 22050
        val count = (sampleRate * 0.095).toInt()
        val data = ByteArray(count * 2)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = (t / 0.004).coerceAtMost(1.0) * exp(-t * 42.0)
            val wave = sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * freq * 2.0 * t) * 0.3
            val sample = (wave * env * 0.55 * 32767.0).toInt().coerceIn(-32768, 32767)
            bb.putShort(sample.toShort())
        }
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + data.size)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray())
        header.putInt(data.size)
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(data)
        }
    }
}
