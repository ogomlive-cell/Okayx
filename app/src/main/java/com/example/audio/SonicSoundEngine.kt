package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Zero-latency procedural sci-fi UI sound synthesizer using Android AudioTrack PCM synthesis.
 * Generates all chimes, supersonic ticks, ambient swells, and power-up chords mathematically
 * with zero external MP3 dependencies.
 */
object SonicSoundEngine {

    private const val SAMPLE_RATE = 44100
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    var enabled: Boolean = true

    /**
     * Deep cosmic ambient swell + ascending harmonic node connection chimes for Welcome Intro boot.
     */
    fun playBootSwell() {
        if (!enabled) return
        executor.execute {
            val durationSec = 0.95
            val count = (SAMPLE_RATE * durationSec).toInt()
            val samples = ShortArray(count)
            val notes = listOf(110.0, 220.0, 329.63, 440.0, 659.25)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val masterEnv = sin(PI * (t / durationSec).coerceIn(0.0, 1.0)) * 0.55
                var value = 0.0
                // Deep warm cosmic sub-drone
                value += sin(2.0 * PI * 55.0 * t) * 0.35
                // Staggered harmonic chimes
                notes.forEachIndexed { idx, freq ->
                    val start = idx * 0.11
                    if (t >= start) {
                        val dt = t - start
                        val env = exp(-dt * 4.2) * (1.0 - exp(-dt * 65.0))
                        value += sin(2.0 * PI * freq * dt) * env * 0.22
                    }
                }
                samples[i] = (value * masterEnv * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Fast supersonic whoosh + crisp tick for tab switches and screen warps.
     */
    fun playTabWhoosh() {
        if (!enabled) return
        executor.execute {
            val durationSec = 0.14
            val count = (SAMPLE_RATE * durationSec).toInt()
            val samples = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val p = t / durationSec
                // Upward frequency sweep with crisp exponential envelope
                val freq = 260.0 + (p * p) * 1450.0
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                val env = sin(PI * p) * exp(-p * 1.4) * 0.28
                val shimmer = sin(phase * 2.0) * 0.18
                val v = (sin(phase) + shimmer) * env
                samples[i] = (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Satisfying crystalline pop + ascending harmonic confirmation for like/upvote/share.
     */
    fun playCrystallinePop() {
        if (!enabled) return
        executor.execute {
            val durationSec = 0.22
            val count = (SAMPLE_RATE * durationSec).toInt()
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val env1 = exp(-t * 28.0) * (1.0 - exp(-t * 190.0))
                val pop = sin(2.0 * PI * (680.0 + t * 1800.0) * t) * env1 * 0.34
                val chime = if (t >= 0.055) {
                    val dt = t - 0.055
                    val env2 = exp(-dt * 18.0) * (1.0 - exp(-dt * 160.0))
                    sin(2.0 * PI * 1174.66 * dt) * env2 * 0.28
                } else 0.0
                samples[i] = ((pop + chime) * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Crisp ascending confirmation triad when a post is encrypted & published.
     */
    fun playPublishChime() {
        if (!enabled) return
        executor.execute {
            val durationSec = 0.42
            val count = (SAMPLE_RATE * durationSec).toInt()
            val samples = ShortArray(count)
            val freqs = listOf(523.25, 659.25, 987.77)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                var v = 0.0
                freqs.forEachIndexed { idx, f ->
                    val start = idx * 0.065
                    if (t >= start) {
                        val dt = t - start
                        val env = exp(-dt * 11.5) * (1.0 - exp(-dt * 150.0))
                        v += (sin(2.0 * PI * f * dt) + 0.25 * sin(4.0 * PI * f * dt)) * env * 0.24
                    }
                }
                samples[i] = (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Futuristic harmonic power-up chord when profile/identity is created or saved.
     */
    fun playPowerUpChord() {
        if (!enabled) return
        executor.execute {
            val durationSec = 0.72
            val count = (SAMPLE_RATE * durationSec).toInt()
            val samples = ShortArray(count)
            // Futuristic Dmaj9 synth chord rising subtly
            val chord = listOf(293.66, 369.99, 440.0, 554.37, 659.25)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val p = t / durationSec
                val master = (1.0 - exp(-t * 22.0)) * exp(-p * 3.1)
                var v = 0.0
                chord.forEachIndexed { idx, freq ->
                    val glide = 1.0 - 0.04 * exp(-t * 14.0)
                    val entryDelay = idx * 0.028
                    if (t >= entryDelay) {
                        val dt = t - entryDelay
                        v += sin(2.0 * PI * freq * glide * dt) * (0.19 - idx * 0.015)
                    }
                }
                samples[i] = (v * master * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    /**
     * Ultra-light digital micro-click for taps, color swatches, and chips.
     */
    fun playDigitalClick() {
        if (!enabled) return
        executor.execute {
            val durationSec = 0.045
            val count = (SAMPLE_RATE * durationSec).toInt()
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 85.0) * (1.0 - exp(-t * 600.0))
                val v = sin(2.0 * PI * 1480.0 * t) * env * 0.22
                samples[i] = (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    private fun playPcm(samples: ShortArray) {
        runCatching {
            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = ((samples.size.toDouble() / SAMPLE_RATE) * 1000.0).toLong() + 60L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        }
    }
}
