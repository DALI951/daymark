package com.daymark.app.focus

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.daymark.app.data.model.FocusSoundscape
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural PCM ambient soundscape synthesizer for the Focus Studio.
 * Uses a single guarded worker thread so rapid soundscape switches never overlap.
 */
object FocusSoundscapeEngine {

    private val running = AtomicBoolean(false)
    private val currentMode = AtomicReference(FocusSoundscape.OFF)
    private var workerThread: Thread? = null

    @Synchronized
    fun setMode(mode: FocusSoundscape) {
        currentMode.set(mode)
        if (mode == FocusSoundscape.OFF) {
            stop()
            return
        }
        if (running.compareAndSet(false, true)) {
            startThread()
        }
    }

    @Synchronized
    fun stop() {
        currentMode.set(FocusSoundscape.OFF)
        running.set(false)
        workerThread?.interrupt()
        workerThread = null
    }

    fun activeMode(): FocusSoundscape = currentMode.get()

    private fun startThread() {
        val t = Thread({
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            if (track == null) {
                running.set(false)
                return@Thread
            }

            try {
                track.play()
                val buffer = ShortArray(1024)
                val rng = Random(System.nanoTime())
                var brown = 0.0
                var lpRain = 0.0
                var phase1 = 0.0
                var phase2 = 0.0
                var lfoPhase = 0.0
                var fadeGain = 0.0

                while (running.get() && !Thread.currentThread().isInterrupted) {
                    val mode = currentMode.get()
                    if (mode == FocusSoundscape.OFF) break

                    for (i in buffer.indices) {
                        fadeGain = (fadeGain + 0.00025).coerceAtMost(1.0)
                        val white = rng.nextDouble() * 2.0 - 1.0
                        val sample: Double = when (mode) {
                            FocusSoundscape.BROWN_NOISE -> {
                                brown = (brown + 0.032 * white).coerceIn(-1.0, 1.0)
                                brown * 0.42
                            }
                            FocusSoundscape.RAIN -> {
                                lpRain = lpRain * 0.78 + white * 0.22
                                val droplet = if (rng.nextInt(1600) == 0) (rng.nextDouble() - 0.5) * 0.35 else 0.0
                                (lpRain * 0.55 + droplet) * 0.50
                            }
                            FocusSoundscape.WARM_BREEZE -> {
                                brown = (brown + 0.025 * white).coerceIn(-1.0, 1.0)
                                lfoPhase += 2.0 * PI * 0.14 / sampleRate
                                val swell = 0.55 + 0.45 * sin(lfoPhase)
                                brown * swell * 0.46
                            }
                            FocusSoundscape.FOCUS_HUM -> {
                                phase1 += 2.0 * PI * 160.0 / sampleRate
                                phase2 += 2.0 * PI * 200.0 / sampleRate
                                brown = (brown + 0.018 * white).coerceIn(-1.0, 1.0)
                                (sin(phase1) * 0.12 + sin(phase2) * 0.10 + brown * 0.18)
                            }
                            FocusSoundscape.OFF -> 0.0
                        }
                        val pcm = (sample * fadeGain * 14000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = pcm.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Throwable) {
                // Clean exit on interrupt or audio focus change
            } finally {
                runCatching { track.pause() }
                runCatching { track.flush() }
                runCatching { track.stop() }
                runCatching { track.release() }
                running.set(false)
            }
        }, "daymark-soundscape").apply {
            isDaemon = true
            start()
        }
        workerThread = t
    }
}
