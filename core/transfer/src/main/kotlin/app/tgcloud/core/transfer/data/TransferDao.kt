package app.tgcloud.core.transfer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
public interface TransferDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun put(job: TransferJobEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public suspend fun putIdempotently(job: TransferJobEntity): Long

    @Query("SELECT * FROM jobs WHERE idempotencyKey = :key LIMIT 1")
    public suspend fun byIdempotencyKey(key: String): TransferJobEntity?

    @Query("SELECT * FROM jobs ORDER BY createdAtMillis ASC")
    public fun observeAll(): Flow<List<TransferJobEntity>>

    @Query("SELECT * FROM jobs WHERE id = :id LIMIT 1")
    public fun observe(id: String): Flow<TransferJobEntity?>

    @Query("SELECT * FROM jobs WHERE id = :id LIMIT 1")
    public suspend fun get(id: String): TransferJobEntity?

    @Query(
        "SELECT * FROM jobs WHERE state IN ('QUEUED', 'WAITING_COOLDOWN', 'WAITING_NETWORK') ORDER BY createdAtMillis ASC",
    )
    public suspend fun runnableCandidates(): List<TransferJobEntity>

    @Query("SELECT * FROM jobs WHERE state = 'WAITING_NETWORK'")
    public suspend fun waitingNetwork(): List<TransferJobEntity>

    @Query("SELECT * FROM jobs WHERE state = 'WAITING_COOLDOWN'")
    public suspend fun waitingCooldown(): List<TransferJobEntity>

    @Query(
        "UPDATE jobs SET state = 'WAITING_COOLDOWN', resumeAtMillis = :resumeAt, updatedAtMillis = :now WHERE id = :id AND state = 'RUNNING'",
    )
    public suspend fun setCooldown(
        id: String,
        resumeAt: Long,
        now: Long,
    ): Int

    @Query(
        "UPDATE jobs SET state = 'WAITING_COOLDOWN', resumeAtMillis = :resumeAt, attempt = attempt + 1, updatedAtMillis = :now WHERE id = :id AND state = 'RUNNING'",
    )
    public suspend fun scheduleRetry(
        id: String,
        resumeAt: Long,
        now: Long,
    ): Int

    @Query(
        "UPDATE jobs SET state = 'WAITING_NETWORK', resumeAtMillis = NULL, updatedAtMillis = :now WHERE id = :id AND state = 'RUNNING'",
    )
    public suspend fun waitForNetwork(
        id: String,
        now: Long,
    ): Int

    @Query(
        "UPDATE jobs SET state = 'FAILED', error = :errorKey, updatedAtMillis = :now WHERE id = :id AND state IN ('RUNNING', 'VERIFYING')",
    )
    public suspend fun fail(
        id: String,
        errorKey: String,
        now: Long,
    ): Int

    @Query("SELECT * FROM jobs WHERE state IN ('RUNNING', 'PREPARING', 'VERIFYING')")
    public suspend fun interrupted(): List<TransferJobEntity>

    @Query(
        "UPDATE jobs SET state = :toState, error = CASE WHEN :toState = 'FAILED' THEN error ELSE NULL END, resumeAtMillis = CASE WHEN :toState = 'WAITING_COOLDOWN' THEN resumeAtMillis ELSE NULL END, updatedAtMillis = :now WHERE id = :id AND state = :fromState",
    )
    public suspend fun transition(
        id: String,
        fromState: String,
        toState: String,
        now: Long,
    ): Int

    @Query(
        "UPDATE jobs SET state = 'COMPLETED', remoteId = :remoteId, error = NULL, " +
            "resumeAtMillis = NULL, updatedAtMillis = :now WHERE id = :id AND state = 'VERIFYING'",
    )
    public suspend fun complete(
        id: String,
        remoteId: String,
        now: Long,
    ): Int

    @Query(
        "UPDATE jobs SET progressBytes = :progress, totalBytes = :total, partsDone = :done, partsTotal = :parts, updatedAtMillis = :now WHERE id = :id AND state = 'RUNNING'",
    )
    public suspend fun checkpoint(
        id: String,
        progress: Long,
        total: Long,
        done: Int,
        parts: Int,
        now: Long,
    ): Int

    @Query("UPDATE jobs SET priority = :priority, updatedAtMillis = :now WHERE id = :id")
    public suspend fun setPriority(
        id: String,
        priority: String,
        now: Long,
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun putPart(part: JobPartEntity)

    @Query("SELECT * FROM job_parts WHERE jobId = :jobId ORDER BY partIndex")
    public suspend fun parts(jobId: String): List<JobPartEntity>
}
