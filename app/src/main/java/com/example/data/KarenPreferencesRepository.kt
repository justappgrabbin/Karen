package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BrainMode
import com.example.model.KarenSettings
import com.example.model.ModulePackId
import com.example.model.SarcasmLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.karenDataStore: DataStore<Preferences> by preferencesDataStore(name = "karen_os_prefs")

class KarenPreferencesRepository(private val context: Context) {

    private object Keys {
        val BRAIN_MODE = stringPreferencesKey("brain_mode")
        val AUTO_DOWNLOAD_ON_REQUEST = booleanPreferencesKey("auto_download_on_request")
        val SARCASM_LEVEL = stringPreferencesKey("sarcasm_level")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val HANDS_FREE_LOOP = booleanPreferencesKey("hands_free_loop")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SELECTED_VOICE_ID = stringPreferencesKey("selected_voice_id")
        val INSTALLED_MODULES = stringSetPreferencesKey("installed_modules")
        val PROACTIVE_BRIEFINGS = booleanPreferencesKey("proactive_briefings")
        val PROACTIVE_INTERVAL_MINUTES = intPreferencesKey("proactive_interval_minutes")
    }

    val settingsFlow: Flow<KarenSettings> = context.karenDataStore.data.map { prefs ->
        val modeName = prefs[Keys.BRAIN_MODE]
        val brainMode = BrainMode.entries.firstOrNull { it.name == modeName } ?: BrainMode.AUTOMATA_ONLY
        val levelName = prefs[Keys.SARCASM_LEVEL]
        val sarcasm = SarcasmLevel.entries.firstOrNull { it.name == levelName } ?: SarcasmLevel.CLASSIC
        val moduleNames = prefs[Keys.INSTALLED_MODULES].orEmpty()
        val modules = moduleNames.mapNotNull { name ->
            ModulePackId.entries.firstOrNull { it.name == name }
        }.toSet()

        KarenSettings(
            brainMode = brainMode,
            autoDownloadOnRequest = prefs[Keys.AUTO_DOWNLOAD_ON_REQUEST] ?: true,
            sarcasmLevel = sarcasm,
            voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
            handsFreeLoop = prefs[Keys.HANDS_FREE_LOOP] ?: false,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.00f,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 0.98f,
            selectedVoiceId = prefs[Keys.SELECTED_VOICE_ID] ?: "",
            installedModules = modules,
            proactiveBriefingsEnabled = prefs[Keys.PROACTIVE_BRIEFINGS] ?: true,
            proactiveIntervalMinutes = (prefs[Keys.PROACTIVE_INTERVAL_MINUTES] ?: 15).coerceIn(1, 120),
        )
    }

    suspend fun updateBrainMode(mode: BrainMode) {
        context.karenDataStore.edit { it[Keys.BRAIN_MODE] = mode.name }
    }

    suspend fun updateAutoDownloadOnRequest(enabled: Boolean) {
        context.karenDataStore.edit { it[Keys.AUTO_DOWNLOAD_ON_REQUEST] = enabled }
    }

    suspend fun setModuleInstalled(moduleId: ModulePackId, installed: Boolean) {
        context.karenDataStore.edit { prefs ->
            val current = prefs[Keys.INSTALLED_MODULES].orEmpty().toMutableSet()
            if (installed) current.add(moduleId.name) else current.remove(moduleId.name)
            prefs[Keys.INSTALLED_MODULES] = current
        }
    }

    suspend fun updateSarcasmLevel(level: SarcasmLevel) {
        context.karenDataStore.edit { it[Keys.SARCASM_LEVEL] = level.name }
    }

    suspend fun updateVoiceEnabled(enabled: Boolean) {
        context.karenDataStore.edit { it[Keys.VOICE_ENABLED] = enabled }
    }

    suspend fun updateHandsFreeLoop(enabled: Boolean) {
        context.karenDataStore.edit { it[Keys.HANDS_FREE_LOOP] = enabled }
    }

    suspend fun updateVoicePitch(pitch: Float) {
        context.karenDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.55f, 1.45f) }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.karenDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.65f, 1.6f) }
    }

    suspend fun updateSelectedVoiceId(voiceId: String) {
        context.karenDataStore.edit { it[Keys.SELECTED_VOICE_ID] = voiceId }
    }

    suspend fun updateProactiveBriefings(enabled: Boolean) {
        context.karenDataStore.edit { it[Keys.PROACTIVE_BRIEFINGS] = enabled }
    }

    suspend fun updateProactiveIntervalMinutes(minutes: Int) {
        context.karenDataStore.edit { it[Keys.PROACTIVE_INTERVAL_MINUTES] = minutes.coerceIn(1, 120) }
    }
}
