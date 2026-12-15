@file:Suppress("FunctionNaming")

package app.tgcloud.drive

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudProgressIndicator
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.core.designsystem.theme.TgCloudTheme
import app.tgcloud.drive.R
import app.tgcloud.drive.navigation.AppNavigationHost
import app.tgcloud.feature.settings.R as SettingsR
import app.tgcloud.feature.settings.SettingsUiState
import app.tgcloud.feature.settings.SettingsViewModel
import app.tgcloud.feature.settings.ThemeMode

@Composable
internal fun TgCloudApp() {
    val viewModel: SettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val darkTheme = when (state.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    TgCloudTheme(darkTheme = darkTheme, dynamicColor = state.settings.dynamicColor) {
        if (state.isLoading) {
            AppLoadingScreen()
        } else {
            AppMainContent(state, viewModel)
        }
    }
}

@Composable
private fun AppMainContent(state: SettingsUiState, viewModel: SettingsViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (state.hasError) {
            Column(modifier = Modifier.fillMaxWidth().padding(TgCloudSpacing.large)) {
                TgCloudStatusBanner(
                    title = stringResource(SettingsR.string.settings_storage_error_title),
                    message = stringResource(SettingsR.string.settings_storage_error_message),
                    tone = TgCloudMessageTone.Critical,
                )
                TextButton(onClick = viewModel::retry) {
                    Text(text = stringResource(SettingsR.string.settings_storage_error_retry))
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            AppNavigationHost(
                settings = state.settings,
                onThemeModeChange = viewModel::selectThemeMode,
                onDynamicColorChange = viewModel::setDynamicColor,
                onOnboardingComplete = viewModel::completeOnboarding,
            )
        }
    }
}

@Composable
private fun AppLoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        TgCloudProgressIndicator(
            label = stringResource(R.string.app_loading),
            progress = null,
            modifier = Modifier.fillMaxWidth(0.8f),
        )
    }
}
