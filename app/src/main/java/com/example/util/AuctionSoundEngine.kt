package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight PCM audio synthesizer matching the web WebAudio tones
 * (bid beep, spin ticks, chime, hammer sold, unsold tone) without needing external MP3s.
 */
class AuctionSoundEngine {
    private val sampleRate = 22050

    fun playBidBeep() {
        playTone(freq = 880.0, durationMs = 110, volume = 0.25f)
    }

    fun playSpinTick(stepIndex: Int) {
        playTone(freq = 300.0 + stepIndex * 14.0, durationMs = 45, volume = 0.16f)
    }

    fun playSpinWin() {
        playTone(freq = 660.0, durationMs = 350, volume = 0.30f)
    }

    fun playSoldHammer() {
        Thread {
            playToneSync(110.0, 220, 0.45f)
            playToneSync(90.0, 260, 0.45f)
            playToneSync(660.0, 320, 0.25f)
            playToneSync(880.0, 380, 0.25f)
        }.start()
    }

    fun playUnsold() {
        playTone(freq = 200.0, durationMs = 420, volume = 0.35f)
    }

    private fun playTone(freq: Double, durationMs: Int, volume: Float) {
        Thread {
            playToneSync(freq, durationMs, volume)
        }.start()
    }

    private fun playToneSync(freq: Double, durationMs: Int, volume: Float) {
        try {
            val numSamples = (sampleRate * durationMs / 1000.0).toInt().coerceAtLeast(1)
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val envelope = exp(-4.0 * i / numSamples)
                val wave = sin(2.0 * Math.PI * freq * t)
                pcm[i] = (wave * envelope * volume * Short.MAX_VALUE).toInt().toShort()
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
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
        }
    }
}
