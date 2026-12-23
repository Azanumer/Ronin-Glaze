package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEffectsController
import com.example.audio.BluetoothMonitor
import com.example.audio.StereoTonePlayer
import com.example.data.PreferencesRepository
import com.example.model.AudioFxStatus
import com.example.model.BluetoothSnapshot
import com.example.model.DefaultEqPresets
import com.example.model.EqPreset
import com.example.model.StereoTestMode
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class GlazeUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val bluetooth: BluetoothSnapshot = BluetoothSnapshot(),
    val eqEnabled: Boolean = true,
    val fxStatus: AudioFxStatus = AudioFxStatus.RESTRICTED_FALLBACK,
    val bandFrequenciesHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val activePresetId: String = DefaultEqPresets.Signature.id,
    val bandGainsDb: List<Float> = DefaultEqPresets.Signature.gainsDb,
    val bassBoost: Int = DefaultEqPresets.Signature.bassBoost,
    val virtualizer: Int = DefaultEqPresets.Signature.virtualizer,
    val customPresets: List<EqPreset> = emptyList(),
    val volumeFraction: Float = 0.6f,
    val stereoTestMode: StereoTestMode = StereoTestMode.IDLE,
    val finderLoudMode: Boolean = false,
    val chargeTimerEndMillis: Long = 0L,
    val chargeTimerRemainingSec: Long = 0L,
    val chargeTimerLabel: String = "",
    val chargeTimerComplete: Boolean = false
) {
    val allPresets: List<EqPreset>
        get() = DefaultEqPresets.all + customPresets

    val activePresetName: String
        get() = allPresets.firstOrNull { it.id == activePresetId }?.name ?: "Custom"
}

class GlazeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val bluetoothMonitor = BluetoothMonitor(application.applicationContext)
    private val audioFx = AudioEffectsController(application.applicationContext)
    private val tonePlayer = StereoTonePlayer(viewModelScope)

    private val _uiState = MutableStateFlow(GlazeUiState())
    val uiState: StateFlow<GlazeUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = prefsRepo.preferences.first()
            bluetoothMonitor.setPreferredDeviceAddress(saved.preferredDeviceAddress)
            _uiState.update {
                it.copy(
                    themeMode = saved.themeMode,
                    eqEnabled = saved.eqEnabled,
                    activePresetId = saved.activePresetId,
                    bandGainsDb = saved.bandGainsDb,
                    bassBoost = saved.bassBoost,
                    virtualizer = saved.virtualizer,
                    customPresets = saved.customPresets,
                    finderLoudMode = saved.finderLoudMode,
                    chargeTimerEndMillis = saved.chargeTimerEndMillis,
                    chargeTimerLabel = saved.chargeTimerLabel
                )
            }
            audioFx.setEnabled(saved.eqEnabled)
            audioFx.applyBandGains(saved.bandGainsDb)
            audioFx.applyBassBoost(saved.bassBoost)
            audioFx.applyVirtualizer(saved.virtualizer)
            if (saved.chargeTimerEndMillis > System.currentTimeMillis()) {
                startCountdownLoop(saved.chargeTimerEndMillis, saved.chargeTimerLabel)
            }
        }

        bluetoothMonitor.start()
        audioFx.initialize()

        viewModelScope.launch {
            bluetoothMonitor.snapshot.collect { snap ->
                _uiState.update { it.copy(bluetooth = snap) }
            }
        }
        viewModelScope.launch {
            audioFx.fxStatus.collect { status ->
                _uiState.update { it.copy(fxStatus = status) }
            }
        }
        viewModelScope.launch {
            audioFx.bandFrequencies.collect { freqs ->
                _uiState.update { it.copy(bandFrequenciesHz = freqs) }
            }
        }
        viewModelScope.launch {
            audioFx.volumeFraction.collect { vol ->
                _uiState.update { it.copy(volumeFraction = vol) }
            }
        }
        viewModelScope.launch {
            tonePlayer.mode.collect { mode ->
                _uiState.update { it.copy(stereoTestMode = mode) }
            }
        }
    }

    fun refreshBluetoothAndVolume() {
        bluetoothMonitor.refresh()
        audioFx.refreshVolume()
    }

    fun selectPreferredDevice(address: String?) {
        bluetoothMonitor.setPreferredDeviceAddress(address)
        viewModelScope.launch {
            prefsRepo.setPreferredDeviceAddress(address)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setEqEnabled(enabled: Boolean) {
        _uiState.update { it.copy(eqEnabled = enabled) }
        audioFx.setEnabled(enabled)
        viewModelScope.launch { prefsRepo.setEqEnabled(enabled) }
    }

    fun applyPreset(preset: EqPreset) {
        _uiState.update {
            it.copy(
                activePresetId = preset.id,
                bandGainsDb = preset.gainsDb,
                bassBoost = preset.bassBoost,
                virtualizer = preset.virtualizer
            )
        }
        audioFx.applyBandGains(preset.gainsDb)
        audioFx.applyBassBoost(preset.bassBoost)
        audioFx.applyVirtualizer(preset.virtualizer)
        viewModelScope.launch {
            prefsRepo.saveAudioTuning(preset.id, preset.gainsDb, preset.bassBoost, preset.virtualizer)
        }
    }

    fun updateBandGain(index: Int, gainDb: Float) {
        val current = _uiState.value
        val updated = current.bandGainsDb.toMutableList()
        if (index !in updated.indices) return
        updated[index] = gainDb.coerceIn(-10f, 10f)
        _uiState.update {
            it.copy(activePresetId = "custom", bandGainsDb = updated)
        }
        audioFx.applyBandGains(updated)
        viewModelScope.launch {
            prefsRepo.saveAudioTuning("custom", updated, current.bassBoost, current.virtualizer)
        }
    }

    fun updateBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        val current = _uiState.value
        _uiState.update { it.copy(bassBoost = clamped, activePresetId = "custom") }
        audioFx.applyBassBoost(clamped)
        viewModelScope.launch {
            prefsRepo.saveAudioTuning("custom", current.bandGainsDb, clamped, current.virtualizer)
        }
    }

    fun updateVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        val current = _uiState.value
        _uiState.update { it.copy(virtualizer = clamped, activePresetId = "custom") }
        audioFx.applyVirtualizer(clamped)
        viewModelScope.launch {
            prefsRepo.saveAudioTuning("custom", current.bandGainsDb, current.bassBoost, clamped)
        }
    }

    fun saveCustomPreset(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val current = _uiState.value
        val newPreset = EqPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName.take(22),
            subtitle = "Custom saved preset",
            gainsDb = current.bandGainsDb,
            bassBoost = current.bassBoost,
            virtualizer = current.virtualizer,
            isCustom = true
        )
        val updatedList = (current.customPresets + newPreset).takeLast(6)
        _uiState.update {
            it.copy(customPresets = updatedList, activePresetId = newPreset.id)
        }
        viewModelScope.launch {
            prefsRepo.saveCustomPresets(updatedList)
            prefsRepo.saveAudioTuning(newPreset.id, newPreset.gainsDb, newPreset.bassBoost, newPreset.virtualizer)
        }
    }

    fun deleteCustomPreset(presetId: String) {
        val current = _uiState.value
        val updatedList = current.customPresets.filterNot { it.id == presetId }
        val nextActiveId = if (current.activePresetId == presetId) DefaultEqPresets.Signature.id else current.activePresetId
        _uiState.update { it.copy(customPresets = updatedList, activePresetId = nextActiveId) }
        viewModelScope.launch {
            prefsRepo.saveCustomPresets(updatedList)
        }
    }

    fun setSystemVolume(fraction: Float) {
        audioFx.setSystemVolume(fraction)
    }

    fun setFinderLoudMode(loud: Boolean) {
        _uiState.update { it.copy(finderLoudMode = loud) }
        viewModelScope.launch { prefsRepo.setFinderLoudMode(loud) }
        // Stop active ping when toggling safety level
        if (_uiState.value.stereoTestMode in listOf(
                StereoTestMode.PING_LEFT,
                StereoTestMode.PING_RIGHT,
                StereoTestMode.PING_BOTH
            )
        ) {
            tonePlayer.stop()
        }
    }

    fun toggleFinderPing(mode: StereoTestMode) {
        if (_uiState.value.stereoTestMode == mode) {
            tonePlayer.stop()
        } else {
            tonePlayer.startFinderPing(mode, _uiState.value.finderLoudMode)
        }
    }

    fun playStereoTest(mode: StereoTestMode) {
        if (_uiState.value.stereoTestMode == mode) {
            tonePlayer.stop()
        } else {
            tonePlayer.startStereoTest(mode)
        }
    }

    fun stopStereoAudio() {
        tonePlayer.stop()
    }

    fun startChargeTimer(durationMinutes: Int, label: String) {
        val endMillis = System.currentTimeMillis() + (durationMinutes * 60L * 1000L)
        viewModelScope.launch {
            prefsRepo.setChargeTimer(endMillis, label)
        }
        startCountdownLoop(endMillis, label)
    }

    fun cancelChargeTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update {
            it.copy(
                chargeTimerEndMillis = 0L,
                chargeTimerRemainingSec = 0L,
                chargeTimerLabel = "",
                chargeTimerComplete = false
            )
        }
        viewModelScope.launch {
            prefsRepo.setChargeTimer(0L, "")
        }
    }

    private fun startCountdownLoop(endMillis: Long, label: String) {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                chargeTimerEndMillis = endMillis,
                chargeTimerLabel = label,
                chargeTimerComplete = false
            )
        }
        timerJob = viewModelScope.launch {
            while (true) {
                val remSec = ((endMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                _uiState.update { it.copy(chargeTimerRemainingSec = remSec) }
                if (remSec <= 0L) {
                    _uiState.update { it.copy(chargeTimerComplete = true) }
                    break
                }
                delay(1000L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        tonePlayer.stop()
        bluetoothMonitor.stop()
        audioFx.release()
    }
}
