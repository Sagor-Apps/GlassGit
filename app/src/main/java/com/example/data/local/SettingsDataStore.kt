package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "glassgit_settings")

@Singleton
class SettingsDataStore @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
    val ACCENT_PRESET = stringPreferencesKey("accent_preset")
    val CODE_FONT_SIZE = intPreferencesKey("code_font_size")
    val REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
    val OAUTH_CLIENT_ID = stringPreferencesKey("oauth_client_id")
  }

  val settingsFlow: Flow<AppSettings> =
    context.settingsDataStore.data.map { prefs ->
      AppSettings(
        themeMode =
          runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM),
        amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
        accentPreset =
          runCatching { AccentPreset.valueOf(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.OCEAN_CYAN.name) }
            .getOrDefault(AccentPreset.OCEAN_CYAN),
        codeFontSizeSp = (prefs[Keys.CODE_FONT_SIZE] ?: 13).coerceIn(10, 22),
        reduceTransparency = prefs[Keys.REDUCE_TRANSPARENCY] ?: false,
        oauthClientId = prefs[Keys.OAUTH_CLIENT_ID] ?: "",
      )
    }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAmoledBlack(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.AMOLED_BLACK] = enabled }
  }

  suspend fun setAccentPreset(preset: AccentPreset) {
    context.settingsDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
  }

  suspend fun setCodeFontSize(sizeSp: Int) {
    context.settingsDataStore.edit { it[Keys.CODE_FONT_SIZE] = sizeSp.coerceIn(10, 22) }
  }

  suspend fun setReduceTransparency(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.REDUCE_TRANSPARENCY] = enabled }
  }

  suspend fun setOAuthClientId(clientId: String) {
    context.settingsDataStore.edit { it[Keys.OAUTH_CLIENT_ID] = clientId.trim() }
  }
}
