package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tailor_pro_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AtelierSettings(
    val shopName: String = "دار الأناقة للخياطة",
    val shopLogoUri: String? = null,
    val currency: String = "دج",
    val languageCode: String = "ar",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val sampleSeeded: Boolean = false
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_LOGO_URI = stringPreferencesKey("shop_logo_uri")
        val CURRENCY = stringPreferencesKey("currency")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val SAMPLE_SEEDED = booleanPreferencesKey("sample_seeded")
    }

    val settings: Flow<AtelierSettings> = context.dataStore.data.map { prefs ->
        AtelierSettings(
            shopName = prefs[Keys.SHOP_NAME] ?: "دار الأناقة للخياطة",
            shopLogoUri = prefs[Keys.SHOP_LOGO_URI],
            currency = prefs[Keys.CURRENCY] ?: "دج",
            languageCode = prefs[Keys.LANGUAGE] ?: "ar",
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            sampleSeeded = prefs[Keys.SAMPLE_SEEDED] ?: false
        )
    }

    suspend fun updateShopName(name: String) {
        context.dataStore.edit { it[Keys.SHOP_NAME] = name }
    }

    suspend fun updateShopLogoUri(uri: String?) {
        context.dataStore.edit {
            if (uri == null) it.remove(Keys.SHOP_LOGO_URI)
            else it[Keys.SHOP_LOGO_URI] = uri
        }
    }

    suspend fun updateCurrency(currency: String) {
        context.dataStore.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun updateLanguage(languageCode: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = languageCode }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updatePin(enabled: Boolean, pin: String) {
        context.dataStore.edit {
            it[Keys.PIN_ENABLED] = enabled
            if (pin.isNotEmpty()) {
                it[Keys.PIN_HASH] = hashPin(pin)
            }
        }
    }

    suspend fun markSampleSeeded() {
        context.dataStore.edit { it[Keys.SAMPLE_SEEDED] = true }
    }

    companion object {
        fun hashPin(pin: String): String {
            return pin.hashCode().toString()
        }
    }
}
