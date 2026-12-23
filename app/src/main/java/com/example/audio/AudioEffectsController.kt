package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.model.AudioFxStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class AudioEffectsController(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    private var minBandLevelMb: Short = -1500
    private var maxBandLevelMb: Short = 1500
    private var hardwareBandCount: Int = 5

    private val _fxStatus = MutableStateFlow(AudioFxStatus.RESTRICTED_FALLBACK)
    val fxStatus: StateFlow<AudioFxStatus> = _fxStatus.asStateFlow()

    private val _bandFrequencies = MutableStateFlow(listOf(60, 230, 910, 3600, 14000))
    val bandFrequencies: StateFlow<List<Int>> = _bandFrequencies.asStateFlow()

    private val _volumeFraction = MutableStateFlow(readSystemVolume())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private var isUserEnabled: Boolean = true
    private var lastGainsDb: List<Float> = List(5) { 0f }
    private var lastBassStrength: Int = 0
    private var lastVirtualizerStrength: Int = 0

    fun initialize() {
        release()
        try {
            val eq = Equalizer(0, 0).apply { enabled = isUserEnabled }
            equalizer = eq
            hardwareBandCount = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            if (range != null && range.size >= 2) {
                minBandLevelMb = range[0]
                maxBandLevelMb = range[1]
            }
            val freqs = (0 until minOf(hardwareBandCount, 5)).map { idx ->
                val hz = eq.getCenterFreq(idx.toShort()) / 1000
                hz.coerceAtLeast(20)
            }
            if (freqs.size == 5) {
                _bandFrequencies.value = freqs
            }

            bassBoost = runCatching {
                BassBoost(0, 0).apply { enabled = isUserEnabled }
            }.getOrNull()

            virtualizer = runCatching {
                Virtualizer(0, 0).apply { enabled = isUserEnabled }
            }.getOrNull()

            _fxStatus.value = if (isUserEnabled) {
                AudioFxStatus.ACTIVE_GLOBAL
            } else {
                AudioFxStatus.DISABLED_BY_USER
            }
            reapplyAll()
        } catch (_: Exception) {
            // Some devices/emulators disallow global session 0 AudioFX attachment.
            equalizer = null
            bassBoost = null
            virtualizer = null
            _fxStatus.value = if (isUserEnabled) {
                AudioFxStatus.RESTRICTED_FALLBACK
            } else {
                AudioFxStatus.DISABLED_BY_USER
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        isUserEnabled = enabled
        if (equalizer == null && enabled) {
            initialize()
            return
        }
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled }
        runCatching { virtualizer?.enabled = enabled }
        _fxStatus.value = when {
            !enabled -> AudioFxStatus.DISABLED_BY_USER
            equalizer != null -> AudioFxStatus.ACTIVE_GLOBAL
            else -> AudioFxStatus.RESTRICTED_FALLBACK
        }
        if (enabled) reapplyAll()
    }

    fun applyBandGains(gainsDb: List<Float>) {
        lastGainsDb = gainsDb
        val eq = equalizer ?: return
        if (!isUserEnabled) return
        val maxGainRef = 10f
        try {
            val count = minOf(hardwareBandCount, gainsDb.size)
            for (i in 0 until count) {
                val normalized = (gainsDb[i] / maxGainRef).coerceIn(-1f, 1f)
                val targetMb = if (normalized >= 0f) {
                    (normalized * maxBandLevelMb).roundToInt()
                } else {
                    (-normalized * minBandLevelMb).roundToInt()
                }.coerceIn(minBandLevelMb.toInt(), maxBandLevelMb.toInt())
                eq.setBandLevel(i.toShort(), targetMb.toShort())
            }
        } catch (_: Exception) {
            _fxStatus.value = AudioFxStatus.RESTRICTED_FALLBACK
        }
    }

    fun applyBassBoost(strength: Int) {
        lastBassStrength = strength.coerceIn(0, 1000)
        val bb = bassBoost ?: return
        if (!isUserEnabled) return
        runCatching {
            if (bb.strengthSupported) {
                bb.setStrength(lastBassStrength.toShort())
            }
        }
    }

    fun applyVirtualizer(strength: Int) {
        lastVirtualizerStrength = strength.coerceIn(0, 1000)
        val virt = virtualizer ?: return
        if (!isUserEnabled) return
        runCatching {
            if (virt.strengthSupported) {
                virt.setStrength(lastVirtualizerStrength.toShort())
            }
        }
    }

    fun refreshVolume() {
        _volumeFraction.value = readSystemVolume()
    }

    fun setSystemVolume(fraction: Float) {
        val manager = audioManager ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * max).roundToInt().coerceIn(0, max)
        runCatching {
            manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        _volumeFraction.value = target.toFloat() / max.toFloat()
    }

    private fun readSystemVolume(): Float {
        val manager = audioManager ?: return 0.5f
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return current.toFloat() / max.toFloat()
    }

    private fun reapplyAll() {
        applyBandGains(lastGainsDb)
        applyBassBoost(lastBassStrength)
        applyVirtualizer(lastVirtualizerStrength)
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }
}
