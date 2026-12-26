package com.itachi.assistant.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.itachi.assistant.core.model.AutonomyMode
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderDefaults
import com.itachi.assistant.core.model.ProviderId
import com.itachi.assistant.core.model.VoiceLanguage

class ApiKeyStore(context: Context) {
    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getProviderConfig(providerId: ProviderId): ProviderConfig {
        val prefix = providerId.name.lowercase()
        val defaultModel = ProviderDefaults.modelFor(providerId)
        val storedModel = prefs.getString("${prefix}_model", defaultModel) ?: defaultModel
        val safeModel = storedModel.takeIf { ProviderDefaults.isAllowed(providerId, it) } ?: defaultModel
        if (safeModel != storedModel) {
            prefs.edit().putString("${prefix}_model", safeModel).apply()
        }
        return ProviderConfig(
            providerId = providerId,
            apiKey = prefs.getString("${prefix}_api_key", "") ?: "",
            model = safeModel,
            enabled = if (providerId == ProviderId.OFFLINE) true else prefs.getBoolean("${prefix}_enabled", false),
            freeTierConfirmed = if (providerId == ProviderId.OFFLINE) true else prefs.getBoolean("${prefix}_free_confirmed", false)
        )
    }

    fun saveProviderConfig(config: ProviderConfig) {
        val prefix = config.providerId.name.lowercase()
        val safeModel = config.model.trim()
            .takeIf { ProviderDefaults.isAllowed(config.providerId, it) }
            ?: ProviderDefaults.modelFor(config.providerId)
        prefs.edit()
            .putString("${prefix}_api_key", config.apiKey.trim())
            .putString("${prefix}_model", safeModel)
            .putBoolean("${prefix}_enabled", config.enabled)
            .putBoolean("${prefix}_free_confirmed", config.freeTierConfirmed)
            .apply()
    }

    fun getAutonomyMode(): AutonomyMode {
        val raw = prefs.getString(KEY_AUTONOMY, AutonomyMode.BALANCED.name)
        return runCatching { AutonomyMode.valueOf(raw ?: "") }.getOrDefault(AutonomyMode.BALANCED)
    }

    fun setAutonomyMode(mode: AutonomyMode) {
        prefs.edit().putString(KEY_AUTONOMY, mode.name).apply()
    }

    fun getVoiceLanguage(): VoiceLanguage {
        val raw = prefs.getString(KEY_LANGUAGE, VoiceLanguage.HINGLISH.name)
        return runCatching { VoiceLanguage.valueOf(raw ?: "") }.getOrDefault(VoiceLanguage.HINGLISH)
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "itachi_secure_keys"
        private const val KEY_AUTONOMY = "autonomy_mode"
        private const val KEY_LANGUAGE = "voice_language"
    }
}
