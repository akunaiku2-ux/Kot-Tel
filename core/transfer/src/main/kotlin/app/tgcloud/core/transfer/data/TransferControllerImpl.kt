package app.tgcloud.core.transfer.data

import app.tgcloud.core.transfer.algorithm.JobStateMachine
import app.tgcloud.core.transfer.algorithm.ScheduledJob
import app.tgcloud.core.transfer.algorithm.SchedulerPolicy
import app.tgcloud.core.transfer.algorithm.TransferScheduler
import app.tgcloud.core.transfer.api.DownloadRequest
import app.tgcloud.core.transfer.api.EngineState
import app.tgcloud.core.transfer.api.JobKind
import app.tgcloud.core.transfer.api.JobPriority
import app.tgcloud.core.transfer.api.JobState
import app.tgcloud.core.transfer.api.JobUi
import app.tgcloud.core.transfer.api.NetworkPolicy
import app.tgcloud.core.transfer.api.TransferClock
import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.TransferGateway
import app.tgcloud.core.transfer.api.UploadRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
public class TransferControllerImpl
    @Inject
    constructor(
        private val dao: TransferDao,
        private val gateway: TransferGateway,
        private val network: NetworkPolicy,
        private val clock: TransferClock,
        private val workScheduler: TransferWorkScheduler,
    ) : TransferController {
        override suspend fun enqueueUpload(request: UploadRequest): String {
            require(
                request.sourceUri.isNotBlank() && request.displayName.isNotBlank() && request.destFolderId.isNotBlank(),
            )
            request.idempotencyKey?.let { key -> require(key.isNotBlank() && key.length <= MAX_IDEMPOTENCY_KEY_LENGTH) }
            return insert(
                JobKind.UPLOAD,
                request.sourceUri,
                request.displayName,
                request.destFolderId,
                null,
                request.priority,
                request.wifiOnly,
                idempotencyKey = request.idempotencyKey,
            )
        }

        override suspend fun enqueueFetch(request: app.tgcloud.core.transfer.api.TransferFetchRequest): String {
            require(
                request.url.startsWith("https://", ignoreCase = true) ||
                    request.url.startsWith("http://", ignoreCase = true),
            )
            require(request.destFolderId.isNotBlank() && request.maxBytes > 0L)
            return insert(
                JobKind.FETCH,
                request.url,
                request.displayName ?: request.url.substringAfterLast('/').ifBlank { "download" },
                request.destFolderId,
                null,
                JobPriority.NORMAL,
                request.wifiOnly,
                request.maxBytes,
            )
        }

        override suspend fun enqueueDownload(request: DownloadRequest): String {
            require(request.fileId.isNotBlank() && request.displayName.isNotBlank())
            return insert(
                JobKind.DOWNLOAD,
                request.fileId,
                request.displayName,
                request.destFolderId,
                request.destUri,
                request.priority,
                request.wifiOnly,
            )
        }

        private suspend fun insert(
            kind: JobKind,
            source: String,
            name: String,
            folder: String?,
            uri: String?,
            priority: JobPriority,
            wifiOnly: Boolean,
            maxBytes: Long? = null,
            idempotencyKey: String? = null,
        ): String {
            fun existingId(existing: TransferJobEntity): String {
                require(
                    existing.kind == kind && existing.source == source && existing.displayName == name &&
                        existing.destinationFolderId == folder && existing.priority == priority &&
                        existing.wifiOnly == wifiOnly && existing.maxBytes == maxBytes,
                ) { "Idempotency key was reused for a different transfer" }
                return existing.id
            }
            val existing = idempotencyKey?.let { dao.byIdempotencyKey(it) }
            if (existing != null) {
                val jobId = existingId(existing)
                workScheduler.schedule()
                return jobId
            }
            val now = clock.nowMillis()
            val id = UUID.randomUUID().toString()
            val job =
                TransferJobEntity(
                    id,
                    kind,
                    JobState.QUEUED,
                    priority,
                    source,
                    name,
                    folder,
                    uri,
                    maxBytes,
                    wifiOnly,
                    0L,
                    0L,
                    0,
                    0,
                    null,
                    null,
                    now,
                    now,
                    idempotencyKey = idempotencyKey,
                )
            val jobId =
                if (idempotencyKey == null) {
                    dao.put(job)
                    id
                } else if (dao.putIdempotently(job) != -1L) {
                    id
                } else {
                    dao.byIdempotencyKey(idempotencyKey)?.let(::existingId)
                        ?: error("Idempotent transfer insert conflicted without an existing job")
                }
            workScheduler.schedule()
            return jobId
        }

        override suspend fun pause(jobId: String): Boolean = transition(jobId, JobState.PAUSED)

        override suspend fun resume(jobId: String): Boolean {
            val job = dao.get(jobId) ?: return false
            if (job.state == JobState.WAITING_COOLDOWN && (job.resumeAtMillis ?: Long.MAX_VALUE) > clock.nowMillis()) {
                return false
            }
            return transition(jobId, JobState.QUEUED)
        }

        override suspend fun cancel(jobId: String): Boolean {
            val job = dao.get(jobId) ?: return false
            if (!JobStateMachine.canTransition(job.state.toAlgorithm(), JobState.CANCELLED.toAlgorithm())) return false
            val changed = dao.transition(jobId, job.state.name, JobState.CANCELLED.name, clock.nowMillis()) > 0
            if (changed) {
                workScheduler.cancel()
                workScheduler.schedule()
            }
            return changed
        }

        private suspend fun transition(
            jobId: String,
            target: JobState,
        ): Boolean {
            val job = dao.get(jobId) ?: return false
            if (!JobStateMachine.canTransition(job.state.toAlgorithm(), target.toAlgorithm())) return false
            val changed = dao.transition(jobId, job.state.name, target.name, clock.nowMillis()) > 0
            if (changed && target == JobState.PAUSED) {
                workScheduler.cancel()
                workScheduler.schedule()
            }
            if (changed && target == JobState.QUEUED) workScheduler.schedule()
            return changed
        }

        override suspend fun setPriority(
            jobId: String,
            priority: JobPriority,
        ): Boolean = dao.setPriority(jobId, priority.name, clock.nowMillis()) > 0

        override fun observeJobs(): Flow<List<JobUi>> =
            dao.observeAll().map { jobs -> jobs.map(TransferJobEntity::toUi) }

        override fun observeJob(jobId: String): Flow<JobUi?> = dao.observe(jobId).map { it?.toUi() }

        override fun engineState(): Flow<EngineState> =
            combine(dao.observeAll(), network.observe()) { jobs, connected ->
                val running = jobs.count { it.state == JobState.RUNNING }
                val queued =
                    jobs.count {
                        it.state == JobState.QUEUED ||
                            it.state == JobState.WAITING_COOLDOWN ||
                            it.state == JobState.WAITING_NETWORK
                    }
                val cooling = jobs.mapNotNull { it.resumeAtMillis }.minOrNull()
                EngineState(running, queued, cooling, jobs.any { it.wifiOnly && (!connected || !network.isWifi()) })
            }

        private suspend fun ensureStillRunning(jobId: String) {
            if (dao.get(jobId)?.state != JobState.RUNNING) {
                throw kotlinx.coroutines.CancellationException("Transfer is no longer running")
            }
        }

        private suspend fun ensureStillVerifying(jobId: String) {
            if (dao.get(jobId)?.state != JobState.VERIFYING) {
                throw kotlinx.coroutines.CancellationException("Transfer is no longer verifying")
            }
        }

        public suspend fun drain(): Boolean {
            dao.interrupted().forEach { interrupted ->
                if (dao.get(interrupted.id)?.state in setOf(JobState.PREPARING, JobState.RUNNING, JobState.VERIFYING)) {
                    dao.transition(interrupted.id, interrupted.state.name, JobState.QUEUED.name, clock.nowMillis())
                }
            }
            var blockedByNetwork = false
            var blockedByCooldown = false
            if (network.isConnected()) {
                dao.waitingNetwork().filter { !it.wifiOnly || network.isWifi() }.forEach { job ->
                    dao.transition(job.id, JobState.WAITING_NETWORK.name, JobState.QUEUED.name, clock.nowMillis())
                }
            }
            while (true) {
                val candidates = dao.runnableCandidates()
                val selected =
                    TransferScheduler.next(
                        candidates.map { job ->
                            ScheduledJob(
                                job.id,
                                job.priority.toAlgorithm(),
                                job.createdAtMillis,
                                job.state.toAlgorithm(),
                                job.resumeAtMillis,
                                job.wifiOnly,
                            )
                        },
                        SchedulerPolicy(1, 0, network.isWifi(), clock.nowMillis()),
                    )
                if (selected == null) {
                    blockedByNetwork =
                        candidates.any {
                            it.wifiOnly &&
                                (it.state == JobState.QUEUED || it.state == JobState.WAITING_NETWORK) &&
                                (!network.isConnected() || !network.isWifi())
                        }
                    blockedByCooldown = dao.waitingCooldown().isNotEmpty()
                    break
                }
                val job = candidates.firstOrNull { it.id == selected.id } ?: continue
                if (job.state == JobState.WAITING_COOLDOWN) {
                    dao.transition(job.id, JobState.WAITING_COOLDOWN.name, JobState.QUEUED.name, clock.nowMillis())
                    continue
                }
                if (job.wifiOnly && (!network.isConnected() || !network.isWifi())) {
                    blockedByNetwork =
                        dao.transition(
                            job.id,
                            job.state.name,
                            JobState.WAITING_NETWORK.name,
                            clock.nowMillis(),
                        ) > 0
                    continue
                }
                if (!JobStateMachine.canTransition(job.state.toAlgorithm(), JobState.PREPARING.toAlgorithm())) continue
                if (dao.transition(job.id, job.state.name, JobState.PREPARING.name, clock.nowMillis()) == 0) continue
                if (dao.transition(job.id, JobState.PREPARING.name, JobState.RUNNING.name, clock.nowMillis()) ==
                    0
                ) {
                    continue
                }
                try {
                    val outcome =
                        when (job.kind) {
                            JobKind.UPLOAD -> {
                                gateway.upload(
                                    job.source,
                                    job.displayName,
                                    job.destinationFolderId.orEmpty(),
                                ) { progress ->
                                    ensureStillRunning(job.id)
                                    dao
                                        .checkpoint(
                                            job.id,
                                            progress.completedBytes,
                                            progress.totalBytes,
                                            progress.completedParts,
                                            progress.totalParts,
                                            clock.nowMillis(),
                                        )
                                }
                            }

                            JobKind.FETCH -> {
                                gateway
                                    .fetch(
                                        job.source,
                                        job.destinationFolderId.orEmpty(),
                                        job.maxBytes ?: DEFAULT_FETCH_LIMIT,
                                    ) { progress ->
                                        ensureStillRunning(job.id)
                                        dao
                                            .checkpoint(
                                                job.id,
                                                progress.completedBytes,
                                                progress.totalBytes,
                                                progress.completedParts,
                                                progress.totalParts,
                                                clock.nowMillis(),
                                            )
                                    }
                            }

                            JobKind.DOWNLOAD, JobKind.TORRENT, JobKind.BACKUP, JobKind.RESTORE -> {
                                gateway.download(job.source, job.destinationUri) { progress ->
                                    ensureStillRunning(job.id)
                                    dao
                                        .checkpoint(
                                            job.id,
                                            progress.completedBytes,
                                            progress.totalBytes,
                                            progress.completedParts,
                                            progress.totalParts,
                                            clock.nowMillis(),
                                        )
                                }
                            }
                        }
                    ensureStillRunning(job.id)
                    if (dao.transition(job.id, JobState.RUNNING.name, JobState.VERIFYING.name, clock.nowMillis()) ==
                        0
                    ) {
                        continue
                    }
                    val verified = gateway.verify(outcome)
                    ensureStillVerifying(job.id)
                    if (verified) {
                        dao.complete(job.id, outcome.remoteId, clock.nowMillis())
                    } else {
                        dao.transition(
                            job.id,
                            JobState.VERIFYING.name,
                            JobState.FAILED.name,
                            clock.nowMillis(),
                        )
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    val current = dao.get(job.id)
                    if (current?.state == JobState.RUNNING) {
                        dao.transition(job.id, JobState.RUNNING.name, JobState.QUEUED.name, clock.nowMillis())
                    }
                    throw cancelled
                } catch (cooldown: app.tgcloud.core.transfer.api.TransferFailure.Cooldown) {
                    val now = clock.nowMillis()
                    val resumeAt = cooldown.resumeAtMillis.coerceAtLeast(now + 1_000L)
                    blockedByCooldown = dao.setCooldown(job.id, resumeAt, now) > 0
                } catch (_: app.tgcloud.core.transfer.api.TransferFailure.NetworkUnavailable) {
                    blockedByNetwork = dao.waitForNetwork(job.id, clock.nowMillis()) > 0
                } catch (_: app.tgcloud.core.transfer.api.TransferFailure.Retryable) {
                    val current = dao.get(job.id)
                    val exponent = (current?.attempt ?: 0).coerceAtMost(MAX_RETRY_EXPONENT)
                    val delay = minOf(BASE_RETRY_DELAY_MS shl exponent, MAX_RETRY_DELAY_MS)
                    val now = clock.nowMillis()
                    blockedByCooldown = dao.scheduleRetry(job.id, now + delay, now) > 0
                } catch (_: Exception) {
                    dao.fail(job.id, "transfer_failed", clock.nowMillis())
                }
            }
            return !blockedByNetwork && !blockedByCooldown
        }
    }

private const val MAX_IDEMPOTENCY_KEY_LENGTH = 255
private const val DEFAULT_FETCH_LIMIT: Long = 2L * 1024L * 1024L * 1024L
private const val BASE_RETRY_DELAY_MS = 30_000L
private const val MAX_RETRY_DELAY_MS = 6L * 60L * 60L * 1000L
private const val MAX_RETRY_EXPONENT = 10

private fun TransferJobEntity.toUi(): JobUi =
    JobUi(
        id,
        kind,
        state,
        priority,
        displayName,
        progressBytes,
        totalBytes,
        partsDone,
        partsTotal,
        error,
        resumeAtMillis,
        createdAtMillis,
        updatedAtMillis,
        remoteId,
    )

private fun JobPriority.toAlgorithm(): app.tgcloud.core.transfer.algorithm.JobPriority =
    when (this) {
        JobPriority.LOW -> app.tgcloud.core.transfer.algorithm.JobPriority.LOW
        JobPriority.NORMAL -> app.tgcloud.core.transfer.algorithm.JobPriority.NORMAL
        JobPriority.HIGH -> app.tgcloud.core.transfer.algorithm.JobPriority.HIGH
        JobPriority.USER_INITIATED -> app.tgcloud.core.transfer.algorithm.JobPriority.USER_INITIATED
    }

private fun JobState.toAlgorithm(): app.tgcloud.core.transfer.algorithm.JobState =
    app.tgcloud.core.transfer.algorithm.JobState
        .valueOf(name)
