package app.tgcloud.drive.data.settings

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.Flow

internal enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Immutable
internal data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
)

internal interface AppSettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun markOnboardingComplete()
}
