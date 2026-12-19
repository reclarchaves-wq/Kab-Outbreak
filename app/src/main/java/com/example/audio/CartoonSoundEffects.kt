package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class SoundCue {
    CLICK,
    PICKUP,
    SWING,
    HIT,
    ZOMBIE_DOWN,
    HURT,
    DODGE,
    VICTORY,
    DEFEAT,
    MG_BURST,
    BARRICADE_HIT
}

class CartoonSoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile
    var enabled: Boolean = true

    fun play(cue: SoundCue) {
        if (!enabled) return
        scope.launch {
            runCatching {
                when (cue) {
                    SoundCue.CLICK -> playTone(620.0, 550.0, 45, 0.20f)
                    SoundCue.PICKUP -> playSequence(listOf(523.25 to 55, 659.25 to 55, 783.99 to 75), 0.25f)
                    SoundCue.SWING -> playTone(380.0, 180.0, 75, 0.22f)
                    SoundCue.HIT -> playTone(210.0, 95.0, 80, 0.32f)
                    SoundCue.ZOMBIE_DOWN -> playSequence(listOf(280.0 to 60, 420.0 to 80), 0.28f)
                    SoundCue.HURT -> playTone(180.0, 90.0, 150, 0.35f)
                    SoundCue.DODGE -> playTone(440.0, 680.0, 70, 0.18f)
                    SoundCue.VICTORY -> playSequence(
                        listOf(523.25 to 90, 659.25 to 90, 783.99 to 90, 1046.5 to 180),
                        0.28f
                    )
                    SoundCue.DEFEAT -> playSequence(
                        listOf(330.0 to 130, 277.18 to 130, 220.0 to 240),
                        0.28f
                    )
                    SoundCue.MG_BURST -> playMachineGunShot()
                    SoundCue.BARRICADE_HIT -> playTone(115.0, 52.0, 65, 0.28f)
                }
            }
        }
    }

    private fun playMachineGunShot() {
        val sampleRate = 22050
        val durationMs = 58
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val buffer = ShortArray(count)
        var phase = 0.0
        var seed = System.nanoTime().toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 185.0 - 110.0 * t
            phase += 2.0 * PI * freq / sampleRate
            // Fast xorshift pseudo-noise for crisp gunshot crack
            seed = seed xor (seed shl 13)
            seed = seed xor (seed ushr 17)
            seed = seed xor (seed shl 5)
            val noise = ((seed and 0xFFFF) / 32768.0) - 1.0
            val crackEnv = kotlin.math.exp(-t * 14.0)
            val thumpEnv = (1.0 - t) * (1.0 - t)
            val sample = (noise * crackEnv * 0.65 + sin(phase) * thumpEnv * 0.55) * 0.26
            buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(count * 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(buffer, 0, count)
            track.play()
            Thread.sleep(durationMs.toLong() + 10L)
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private fun playSequence(notes: List<Pair<Double, Int>>, volume: Float) {
        for ((freq, ms) in notes) {
            playTone(freq, freq, ms, volume)
        }
    }

    private fun playTone(startFreq: Double, endFreq: Double, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val buffer = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            val env = (1.0 - t) * (if (i < count / 10) i / (count / 10.0).coerceAtLeast(1.0) else 1.0)
            phase += 2.0 * PI * freq / sampleRate
            buffer[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(count * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(buffer, 0, count)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }
}
