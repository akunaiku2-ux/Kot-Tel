package app.tgcloud.core.transfer.api

import android.content.Intent
import kotlinx.coroutines.flow.Flow

public data class RequirementSnapshot(
    val notifications: Boolean,
    val allFilesAccess: Boolean,
    val legacyStorage: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val foregroundServiceDeclared: Boolean,
    val canScheduleExactWork: Boolean,
    val missingKeys: List<String>,
)

public interface SystemRequirements {
    public fun snapshot(): RequirementSnapshot

    public fun allFilesAccessIntent(): Intent

    public fun batteryOptimizationIntent(): Intent

    public fun notificationSettingsIntent(): Intent

    public fun observe(): Flow<RequirementSnapshot>
}
