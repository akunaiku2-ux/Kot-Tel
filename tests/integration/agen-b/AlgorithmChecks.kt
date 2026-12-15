import app.tgcloud.core.backup.algorithm.BackupPlanner
import app.tgcloud.core.backup.algorithm.ChangeKind
import app.tgcloud.core.backup.algorithm.FileFingerprint
import app.tgcloud.core.backup.algorithm.RetentionPlanner
import app.tgcloud.core.backup.algorithm.VersionRecord
import app.tgcloud.core.cache.algorithm.CacheEntry
import app.tgcloud.core.cache.algorithm.LruIndex
import app.tgcloud.core.fetch.algorithm.HttpRangePlanner
import app.tgcloud.core.fetch.algorithm.safeFileName
import app.tgcloud.core.stream.algorithm.ChunkMappingResult
import app.tgcloud.core.stream.algorithm.ChunkRangeMapper
import app.tgcloud.core.stream.algorithm.MappingResult
import app.tgcloud.core.stream.algorithm.PartRangeMapper
import app.tgcloud.core.stream.algorithm.PrefetchPlanner
import app.tgcloud.core.stream.algorithm.RangeResult
import app.tgcloud.core.stream.algorithm.RangeSpec
import app.tgcloud.core.torrent.algorithm.TorrentDecision
import app.tgcloud.core.torrent.algorithm.TorrentFileCandidate
import app.tgcloud.core.torrent.algorithm.TorrentLimits
import app.tgcloud.core.torrent.algorithm.TorrentPolicy
import app.tgcloud.core.transfer.algorithm.JobPriority
import app.tgcloud.core.transfer.algorithm.JobState
import app.tgcloud.core.transfer.algorithm.JobStateMachine
import app.tgcloud.core.transfer.algorithm.PartLedger
import app.tgcloud.core.transfer.algorithm.PartReceipt
import app.tgcloud.core.transfer.algorithm.ScheduledJob
import app.tgcloud.core.transfer.algorithm.SchedulerPolicy
import app.tgcloud.core.transfer.algorithm.TransferScheduler

fun main() {
    check(JobStateMachine.canTransition(JobState.RUNNING, JobState.VERIFYING))
    check(!JobStateMachine.canTransition(JobState.COMPLETED, JobState.QUEUED))
    check(JobStateMachine.canTransition(JobState.VERIFYING, JobState.QUEUED))
    val picks =
        listOf(
            ScheduledJob("low", JobPriority.LOW, 0L, JobState.QUEUED),
            ScheduledJob("high", JobPriority.HIGH, 2L, JobState.QUEUED),
            ScheduledJob("cool", JobPriority.USER_INITIATED, 0L, JobState.WAITING_COOLDOWN, 200L),
        )
    check(TransferScheduler.next(picks, SchedulerPolicy(1, 0, true, 100L))?.id == "high")
    val digest = PartLedger.sha256("bytes".toByteArray())
    check(digest.length == 64 && PartLedger.canReuse(PartReceipt("j", 0, 5, digest, "r"), "j", 0, 5, digest))

    check(RangeSpec.parse("bytes=-4", 10) == RangeResult.Valid(6, 9))
    check(RangeSpec.parse("bytes=10-", 10) == RangeResult.Unsatisfiable)
    check(RangeSpec.parse("bytes=8-99", 10) == RangeResult.Valid(8, 9))
    check(RangeSpec.parse("bytes=0-1,4-5", 10) == RangeResult.Ignore)
    check(RangeSpec.parse("bytes=-1", 0) == RangeResult.Unsatisfiable)
    val sizes = listOf(4L, 0L, 5L, 3L)
    for (start in 0L until sizes.sum()) {
        for (end in start until sizes.sum()) {
            val mapped = PartRangeMapper.map(sizes, start, end) as MappingResult.Mapped
            check(mapped.slices.sumOf { it.length } == end - start + 1L)
            var next = start
            mapped.slices.forEach { slice ->
                check(slice.fileOffset == next)
                next += slice.length
            }
            check(next == end + 1L)
        }
    }
    check(PrefetchPlanner.next(0, 99_000_000, Long.MAX_VALUE, 0)?.length == 4L * 1024L * 1024L)
    val encryptedRange = ChunkRangeMapper.map(3, 9, 10, 4, 16, 8) as ChunkMappingResult.Mapped
    check(encryptedRange.chunks.map { it.cipherOffset } == listOf(8L, 28L, 48L))
    check(encryptedRange.chunks.sumOf { it.requestedPlainLength } == 7L)
    val finalByte = Long.MAX_VALUE - 1L
    val maximumRange =
        ChunkRangeMapper.map(finalByte, finalByte, Long.MAX_VALUE, Long.MAX_VALUE, 0L) as ChunkMappingResult.Mapped
    check(maximumRange.chunks.single().requestedPlainLength == 1L)
    check(ChunkRangeMapper.map(0L, 0L, 2L, Long.MAX_VALUE, 1L) == ChunkMappingResult.InvalidLayout)

    val lru = LruIndex(listOf(CacheEntry("a", 10, 1), CacheEntry("active", 10, 2, 1), CacheEntry("b", 10, 3)))
    check(lru.planEviction(10).removedKeys == listOf("a", "b"))
    check(BackupPlanner.isIncluded("photos/2026/a.jpg", listOf("photos/**/*.jpg"), emptyList()))
    check(BackupPlanner.isIncluded("photos/a.jpg", listOf("photos/**/*.jpg"), emptyList()))
    check(BackupPlanner.isIncluded("a.txt", listOf("**/*.txt"), emptyList()))
    check(!BackupPlanner.isIncluded("private/a.jpg", listOf("**/*.jpg"), listOf("private/**")))
    check(BackupPlanner.missingPaths(listOf("gone", "excluded"), listOf("excluded")) == listOf("gone"))
    check(BackupPlanner.missingPaths(listOf("excluded", "gone"), emptyList()) == listOf("excluded", "gone"))
    check(BackupPlanner.classify(FileFingerprint(1, 2, "x"), FileFingerprint(1, 2, "x")) == ChangeKind.UNCHANGED)
    check(
        RetentionPlanner.expired(listOf(VersionRecord("a", 1), VersionRecord("b", 2), VersionRecord("c", 3)), 1) ==
            listOf("b", "a"),
    )
    check(HttpRangePlanner.plan(7, 20, 12, 9)?.length == 5L)
    check(safeFileName("../bad:name?.mp4", "fallback") == "bad_name_.mp4")
    check(
        TorrentPolicy.validate(listOf(TorrentFileCandidate(0, "x", 12, true)), TorrentLimits(10, false, true), 0) ==
            TorrentDecision.TemporarySpaceExceeded,
    )
    println(
        "AGENT-B-ALGORITHM-CHECKS-PASS: transfer, range, cache, backup, fetch, torrent; exhaustive small part ranges",
    )
}
