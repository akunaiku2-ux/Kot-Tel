package app.tgcloud.core.transfer.algorithm

public enum class JobPriority(
    public val rank: Int,
) {
    LOW(0),
    NORMAL(1),
    HIGH(2),
    USER_INITIATED(3),
}

public data class ScheduledJob(
    val id: String,
    val priority: JobPriority,
    val createdAtMillis: Long,
    val state: JobState,
    val resumeAtMillis: Long? = null,
    val wifiOnly: Boolean = false,
)

public data class SchedulerPolicy(
    val maxRunning: Int,
    val runningNow: Int,
    val wifiConnected: Boolean,
    val nowMillis: Long,
)

/** Deterministic selection: priority, FIFO timestamp, then stable id. */
public object TransferScheduler {
    public fun next(
        jobs: List<ScheduledJob>,
        policy: SchedulerPolicy,
    ): ScheduledJob? {
        if (policy.maxRunning <= policy.runningNow) return null
        return jobs
            .asSequence()
            .filter {
                it.state == JobState.QUEUED ||
                    (it.state == JobState.WAITING_COOLDOWN && (it.resumeAtMillis ?: Long.MAX_VALUE) <= policy.nowMillis)
            }.filterNot { it.wifiOnly && !policy.wifiConnected }
            .sortedWith(
                compareByDescending<ScheduledJob> { it.priority.rank }.thenBy { it.createdAtMillis }.thenBy { it.id },
            ).firstOrNull()
    }
}
