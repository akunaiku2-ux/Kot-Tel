@file:Suppress("FunctionNaming")

package app.tgcloud.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.core.designsystem.theme.TgCloudTheme

@Preview(name = "TG Cloud · Light", showBackground = true)
@Composable
private fun TgCloudLightPreview() {
    TgCloudComponentsPreview(darkTheme = false)
}

@Preview(name = "TG Cloud · Dark", showBackground = true)
@Composable
private fun TgCloudDarkPreview() {
    TgCloudComponentsPreview(darkTheme = true)
}

@Composable
private fun TgCloudComponentsPreview(darkTheme: Boolean) {
    TgCloudTheme(darkTheme = darkTheme, dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TgCloudSpacing.large),
                verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
            ) {
                TgCloudSectionHeader(title = "Transfers")
                TgCloudProgressIndicator(label = "Uploading document", progress = 0.64f)
                TgCloudStatusBanner(
                    title = "Connection restored",
                    message = "Transfers can continue.",
                    tone = TgCloudMessageTone.Positive,
                )
                TgCloudEmptyState(
                    title = "Nothing here yet",
                    description = "Your files will appear here when they are ready.",
                    action = {
                        Button(onClick = {}) {
                            Text(text = "Browse files")
                        }
                    },
                )
            }
        }
    }
}
