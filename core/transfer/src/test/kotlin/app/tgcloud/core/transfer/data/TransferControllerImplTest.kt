package app.tgcloud.core.transfer.data

import android.content.Context
import androidx.room.Room
import app.tgcloud.core.transfer.api.JobState
import app.tgcloud.core.transfer.api.NetworkPolicy
import app.tgcloud.core.transfer.api.TransferClock
import app.tgcloud.core.transfer.api.TransferFailure
import app.tgcloud.core.transfer.api.TransferGateway
import app.tgcloud.core.transfer.api.TransferOutcome
import app.tgcloud.core.transfer.api.TransferProgress
import app.tgcloud.core.transfer.api.UploadRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
public class TransferControllerImplTest {
    @Test
    public fun repeatedIdempotencyKeyReturnsTheSameQueuedJob() = runBlocking {
        val context: Context = RuntimeEnvironment.getApplication()
        val database =
            Room
                .inMemoryDatabaseBuilder(context, TransferDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        try {
            val controller =
                TransferControllerImpl(
                    database.transferDao(),
                    StubGateway(verified = true),
                    OnlineNetwork,
                    FixedClock,
                    NoOpWorkScheduler,
                )
            val request = UploadRequest(
                "content://source",
                "clip.mp4",
                destFolderId = "folder",
                idempotencyKey = "backup-request-1",
            )

            val firstId = controller.enqueueUpload(request)
            val retryId = controller.enqueueUpload(request)
            val conflictingRequest = runCatching {
                controller.enqueueUpload(request.copy(sourceUri = "content://different-source"))
            }.exceptionOrNull()

            assertEquals(firstId, retryId)
            assertTrue(conflictingRequest is IllegalArgumentException)
            assertEquals(1, database.transferDao().observeAll().first().size)
        } finally {
            database.close()
        }
    }

    @Test
    public fun publishesVerifiedRemoteIdOnCompletedJob() = runBlocking {
        assertOutcome(verified = true, expectedState = JobState.COMPLETED, expectedRemoteId = "remote-file-1")
    }

    @Test
    public fun doesNotPublishRemoteIdWhenVerificationFails() = runBlocking {
        assertOutcome(verified = false, expectedState = JobState.FAILED, expectedRemoteId = null)
    }

    private suspend fun assertOutcome(verified: Boolean, expectedState: JobState, expectedRemoteId: String?) {
        val context: Context = RuntimeEnvironment.getApplication()
        val database =
            Room
                .inMemoryDatabaseBuilder(context, TransferDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        try {
            val controller =
                TransferControllerImpl(
                    database.transferDao(),
                    StubGateway(verified),
                    OnlineNetwork,
                    FixedClock,
                    NoOpWorkScheduler,
                )
            val id = controller.enqueueUpload(UploadRequest("content://source", "clip.mp4", destFolderId = "folder"))

            controller.drain()

            val job = controller.observeJob(id).first()
            assertEquals(expectedState, job?.state)
            assertEquals(expectedRemoteId, job?.remoteId)
        } finally {
            database.close()
        }
    }

    private class StubGateway(private val verificationResult: Boolean) : TransferGateway {
        override suspend fun upload(
            sourceUri: String,
            displayName: String,
            destFolderId: String,
            onProgress: suspend (TransferProgress) -> Unit,
        ): TransferOutcome = TransferOutcome("remote-file-1", 8L, "verified-hash")

        override suspend fun download(
            fileId: String,
            destinationUri: String?,
            onProgress: suspend (TransferProgress) -> Unit,
        ): TransferOutcome = unsupported()

        override suspend fun fetch(
            url: String,
            destinationFolderId: String,
            maxBytes: Long,
            onProgress: suspend (TransferProgress) -> Unit,
        ): TransferOutcome = unsupported()

        override suspend fun verify(outcome: TransferOutcome): Boolean = verificationResult

        override suspend fun hasPart(jobId: String, partIndex: Int, sha256: String): Boolean = false

        private fun unsupported(): Nothing = throw TransferFailure.Retryable("Unexpected transfer operation")
    }

    private object OnlineNetwork : NetworkPolicy {
        override fun isConnected(): Boolean = true

        override fun isWifi(): Boolean = true

        override fun observe(): Flow<Boolean> = flowOf(true)
    }

    private object FixedClock : TransferClock {
        override fun nowMillis(): Long = 1_000L
    }

    private object NoOpWorkScheduler : TransferWorkScheduler {
        override fun schedule() = Unit

        override fun cancel() = Unit
    }
}
