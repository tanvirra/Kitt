package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset synthesizer producing authentic retro Knight Rider cockpit audio:
 * turbine engine ignition spool-up, shutdown wind-down, sequential switch relay ticks,
 * distinct console button beeps, and turbo-boost chimes.
 */
class KittSoundFx {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile var enabled: Boolean = true

    fun playButtonClick() {
        if (!enabled) return
        playSweep(startHz = 880.0, endHz = 1220.0, durationMs = 45, gain = 0.16)
    }

    fun playSwitchRelay(index: Int = 0) {
        if (!enabled) return
        val base = 420.0 + (index.coerceIn(0, 12) * 58.0)
        playSweep(startHz = base, endHz = base * 1.24, durationMs = 55, gain = 0.16)
    }

    fun playCreamSwitchTap() {
        if (!enabled) return
        playSweep(startHz = 680.0, endHz = 1040.0, durationMs = 60, gain = 0.17)
    }

    fun playRedSwitchTap() {
        if (!enabled) return
        playSweep(startHz = 520.0, endHz = 780.0, durationMs = 65, gain = 0.18)
    }

    fun playCruiseModeTap() {
        if (!enabled) return
        scope.launch {
            playToneSync(startHz = 600.0, endHz = 840.0, durationMs = 65, gain = 0.16)
            playToneSync(startHz = 840.0, endHz = 1080.0, durationMs = 75, gain = 0.14)
        }
    }

    fun playEngineIgnition() {
        if (!enabled) return
        scope.launch {
            // Iconic Knight Rider dual-stage turbine spool-up + harmonic lock chime
            playTurbineSweepSync(startHz = 95.0, endHz = 420.0, durationMs = 980, gain = 0.24)
            playToneSync(startHz = 520.0, endHz = 1040.0, durationMs = 150, gain = 0.18)
            playToneSync(startHz = 1040.0, endHz = 1320.0, durationMs = 180, gain = 0.15)
        }
    }

    fun playEngineShutdown() {
        if (!enabled) return
        scope.launch {
            playTurbineSweepSync(startHz = 360.0, endHz = 72.0, durationMs = 620, gain = 0.20)
        }
    }

    fun playCommsEngage() {
        if (!enabled) return
        playSweep(startHz = 540.0, endHz = 1040.0, durationMs = 95, gain = 0.18)
    }

    fun playTurboChime() {
        if (!enabled) return
        scope.launch {
            playToneSync(startHz = 440.0, endHz = 880.0, durationMs = 110, gain = 0.18)
            playToneSync(startHz = 880.0, endHz = 1320.0, durationMs = 130, gain = 0.16)
        }
    }

    fun playTransmissionDone() {
        if (!enabled) return
        playSweep(startHz = 960.0, endHz = 620.0, durationMs = 70, gain = 0.12)
    }

    private fun playSweep(startHz: Double, endHz: Double, durationMs: Int, gain: Double) {
        scope.launch {
            playToneSync(startHz, endHz, durationMs, gain)
        }
    }

    private fun playToneSync(startHz: Double, endHz: Double, durationMs: Int, gain: Double) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = startHz + (endHz - startHz) * t
                phase += (2.0 * PI * freq) / sampleRate
                val env = (1.0 - exp(-t * 28.0)) * (1.0 - t)
                val sample = sin(phase) * env * gain
                pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(
                    Short.MIN_VALUE.toInt(),
                    Short.MAX_VALUE.toInt()
                ).toShort()
            }
            writePcmBlocking(pcm, sampleRate, durationMs)
        }
    }

    private fun playTurbineSweepSync(startHz: Double, endHz: Double, durationMs: Int, gain: Double) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            var phaseFundamental = 0.0
            var phaseHarmonic = 0.0
            var phaseWhine = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                // Smooth exponential turbine pitch curve
                val curve = t * t
                val baseFreq = startHz + (endHz - startHz) * curve
                phaseFundamental += (2.0 * PI * baseFreq) / sampleRate
                phaseHarmonic += (2.0 * PI * (baseFreq * 1.98)) / sampleRate
                phaseWhine += (2.0 * PI * (baseFreq * 3.5)) / sampleRate
                val env = (1.0 - exp(-t * 14.0)) * (1.0 - t * 0.72)
                val mix =
                    sin(phaseFundamental) * 0.56 +
                        sin(phaseHarmonic) * 0.28 +
                        sin(phaseWhine) * 0.16
                val sample = mix * env * gain
                pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(
                    Short.MIN_VALUE.toInt(),
                    Short.MAX_VALUE.toInt()
                ).toShort()
            }
            writePcmBlocking(pcm, sampleRate, durationMs)
        }
    }

    private fun writePcmBlocking(pcm: ShortArray, sampleRate: Int, durationMs: Int) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep(durationMs.toLong() + 25L)
        track.stop()
        track.release()
    }
}
