package app.tgcloud.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.theme.TgCloudShapes
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import kotlin.math.roundToInt

/** Semantic roles for a non-interactive status message. */
public enum class TgCloudMessageTone {
    Informational,
    Positive,
    Caution,
    Critical,
}

/** A heading row with optional trailing controls, such as a filter or “See all” action. */
@Composable
public fun TgCloudSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
): Unit {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (action != null) {
            Spacer(modifier = Modifier.width(TgCloudSpacing.small))
            action()
        }
    }
}

/** A reusable empty state with visible explanatory copy and an optional next action. */
@Composable
public fun TgCloudEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
): Unit {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(TgCloudSpacing.xxLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.small),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = description,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (action != null) action()
    }
}

/** A state message whose color roles are semantic and are always accompanied by text. */
@Composable
public fun TgCloudStatusBanner(
    title: String,
    message: String,
    tone: TgCloudMessageTone = TgCloudMessageTone.Informational,
    modifier: Modifier = Modifier,
): Unit {
    val colors = MaterialTheme.colorScheme
    val (containerColor, contentColor) = when (tone) {
        TgCloudMessageTone.Informational -> colors.surfaceContainerHigh to colors.onSurface
        TgCloudMessageTone.Positive -> colors.secondaryContainer to colors.onSecondaryContainer
        TgCloudMessageTone.Caution -> colors.tertiaryContainer to colors.onTertiaryContainer
        TgCloudMessageTone.Critical -> colors.errorContainer to colors.onErrorContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = TgCloudShapes.card,
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall),
        ) {
            Text(
                text = title,
                color = contentColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = message,
                color = contentColor,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** A determinate or indeterminate progress bar with a spoken label and percentage when known. */
@Composable
public fun TgCloudProgressIndicator(
    label: String,
    progress: Float?,
    modifier: Modifier = Modifier,
): Unit {
    val safeProgress = progress?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
    val spokenLabel = progressSemanticsLabel(label, safeProgress)
    val progressModifier = modifier
        .fillMaxWidth()
        .semantics { contentDescription = spokenLabel }

    if (safeProgress == null) {
        LinearProgressIndicator(modifier = progressModifier)
    } else {
        LinearProgressIndicator(
            progress = { safeProgress },
            modifier = progressModifier,
        )
    }
}

internal fun progressSemanticsLabel(label: String, progress: Float?): String {
    val safeProgress = progress?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
        ?: return label
    return "$label, ${(safeProgress * 100f).roundToInt()}%"
}
