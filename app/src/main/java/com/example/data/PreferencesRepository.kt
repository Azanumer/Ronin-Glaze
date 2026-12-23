package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DefaultEqPresets
import com.example.model.EqPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.glazeDataStore: DataStore<Preferences> by preferencesDataStore(name = "glaze_mate_prefs")

data class StoredPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val eqEnabled: Boolean = true,
    val activePresetId: String = DefaultEqPresets.Signature.id,
    val bandGainsDb: List<Float> = DefaultEqPresets.Signature.gainsDb,
    val bassBoost: Int = DefaultEqPresets.Signature.bassBoost,
    val virtualizer: Int = DefaultEqPresets.Signature.virtualizer,
    val customPresets: List<EqPreset> = emptyList(),
    val preferredDeviceAddress: String? = null,
    val chargeTimerEndMillis: Long = 0L,
    val chargeTimerLabel: String = "",
    val finderLoudMode: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val ACTIVE_PRESET_ID = stringPreferencesKey("active_preset_id")
        val BAND_GAINS = stringPreferencesKey("band_gains_csv")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val CUSTOM_PRESETS = stringPreferencesKey("custom_presets_raw")
        val PREFERRED_DEVICE_ADDRESS = stringPreferencesKey("preferred_device_address")
        val CHARGE_TIMER_END = longPreferencesKey("charge_timer_end_millis")
        val CHARGE_TIMER_LABEL = stringPreferencesKey("charge_timer_label")
        val FINDER_LOUD_MODE = booleanPreferencesKey("finder_loud_mode")
    }

    val preferences: Flow<StoredPreferences> = context.glazeDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
        val gainsCsv = prefs[Keys.BAND_GAINS]
        val parsedGains = parseGains(gainsCsv) ?: DefaultEqPresets.Signature.gainsDb
        val customPresets = parseCustomPresets(prefs[Keys.CUSTOM_PRESETS])

        StoredPreferences(
            themeMode = themeMode,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            activePresetId = prefs[Keys.ACTIVE_PRESET_ID] ?: DefaultEqPresets.Signature.id,
            bandGainsDb = parsedGains,
            bassBoost = (prefs[Keys.BASS_BOOST] ?: DefaultEqPresets.Signature.bassBoost).coerceIn(0, 1000),
            virtualizer = (prefs[Keys.VIRTUALIZER] ?: DefaultEqPresets.Signature.virtualizer).coerceIn(0, 1000),
            customPresets = customPresets,
            preferredDeviceAddress = prefs[Keys.PREFERRED_DEVICE_ADDRESS],
            chargeTimerEndMillis = prefs[Keys.CHARGE_TIMER_END] ?: 0L,
            chargeTimerLabel = prefs[Keys.CHARGE_TIMER_LABEL] ?: "",
            finderLoudMode = prefs[Keys.FINDER_LOUD_MODE] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.glazeDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.glazeDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun saveAudioTuning(
        presetId: String,
        gainsDb: List<Float>,
        bassBoost: Int,
        virtualizer: Int
    ) {
        context.glazeDataStore.edit {
            it[Keys.ACTIVE_PRESET_ID] = presetId
            it[Keys.BAND_GAINS] = gainsDb.joinToString(",") { g -> "%.2f".format(g) }
            it[Keys.BASS_BOOST] = bassBoost.coerceIn(0, 1000)
            it[Keys.VIRTUALIZER] = virtualizer.coerceIn(0, 1000)
        }
    }

    suspend fun saveCustomPresets(presets: List<EqPreset>) {
        context.glazeDataStore.edit {
            it[Keys.CUSTOM_PRESETS] = serializeCustomPresets(presets)
        }
    }

    suspend fun setPreferredDeviceAddress(address: String?) {
        context.glazeDataStore.edit {
            if (address.isNullOrBlank()) {
                it.remove(Keys.PREFERRED_DEVICE_ADDRESS)
            } else {
                it[Keys.PREFERRED_DEVICE_ADDRESS] = address
            }
        }
    }

    suspend fun setChargeTimer(endMillis: Long, label: String) {
        context.glazeDataStore.edit {
            it[Keys.CHARGE_TIMER_END] = endMillis
            it[Keys.CHARGE_TIMER_LABEL] = label
        }
    }

    suspend fun setFinderLoudMode(loud: Boolean) {
        context.glazeDataStore.edit { it[Keys.FINDER_LOUD_MODE] = loud }
    }

    private fun parseGains(csv: String?): List<Float>? {
        if (csv.isNullOrBlank()) return null
        val list = csv.split(",").mapNotNull { it.trim().toFloatOrNull() }
        return if (list.size == 5) list else null
    }

    // Simple delimiter-safe serialization: id|name|bass|virt|g0,g1,g2,g3,g4 per line
    private fun serializeCustomPresets(presets: List<EqPreset>): String {
        return presets.joinToString("\n") { p ->
            val safeName = p.name.replace("|", " ").replace("\n", " ").trim()
            val gains = p.gainsDb.take(5).joinToString(",") { "%.2f".format(it) }
            "${p.id}|$safeName|${p.bassBoost}|${p.virtualizer}|$gains"
        }
    }

    private fun parseCustomPresets(raw: String?): List<EqPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 5) return@mapNotNull null
            val gains = parseGains(parts[4]) ?: return@mapNotNull null
            val bass = parts[2].toIntOrNull()?.coerceIn(0, 1000) ?: 0
            val virt = parts[3].toIntOrNull()?.coerceIn(0, 1000) ?: 0
            EqPreset(
                id = parts[0],
                name = parts[1],
                subtitle = "Custom saved preset",
                gainsDb = gains,
                bassBoost = bass,
                virtualizer = virt,
                isCustom = true
            )
        }.toList()
    }
}
