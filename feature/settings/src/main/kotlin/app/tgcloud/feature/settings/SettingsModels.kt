package app.tgcloud.feature.settings

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.Flow

public enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Immutable
public data class AppSettings(
    public val onboardingCompleted: Boolean = false,
    public val themeMode: ThemeMode = ThemeMode.SYSTEM,
    public val dynamicColor: Boolean = true,
)

public interface AppSettingsRepository {
    public val settings: Flow<AppSettings>

    public suspend fun setThemeMode(mode: ThemeMode)

    public suspend fun setDynamicColor(enabled: Boolean)

    public suspend fun markOnboardingComplete()
}

@Immutable
public data class SettingsUiState(
    public val isLoading: Boolean = true,
    public val hasError: Boolean = false,
    public val settings: AppSettings = AppSettings(),
)
