package app.tgcloud.drive.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.tgcloud.feature.settings.AppSettings
import app.tgcloud.feature.settings.AppSettingsRepository
import app.tgcloud.feature.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class DataStoreAppSettingsRepository @Inject constructor(private val dataStore: DataStore<Preferences>) :
    AppSettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.data.map { preferences ->
        AppSettings(
            onboardingCompleted = preferences[onboardingCompleteKey] ?: false,
            themeMode = preferences[themeModeKey].toThemeMode(),
            dynamicColor = preferences[dynamicColorKey] ?: true,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences -> preferences[themeModeKey] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[dynamicColorKey] = enabled }
    }

    override suspend fun markOnboardingComplete() {
        dataStore.edit { preferences -> preferences[onboardingCompleteKey] = true }
    }
}

private val onboardingCompleteKey = booleanPreferencesKey("onboarding_complete")
private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
private val themeModeKey = stringPreferencesKey("theme_mode")

private fun String?.toThemeMode(): ThemeMode = ThemeMode.entries.firstOrNull { it.name == this } ?: ThemeMode.SYSTEM
