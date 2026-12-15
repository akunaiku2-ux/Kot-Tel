package app.tgcloud.core.torrent.algorithm

import org.junit.Assert.assertEquals
import org.junit.Test

public class TorrentPolicyTest {
    @Test public fun refusesCellularAndTempSpaceOverrun() {
        val files = listOf(TorrentFileCandidate(0, "a", 11, true))
        assertEquals(TorrentDecision.WifiRequired, TorrentPolicy.validate(files, TorrentLimits(100, true, false), 0))
        assertEquals(
            TorrentDecision.TemporarySpaceExceeded,
            TorrentPolicy.validate(files, TorrentLimits(10, false, true), 0),
        )
    }
}
