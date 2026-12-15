package app.tgcloud.core.backup.worker

/** Fails a SAF scan when a provider exposes a directory identifier more than once. */
internal class BackupTreeVisitGuard {
    private val visitedDirectoryIds = HashSet<String>()

    fun requireNewDirectory(documentId: String) {
        check(visitedDirectoryIds.add(documentId)) {
            "SAF tree contains a repeated directory identifier"
        }
    }
}
