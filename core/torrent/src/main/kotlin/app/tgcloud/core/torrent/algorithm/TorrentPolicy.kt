package app.tgcloud.core.torrent.algorithm

public data class TorrentFileCandidate(
    val index: Int,
    val path: String,
    val sizeBytes: Long,
    val selected: Boolean,
)

public data class TorrentLimits(
    val maxTemporaryBytes: Long,
    val wifiOnly: Boolean,
    val wifiConnected: Boolean,
)

public sealed interface TorrentDecision {
    public data object Allowed : TorrentDecision

    public data object WifiRequired : TorrentDecision

    public data object TemporarySpaceExceeded : TorrentDecision

    public data object InvalidSelection : TorrentDecision
}

public object TorrentPolicy {
    public fun validate(
        files: List<TorrentFileCandidate>,
        limits: TorrentLimits,
        currentTemporaryBytes: Long,
    ): TorrentDecision {
        if (files.any { it.index < 0 || it.sizeBytes < 0L } || files.map { it.index }.distinct().size != files.size) {
            return TorrentDecision.InvalidSelection
        }
        if (limits.wifiOnly && !limits.wifiConnected) return TorrentDecision.WifiRequired
        if (currentTemporaryBytes < 0L || limits.maxTemporaryBytes < 0L ||
            currentTemporaryBytes > limits.maxTemporaryBytes
        ) {
            return TorrentDecision.TemporarySpaceExceeded
        }
        var selectedSize = 0L
        for (file in files) {
            if (!file.selected) continue
            selectedSize =
                try {
                    Math.addExact(selectedSize, file.sizeBytes)
                } catch (_: ArithmeticException) {
                    return TorrentDecision.TemporarySpaceExceeded
                }
        }
        if (selectedSize >
            limits.maxTemporaryBytes - currentTemporaryBytes
        ) {
            return TorrentDecision.TemporarySpaceExceeded
        }
        return TorrentDecision.Allowed
    }
}
