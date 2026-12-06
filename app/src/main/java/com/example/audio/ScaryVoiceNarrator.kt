package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class ScaryVoiceNarrator(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingText: String? = null
    private var pendingScaryTone = true

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    @Volatile
    var enabled: Boolean = true

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.let { engine ->
                        engine.language = Locale.US
                        // Deep eerie voice settings
                        engine.setPitch(0.58f)
                        engine.setSpeechRate(0.78f)
                        runCatching {
                            val deepVoice = engine.voices?.firstOrNull { voice ->
                                voice.locale.language == "en" &&
                                    !voice.isNetworkConnectionRequired &&
                                    (voice.name.contains("male", ignoreCase = true) ||
                                        voice.name.contains("tpd", ignoreCase = true) ||
                                        voice.name.contains("iom", ignoreCase = true))
                            }
                            if (deepVoice != null) {
                                engine.voice = deepVoice
                            }
                        }
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _isSpeaking.value = true
                            }

                            override fun onDone(utteranceId: String?) {
                                _isSpeaking.value = false
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _isSpeaking.value = false
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                _isSpeaking.value = false
                            }
                        })
                    }
                    isReady = true
                    pendingText?.let { text ->
                        pendingText = null
                        speak(text, pendingScaryTone)
                    }
                }
            }
        }
    }

    fun speak(text: String, scaryTone: Boolean = true) {
        if (!enabled) {
            stop()
            return
        }
        if (scaryTone) {
            playEerieStinger()
        }
        if (!isReady) {
            pendingText = text
            pendingScaryTone = scaryTone
            return
        }
        runCatching {
            tts?.setPitch(if (scaryTone) 0.56f else 0.90f)
            tts?.setSpeechRate(if (scaryTone) 0.78f else 0.95f)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kabacan_narration_${System.currentTimeMillis()}")
        }
    }

    fun stop() {
        pendingText = null
        _isSpeaking.value = false
        runCatching {
            tts?.stop()
        }
    }

    fun shutdown() {
        stop()
        runCatching {
            tts?.shutdown()
            tts = null
        }
    }

    private fun playEerieStinger() {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val durationMs = 520
                val count = sampleRate * durationMs / 1000
                val buffer = ShortArray(count)
                var phase1 = 0.0
                var phase2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / count
                    val env = (1.0 - t) * (if (i < count / 8) i / (count / 8.0) else 1.0)
                    // Deep dissonant tritone horror bass rumble + faint storm hiss
                    phase1 += 2.0 * PI * (72.0 - t * 14.0) / sampleRate
                    phase2 += 2.0 * PI * (103.0 - t * 18.0) / sampleRate
                    val wave = (sin(phase1) * 0.55 + sin(phase2) * 0.35 + (Random.nextDouble() * 2.0 - 1.0) * 0.10)
                    buffer[i] = (wave * env * 0.24 * Short.MAX_VALUE).toInt().toShort()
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
                    Thread.sleep(durationMs.toLong() + 20L)
                } finally {
                    runCatching {
                        track.stop()
                        track.release()
                    }
                }
            }
        }
    }
}
