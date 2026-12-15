package app.tgcloud.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing scale for consistent layout rhythm. */
public object TgCloudSpacing {
    public val xSmall: Dp = 4.dp
    public val small: Dp = 8.dp
    public val medium: Dp = 12.dp
    public val large: Dp = 16.dp
    public val xLarge: Dp = 24.dp
    public val xxLarge: Dp = 32.dp
    public val xxxLarge: Dp = 48.dp
}

/** Reusable shapes; component colors remain sourced from [androidx.compose.material3.MaterialTheme]. */
public object TgCloudShapes {
    public val compact: Shape = RoundedCornerShape(12.dp)
    public val card: Shape = RoundedCornerShape(20.dp)
    public val sheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    public val pill: Shape = CircleShape
}
