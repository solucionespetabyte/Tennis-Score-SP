package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.LightColorTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tennisPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tennis_prefs")

data class LocalAppPreferences(
    val theme: AppTheme = AppTheme.SYSTEM,
    val lightColorTheme: LightColorTheme = LightColorTheme.AQUA_SPLASH,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val defaultSurface: CourtSurface = CourtSurface.HARD,
)

class AppPreferencesStore(private val context: Context) {
    private val themeKey = stringPreferencesKey("app_theme")
    private val lightColorThemeKey = stringPreferencesKey("light_color_theme")
    private val langKey = stringPreferencesKey("app_language")
    private val defaultSurfaceKey = stringPreferencesKey("default_surface")

    val preferences: Flow<LocalAppPreferences> = context.tennisPrefsDataStore.data.map { prefs ->
        LocalAppPreferences(
            theme = AppTheme.fromRaw(prefs[themeKey]),
            lightColorTheme = LightColorTheme.fromRaw(prefs[lightColorThemeKey]),
            language = AppLanguage.fromRaw(prefs[langKey]),
            defaultSurface = CourtSurface.fromRaw(prefs[defaultSurfaceKey]),
        )
    }

    suspend fun setTheme(theme: AppTheme) {
        context.tennisPrefsDataStore.edit { it[themeKey] = theme.name }
    }

    suspend fun setLightColorTheme(lightColorTheme: LightColorTheme) {
        context.tennisPrefsDataStore.edit { it[lightColorThemeKey] = lightColorTheme.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.tennisPrefsDataStore.edit { it[langKey] = language.name }
    }

    suspend fun setDefaultSurface(surface: CourtSurface) {
        context.tennisPrefsDataStore.edit { it[defaultSurfaceKey] = surface.name }
    }

    suspend fun clear() {
        context.tennisPrefsDataStore.edit { it.clear() }
    }
}
