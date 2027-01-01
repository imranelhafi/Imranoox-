package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AudioEvent
import com.example.model.EngineState
import kotlin.concurrent.Volatile
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural PCM audio synthesizer for realistic engine harmonics,
 * starter cranking, stall sputter, clutch/gear clunk & grind, tire screech,
 * horn dual-tone, blinker tick-tock, and ultrasonic reverse parking sensor beeps.
 */
class EngineAudioSynthesizer {
    private val sampleRate = 22050
    private val bufferSamples = 512

    @Volatile private var running = false
    @Volatile private var muted = false
    @Volatile private var targetRpm = 0f
    @Volatile private var targetThrottle = 0f
    @Volatile private var targetScreech = 0f
    @Volatile private var targetSpeedMps = 0f
    @Volatile private var targetCylinders = 4
    @Volatile private var targetEngineState = EngineState.OFF
    @Volatile private var hornActive = false
    @Volatile private var reverseSensorDistM = 99f
    @Volatile private var reverseActive = false

    // One-shot effect counters (samples remaining)
    @Volatile private var crankSamples = 0
    @Volatile private var stallSamples = 0
    @Volatile private var shiftClunkSamples = 0
    @Volatile private var grindSamples = 0
    @Volatile private var tickSamples = 0
    @Volatile private var tickHigh = true
    @Volatile private var bumpSamples = 0
    @Volatile private var winSamples = 0

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun updateTelemetry(
        rpm: Float,
        throttle: Float,
        screech: Float,
        speedMps: Float,
        cylinders: Int,
        engineState: EngineState,
        isReverse: Boolean,
        rearDistM: Float,
    ) {
        targetRpm = rpm
        targetThrottle = throttle.coerceIn(0f, 1f)
        targetScreech = screech.coerceIn(0f, 1f)
        targetSpeedMps = speedMps
        targetCylinders = cylinders
        targetEngineState = engineState
        reverseActive = isReverse
        reverseSensorDistM = rearDistM
    }

    fun triggerEvent(event: AudioEvent) {
        when (event) {
            AudioEvent.STARTER_CRANK -> crankSamples = (sampleRate * 0.45f).toInt()
            AudioEvent.ENGINE_START -> crankSamples = 0
            AudioEvent.ENGINE_STALL -> stallSamples = (sampleRate * 0.38f).toInt()
            AudioEvent.SHIFT_CLEAN -> shiftClunkSamples = (sampleRate * 0.08f).toInt()
            AudioEvent.SHIFT_GRIND -> grindSamples = (sampleRate * 0.28f).toInt()
            AudioEvent.HORN_ON -> hornActive = true
            AudioEvent.HORN_OFF -> hornActive = false
            AudioEvent.TICK_ON -> {
                tickHigh = true
                tickSamples = (sampleRate * 0.025f).toInt()
            }
            AudioEvent.TICK_OFF -> {
                tickHigh = false
                tickSamples = (sampleRate * 0.022f).toInt()
            }
            AudioEvent.BUMP -> bumpSamples = (sampleRate * 0.20f).toInt()
            AudioEvent.CHALLENGE_WIN -> winSamples = (sampleRate * 0.55f).toInt()
        }
    }

    fun start() {
        if (running) return
        running = true
        audioThread = Thread({
            runLoop()
        }, "AtlasEngineAudio").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        hornActive = false
        try {
            audioThread?.join(250L)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        releaseTrack()
    }

    private fun releaseTrack() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    private fun runLoop() {
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBufBytes <= 0) return

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(maxOf(minBufBytes, bufferSamples * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        audioTrack = track
        try {
            track.play()
        } catch (_: Throwable) {
            releaseTrack()
            return
        }

        val pcm = ShortArray(bufferSamples)
        var phase1 = 0.0
        var phase2 = 0.0
        var phaseSub = 0.0
        var hornPhaseA = 0.0
        var hornPhaseB = 0.0
        var screechPhase = 0.0
        var beepTimer = 0
        var beepOnSamples = 0
        var smoothedRpm = 0f
        var winElapsed = 0
        val twoPi = 2.0 * PI
        val invSampleRate = 1.0 / sampleRate

        while (running) {
            val isMuted = muted
            val engState = targetEngineState
            val tRpm = targetRpm
            val throttle = targetThrottle
            val cylFactor = if (targetCylinders >= 6) 3.0 else 2.0
            val screech = targetScreech
            val windVol = (kotlin.math.abs(targetSpeedMps) / 65f).coerceIn(0f, 1f) * 0.08f
            val revActive = reverseActive
            val revDist = reverseSensorDistM

            for (i in pcm.indices) {
                smoothedRpm += (tRpm - smoothedRpm) * 0.008f
                var sample = 0.0

                if (!isMuted) {
                    // 1. Continuous engine harmonic synthesis
                    if (engState == EngineState.RUNNING && smoothedRpm > 80f) {
                        val baseHz = (smoothedRpm / 60.0) * cylFactor
                        phase1 = (phase1 + twoPi * baseHz * invSampleRate) % twoPi
                        phase2 = (phase2 + twoPi * (baseHz * 2.0) * invSampleRate) % twoPi
                        phaseSub = (phaseSub + twoPi * (baseHz * 0.5) * invSampleRate) % twoPi

                        val load = 0.35 + throttle * 0.65
                        val raw = sin(phase1) * 0.55 +
                            sin(phase2) * (0.22 + throttle * 0.28) +
                            sin(phaseSub) * 0.28 +
                            (if (throttle > 0.3f) (Random.nextDouble(-1.0, 1.0) * 0.06 * throttle) else 0.0)

                        // Soft waveshaping for warm exhaust growl
                        val shaped = kotlin.math.tanh(raw * (1.2 + throttle * 1.4))
                        sample += shaped * (0.20 + 0.14 * load)
                    }

                    // 2. Starter crank
                    if (crankSamples > 0) {
                        crankSamples--
                        val pulse = if ((crankSamples / 1600) % 2 == 0) 1.0 else 0.3
                        val crankHz = 110.0 + pulse * 45.0
                        phase1 = (phase1 + twoPi * crankHz * invSampleRate) % twoPi
                        sample += sin(phase1) * 0.26 * pulse + Random.nextDouble(-0.08, 0.08)
                    }

                    // 3. Stall sputter
                    if (stallSamples > 0) {
                        stallSamples--
                        val env = stallSamples / (sampleRate * 0.38)
                        sample += (sin(phaseSub) * 0.35 + Random.nextDouble(-0.18, 0.18)) * env
                    }

                    // 4. Clean mechanical shift clunk
                    if (shiftClunkSamples > 0) {
                        shiftClunkSamples--
                        val env = shiftClunkSamples / (sampleRate * 0.08)
                        sample += (sin(shiftClunkSamples * 0.045) * 0.28 + Random.nextDouble(-0.12, 0.12)) * env * env
                    }

                    // 5. Gear grind (shifted without clutch!)
                    if (grindSamples > 0) {
                        grindSamples--
                        val env = grindSamples / (sampleRate * 0.28)
                        val buzz = sin(grindSamples * 0.19) * sin(grindSamples * 0.037)
                        sample += (buzz * 0.38 + Random.nextDouble(-0.18, 0.18)) * env
                    }

                    // 6. Dual-tone car horn
                    if (hornActive) {
                        hornPhaseA = (hornPhaseA + twoPi * 415.0 * invSampleRate) % twoPi
                        hornPhaseB = (hornPhaseB + twoPi * 520.0 * invSampleRate) % twoPi
                        sample += (kotlin.math.tanh((sin(hornPhaseA) + sin(hornPhaseB)) * 1.4)) * 0.28
                    }

                    // 7. Turn signal tick-tock
                    if (tickSamples > 0) {
                        tickSamples--
                        val env = tickSamples / (sampleRate * 0.025)
                        val freq = if (tickHigh) 1150.0 else 860.0
                        sample += sin(tickSamples * twoPi * freq * invSampleRate) * 0.18 * env
                    }

                    // 8. Tire screech + wind rush
                    if (screech > 0.05f) {
                        screechPhase = (screechPhase + twoPi * (1480.0 + screech * 280.0) * invSampleRate) % twoPi
                        sample += (sin(screechPhase) * 0.5 + Random.nextDouble(-0.3, 0.3)) * screech * 0.16
                    }
                    if (windVol > 0.005f) {
                        sample += Random.nextDouble(-1.0, 1.0) * windVol
                    }

                    // 9. Ultrasonic reverse backup sensor beep (Marcharyal!)
                    if (revActive && revDist < 7.5f) {
                        val periodSamples = when {
                            revDist < 1.3f -> (sampleRate * 0.11f).toInt()
                            revDist < 2.6f -> (sampleRate * 0.22f).toInt()
                            revDist < 4.5f -> (sampleRate * 0.42f).toInt()
                            else -> (sampleRate * 0.68f).toInt()
                        }
                        if (beepTimer <= 0) {
                            beepTimer = periodSamples
                            beepOnSamples = if (revDist < 1.3f) periodSamples else (sampleRate * 0.08f).toInt()
                        }
                        beepTimer--
                        if (beepOnSamples > 0) {
                            beepOnSamples--
                            sample += sin(beepOnSamples * twoPi * 1950.0 * invSampleRate) * 0.18
                        }
                    } else {
                        beepTimer = 0
                        beepOnSamples = 0
                    }

                    // 10. Bump thud
                    if (bumpSamples > 0) {
                        bumpSamples--
                        val env = bumpSamples / (sampleRate * 0.20)
                        sample += (sin(bumpSamples * 0.03) * 0.45 + Random.nextDouble(-0.2, 0.2)) * env
                    }

                    // 11. Challenge win chime
                    if (winSamples > 0) {
                        winSamples--
                        winElapsed++
                        val freq = when {
                            winElapsed < sampleRate * 0.14 -> 523.25
                            winElapsed < sampleRate * 0.28 -> 659.25
                            else -> 783.99
                        }
                        val env = (winSamples / (sampleRate * 0.55)).coerceIn(0.0, 1.0)
                        sample += sin(winElapsed * twoPi * freq * invSampleRate) * 0.22 * env
                    } else {
                        winElapsed = 0
                    }
                }

                pcm[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
            }

            try {
                track.write(pcm, 0, pcm.size)
            } catch (_: Throwable) {
                break
            }
        }

        releaseTrack()
    }
}
