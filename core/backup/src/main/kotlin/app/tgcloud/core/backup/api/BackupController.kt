package app.tgcloud.core.backup.api

import kotlinx.coroutines.flow.Flow

public enum class FolderLayout { SOURCE_TREE, DATE_YYYY_MM, BY_TYPE, USER_RULE }

public data class BackupRule(
    val id: String,
    val sourceUri: String,
    val destFolderId: String,
    val includeGlobs: List<String> = emptyList(),
    val excludeGlobs: List<String> = emptyList(),
    val wifiOnly: Boolean = true,
    val chargingOnly: Boolean = false,
    val periodicHours: Int = 0,
    val keepVersions: Int = 3,
    val folderLayout: FolderLayout = FolderLayout.SOURCE_TREE,
    val enabled: Boolean = true,
)

public data class BackupRun(
    val id: String,
    val ruleId: String,
    val startedAt: Long,
    val finishedAt: Long?,
    val added: Int,
    val changed: Int,
    val unchanged: Int,
    val deleted: Int,
    val bytes: Long,
    val error: String?,
)

public interface BackupController {
    public fun observeRules(): Flow<List<BackupRule>>

    public suspend fun upsertRule(rule: BackupRule): String

    public suspend fun removeRule(ruleId: String): Boolean

    public suspend fun runNow(ruleId: String): String

    public fun observeHistory(): Flow<List<BackupRun>>

    public suspend fun restore(
        runId: String,
        targetUri: String?,
    ): String
}

public interface BackupClock {
    public fun nowMillis(): Long
}
