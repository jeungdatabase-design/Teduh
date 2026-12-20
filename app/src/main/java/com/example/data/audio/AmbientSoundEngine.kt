package com.example.data.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.AmbientSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural ambient sound generator (zero bundled audio files).
 * Mirrors Teduh's WebAudio synthesis:
 * - Hujan: damped pink noise + slowly modulated low brown rumble
 * - Ombak: lowpass brown noise with slow ocean-wave amplitude LFO
 * - Angin: resonant bandpass brown noise with drifting center-frequency LFO
 */
class AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val trackLock = Any()
    private var playbackJob: Job? = null
    private var activeTrack: AudioTrack? = null
    @Volatile
    private var masterVolume: Float = 0.7f
    @Volatile
    private var currentSound: AmbientSound = AmbientSound.OFF

    fun setVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1f)
    }

    fun play(sound: AmbientSound) {
        if (sound == currentSound && playbackJob?.isActive == true) return
        stop()
        currentSound = sound
        if (sound == AmbientSound.OFF) return

        playbackJob = scope.launch {
            val sampleRate = 22_050
            val minBufBytes = AudioTrack.getMinBufferSize(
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
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            if (!isActive) {
                runCatching { track.release() }
                return@launch
            }

            synchronized(trackLock) {
                activeTrack = track
            }

            try {
                track.play()
                val chunkSamples = 1024
                val buffer = ShortArray(chunkSamples)
                val rng = Random(System.nanoTime())

                // Pink noise state (Paul Kellet's filter)
                var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
                var b3 = 0.0; var b4 = 0.0; var b5 = 0.0; var b6 = 0.0
                // Brown noise state
                var brown1 = 0.0
                var brown2 = 0.0
                // Filter states
                var hpPrevIn = 0.0; var hpPrevOut = 0.0
                var lpRain = 0.0; var lpRumble = 0.0
                var lpWave = 0.0
                var bp1 = 0.0; var bp2 = 0.0

                var phase = 0.0
                var fade = 0.0
                val fadeStep = 1.0 / (sampleRate * 2.0) // 2s smooth fade-in
                var smoothedVol = masterVolume.toDouble()
                val invSr = 1.0 / sampleRate
                val blockSize = 32
                var rainLfo = 0.30
                var rainLfoStep = 0.0
                var waveLfo = 0.55
                var waveLfoStep = 0.0
                var windF = 2.0 * sin(PI * (380.0 / sampleRate))
                var windFStep = 0.0

                while (isActive) {
                    val targetVol = masterVolume.toDouble()
                    var i = 0
                    while (i < chunkSamples) {
                        val blockEnd = (i + blockSize).coerceAtMost(chunkSamples)
                        val span = (blockEnd - i).toDouble()
                        val nextPhase = phase + span * invSr
                        when (sound) {
                            AmbientSound.RAIN -> {
                                val nextLfo = 0.30 + 0.06 * sin(2.0 * PI * 0.12 * nextPhase)
                                rainLfoStep = (nextLfo - rainLfo) / span
                            }
                            AmbientSound.WAVES -> {
                                val nextLfo = 0.55 + 0.28 * sin(2.0 * PI * 0.11 * nextPhase)
                                waveLfoStep = (nextLfo - waveLfo) / span
                            }
                            AmbientSound.WIND -> {
                                val freq = 380.0 + 150.0 * sin(2.0 * PI * 0.06 * nextPhase)
                                val nextF = 2.0 * sin(PI * (freq * invSr).coerceIn(0.005, 0.45))
                                windFStep = (nextF - windF) / span
                            }
                            AmbientSound.OFF -> Unit
                        }

                        while (i < blockEnd) {
                            fade = (fade + fadeStep).coerceAtMost(1.0)
                            smoothedVol += (targetVol - smoothedVol) * 0.002
                            val w = rng.nextDouble() * 2.0 - 1.0

                            val sample = when (sound) {
                                AmbientSound.RAIN -> {
                                    b0 = 0.99886 * b0 + w * 0.0555179
                                    b1 = 0.99332 * b1 + w * 0.0750759
                                    b2 = 0.96900 * b2 + w * 0.1538520
                                    b3 = 0.86650 * b3 + w * 0.3104856
                                    b4 = 0.55000 * b4 + w * 0.5329522
                                    b5 = -0.7616 * b5 - w * 0.0168980
                                    val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362) * 0.11
                                    b6 = w * 0.115926

                                    // Gentle highpass ~280Hz to reduce mud
                                    val hp = 0.923 * (hpPrevOut + pink - hpPrevIn)
                                    hpPrevIn = pink
                                    hpPrevOut = hp

                                    // Soft lowpass damping ~2800Hz
                                    lpRain += 0.38 * (hp - lpRain)

                                    // Warm low brown rumble modulated slowly
                                    val w2 = rng.nextDouble() * 2.0 - 1.0
                                    brown2 = (brown2 + 0.02 * w2) / 1.02
                                    lpRumble += 0.08 * ((brown2 * 3.5) - lpRumble)
                                    rainLfo += rainLfoStep

                                    (lpRain * 0.34 + lpRumble * rainLfo) * fade * smoothedVol
                                }

                                AmbientSound.WAVES -> {
                                    brown1 = (brown1 + 0.02 * w) / 1.02
                                    val br = brown1 * 3.5
                                    lpWave += 0.16 * (br - lpWave)
                                    waveLfo += waveLfoStep
                                    lpWave * waveLfo * 0.52 * fade * smoothedVol
                                }

                                AmbientSound.WIND -> {
                                    brown1 = (brown1 + 0.02 * w) / 1.02
                                    val br = brown1 * 3.5
                                    windF += windFStep
                                    val low = bp2 + windF * bp1
                                    val high = br - low - 0.72 * bp1
                                    bp1 += windF * high
                                    bp2 = low
                                    bp1 * 0.65 * fade * smoothedVol
                                }

                                AmbientSound.OFF -> 0.0
                            }

                            val clamped = (sample * Short.MAX_VALUE).toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            buffer[i] = clamped.toShort()
                            i++
                        }
                        phase = if (nextPhase > 1000.0) nextPhase - 1000.0 else nextPhase
                    }
                    if (!isActive) break
                    val written = runCatching { track.write(buffer, 0, chunkSamples) }.getOrDefault(-1)
                    if (written < 0) break
                }
            } finally {
                synchronized(trackLock) {
                    if (activeTrack === track) {
                        activeTrack = null
                    }
                    runCatching {
                        track.pause()
                        track.flush()
                        track.stop()
                    }
                    runCatching { track.release() }
                }
            }
        }
    }

    fun stop() {
        currentSound = AmbientSound.OFF
        playbackJob?.cancel()
        playbackJob = null
        synchronized(trackLock) {
            val track = activeTrack
            if (track != null) {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            }
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
