package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.StereoTestMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.sin

class StereoTonePlayer(private val scope: CoroutineScope) {

    private val _mode = MutableStateFlow(StereoTestMode.IDLE)
    val mode: StateFlow<StereoTestMode> = _mode.asStateFlow()

    private var playJob: Job? = null

    fun startFinderPing(targetMode: StereoTestMode, loudMode: Boolean) {
        stop()
        _mode.value = targetMode
        val amplitude = if (loudMode) 0.90 else 0.42

        playJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 44100
            val bufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 5)

            val track = createTrack(sampleRate, bufSize) ?: run {
                _mode.value = StereoTestMode.IDLE
                return@launch
            }

            try {
                track.play()
                val chunkFrames = 2205 // 50ms chunks for fast cancellation
                val pcm = ShortArray(chunkFrames * 2)
                var globalFrame = 0L

                val leftGain = when (targetMode) {
                    StereoTestMode.PING_LEFT, StereoTestMode.PING_BOTH -> 1.0
                    else -> 0.0
                }
                val rightGain = when (targetMode) {
                    StereoTestMode.PING_RIGHT, StereoTestMode.PING_BOTH -> 1.0
                    else -> 0.0
                }

                // Loop pulsing acoustic chime (safe ramp-up over first 0.5s)
                while (isActive) {
                    for (i in 0 until chunkFrames) {
                        val t = globalFrame.toDouble() / sampleRate.toDouble()
                        val cyclePos = t % 1.0
                        val ramp = (t / 0.5).coerceIn(0.15, 1.0)

                        // Double crisp ping at 2450Hz -> 3150Hz (easily audible even if earbud is under a cushion)
                        val env = when {
                            cyclePos < 0.16 -> sin((cyclePos / 0.16) * PI)
                            cyclePos in 0.24..0.42 -> sin(((cyclePos - 0.24) / 0.18) * PI)
                            else -> 0.0
                        }
                        val freq = if (cyclePos < 0.20) 2450.0 else 3150.0
                        val sample = sin(2.0 * PI * freq * t) * env * amplitude * ramp
                        val leftVal = (sample * leftGain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                        val rightVal = (sample * rightGain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                        pcm[i * 2] = leftVal
                        pcm[i * 2 + 1] = rightVal
                        globalFrame++
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } finally {
                releaseTrack(track)
                if (_mode.value == targetMode) {
                    _mode.value = StereoTestMode.IDLE
                }
            }
        }
    }

    fun startStereoTest(targetMode: StereoTestMode) {
        stop()
        _mode.value = targetMode

        playJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 44100
            val bufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 4)

            val track = createTrack(sampleRate, bufSize) ?: run {
                _mode.value = StereoTestMode.IDLE
                return@launch
            }

            try {
                track.play()
                val durationSec = if (targetMode == StereoTestMode.TEST_SWEEP) 3.2 else 1.8
                val totalFrames = (sampleRate * durationSec).toInt()
                val chunkFrames = 1470
                val pcm = ShortArray(chunkFrames * 2)
                var frame = 0

                while (isActive && frame < totalFrames) {
                    val count = minOf(chunkFrames, totalFrames - frame)
                    for (i in 0 until count) {
                        val progress = (frame + i).toDouble() / totalFrames.toDouble()
                        val t = (frame + i).toDouble() / sampleRate.toDouble()
                        val envelope = when {
                            progress < 0.08 -> progress / 0.08
                            progress > 0.90 -> (1.0 - progress) / 0.10
                            else -> 1.0
                        }
                        val (lGain, rGain, freq) = when (targetMode) {
                            StereoTestMode.TEST_LEFT -> Triple(1.0, 0.0, 440.0 + 110.0 * sin(2 * PI * 0.5 * t))
                            StereoTestMode.TEST_RIGHT -> Triple(0.0, 1.0, 523.25 + 110.0 * sin(2 * PI * 0.5 * t))
                            StereoTestMode.TEST_SWEEP -> {
                                // Smooth pan Left -> Center -> Right
                                val panL = (1.0 - progress).coerceIn(0.0, 1.0)
                                val panR = progress.coerceIn(0.0, 1.0)
                                val sweepFreq = 260.0 + 480.0 * progress
                                Triple(panL, panR, sweepFreq)
                            }
                            else -> Triple(0.0, 0.0, 440.0)
                        }
                        val wave = sin(2.0 * PI * freq * t) * 0.45 * envelope
                        pcm[i * 2] = (wave * lGain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                        pcm[i * 2 + 1] = (wave * rGain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(pcm, 0, count * 2)
                    frame += count
                }
            } finally {
                releaseTrack(track)
                if (_mode.value == targetMode) {
                    _mode.value = StereoTestMode.IDLE
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        _mode.value = StereoTestMode.IDLE
    }

    private fun createTrack(sampleRate: Int, bufferSize: Int): AudioTrack? {
        return runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull()
    }

    private fun releaseTrack(track: AudioTrack) {
        runCatching {
            track.pause()
            track.flush()
            track.stop()
        }
        runCatching { track.release() }
    }
}
