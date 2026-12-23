package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight synthesized sound effects & haptic engine using AudioTrack.
 * Works cleanly offline with zero external audio file dependencies.
 */
class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startAmbientMusic() else stopAmbientMusic()
        }
    @Volatile var hapticsEnabled: Boolean = true

    fun playDiceRoll() {
        if (soundEnabled) {
            scope.launch {
                val freqs = listOf(520.0, 680.0, 440.0, 740.0, 610.0)
                for (f in freqs) {
                    playTone(f, 32, 0.16)
                    delay(48)
                }
            }
        }
        vibrate(25)
    }

    fun playHop() {
        if (soundEnabled) scope.launch { playTone(560.0, 48, 0.14, 720.0) }
        vibrate(12)
    }

    fun playUnlock() {
        if (soundEnabled) {
            scope.launch {
                playTone(523.25, 70, 0.20)
                delay(55)
                playTone(659.25, 80, 0.20)
                delay(55)
                playTone(783.99, 130, 0.24)
            }
        }
        vibrate(45)
    }

    fun playCapture() {
        if (soundEnabled) {
            scope.launch {
                playTone(300.0, 90, 0.28, 120.0)
                delay(40)
                playTone(880.0, 140, 0.22, 1046.0)
            }
        }
        vibrate(95)
    }

    fun playHome() {
        if (soundEnabled) {
            scope.launch {
                listOf(523.25, 659.25, 783.99, 1046.5).forEach { freq ->
                    playTone(freq, 95, 0.22)
                    delay(75)
                }
            }
        }
        vibrate(70)
    }

    fun playVictory() {
        if (soundEnabled) {
            scope.launch {
                listOf(523.25, 659.25, 783.99, 1046.5, 783.99, 1046.5).forEachIndexed { i, freq ->
                    playTone(freq, if (i == 5) 360 else 130, 0.25)
                    delay(if (i == 5) 380 else 110)
                }
            }
        }
        vibrate(160)
    }

    private fun startAmbientMusic() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val notes = listOf(261.63, 329.63, 392.0, 329.63, 293.66, 349.23, 440.0, 349.23)
            var idx = 0
            while (isActive && musicEnabled) {
                playTone(notes[idx % notes.size], 280, 0.04)
                idx++
                delay(520)
            }
        }
    }

    private fun stopAmbientMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun playTone(startFreq: Double, durationMs: Int, volume: Double, endFreq: Double = startFreq) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
            val buffer = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val freq = startFreq + (endFreq - startFreq) * t
                val envelope = sin(PI * t)
                buffer[i] = (sin(phase) * volume * envelope * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                phase += 2.0 * PI * freq / sampleRate
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 20L)
            track.release()
        } catch (_: Exception) {
            // Silently skip audio errors on headless devices
        }
    }

    private fun vibrate(ms: Long) {
        if (!hapticsEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Exception) {
            // Ignore haptic failure
        }
    }

    fun release() {
        stopAmbientMusic()
        scope.cancel()
    }
}
