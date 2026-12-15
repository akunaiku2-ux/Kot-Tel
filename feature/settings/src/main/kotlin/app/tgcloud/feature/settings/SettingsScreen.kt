@file:Suppress("FunctionNaming")

package app.tgcloud.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.feature.settings.R

@Composable
public fun SettingsScreen(
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOpenCache: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenTorrent: () -> Unit,
    onOpenSync: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        ) {
            TgCloudSectionHeader(title = stringResource(R.string.settings_title))
            ThemePreferences(settings, onThemeModeChange, onDynamicColorChange)
            TgCloudSectionHeader(title = stringResource(R.string.settings_storage_section))
            Button(onClick = onOpenCache, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.settings_open_cache))
            }
            TgCloudSectionHeader(title = stringResource(R.string.settings_service_previews_section))
            Button(onClick = onOpenBackup, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.settings_open_backup))
            }
            Button(onClick = onOpenTorrent, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.settings_open_torrent))
            }
            Button(onClick = onOpenSync, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.settings_open_sync))
            }
            TgCloudStatusBanner(
                title = stringResource(R.string.settings_privacy_title),
                message = stringResource(R.string.settings_privacy_message),
                tone = TgCloudMessageTone.Caution,
            )
            TgCloudSectionHeader(title = stringResource(R.string.settings_about_title))
            Text(
                text = stringResource(R.string.settings_about_message),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ThemePreferences(
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall)) {
        TgCloudSectionHeader(title = stringResource(R.string.settings_theme_section))
        ThemeMode.entries.forEach { mode ->
            ThemeModeOption(
                mode = mode,
                selected = settings.themeMode == mode,
                onSelect = { onThemeModeChange(mode) },
            )
        }
        DynamicColorOption(settings.dynamicColor, onDynamicColorChange)
    }
}

@Composable
private fun ThemeModeOption(mode: ThemeMode, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = TgCloudSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = stringResource(mode.labelResource()),
            modifier = Modifier.padding(start = TgCloudSpacing.small),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun DynamicColorOption(enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = enabled, onValueChange = onChange, role = Role.Switch)
            .padding(vertical = TgCloudSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_dynamic_color),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.settings_dynamic_color_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(checked = enabled, onCheckedChange = null)
    }
}

private fun ThemeMode.labelResource(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}
