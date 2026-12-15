@file:Suppress("FunctionNaming")

package app.tgcloud.feature.cache

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudEmptyState
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudProgressIndicator
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.feature.cache.R

@Composable
public fun CacheScreen(
    state: CacheUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onClearCache: () -> Unit,
) {
    when (state) {
        CacheUiState.Loading -> LoadingContent()
        CacheUiState.Error -> ErrorContent(onRetry)
        is CacheUiState.Empty -> CacheContent(state.snapshot, onBack, onClearCache)
        is CacheUiState.Content -> CacheContent(state.snapshot, onBack, onClearCache)
    }
}

@Composable
private fun LoadingContent() {
    Box(modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large), contentAlignment = Alignment.Center) {
        TgCloudProgressIndicator(label = stringResource(R.string.cache_loading), progress = null)
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.Center,
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.cache_error_title),
            message = stringResource(R.string.cache_error_message),
            tone = TgCloudMessageTone.Critical,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().padding(top = TgCloudSpacing.medium),
        ) {
            Text(text = stringResource(R.string.cache_retry))
        }
    }
}

@Composable
private fun CacheContent(snapshot: CacheSnapshot, onBack: () -> Unit, onClearCache: () -> Unit) {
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
            TgCloudSectionHeader(title = stringResource(R.string.cache_title))
            if (snapshot.isLocalPreview) {
                TgCloudStatusBanner(
                    title = stringResource(R.string.cache_preview_title),
                    message = stringResource(R.string.cache_preview_message),
                    tone = TgCloudMessageTone.Caution,
                )
            }
            TgCloudSectionHeader(title = stringResource(R.string.cache_usage_section))
            if (snapshot.categories.isEmpty()) {
                TgCloudEmptyState(
                    title = stringResource(R.string.cache_empty_title),
                    description = stringResource(R.string.cache_empty_description),
                )
            } else {
                snapshot.categories.forEach { category -> CacheCategoryCard(category) }
            }
            Text(
                text = stringResource(R.string.cache_clear_unavailable),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = onClearCache,
                enabled = snapshot.canClear,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.cache_clear))
            }
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.cache_back_to_settings))
            }
        }
    }
}

@Composable
private fun CacheCategoryCard(category: CacheCategory) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall),
        ) {
            Text(text = category.name, style = MaterialTheme.typography.titleMedium)
            Text(text = category.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = category.sizeDescription,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
