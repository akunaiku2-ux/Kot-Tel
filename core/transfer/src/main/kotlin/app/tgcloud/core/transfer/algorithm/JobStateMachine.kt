package app.tgcloud.core.transfer.algorithm

/** Durable transfer states shared by uploads, downloads and derived work. */
public enum class JobState {
    QUEUED,
    PREPARING,
    RUNNING,
    PAUSED,
    WAITING_COOLDOWN,
    WAITING_NETWORK,
    VERIFYING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

/** Pure transition policy; persistence must commit before publishing the next state. */
public object JobStateMachine {
    private val transitions: Map<JobState, Set<JobState>> =
        mapOf(
            JobState.QUEUED to setOf(JobState.PREPARING, JobState.CANCELLED, JobState.PAUSED),
            JobState.PREPARING to
                setOf(JobState.RUNNING, JobState.WAITING_NETWORK, JobState.FAILED, JobState.CANCELLED, JobState.PAUSED),
            JobState.RUNNING to
                setOf(
                    JobState.PAUSED,
                    JobState.WAITING_COOLDOWN,
                    JobState.WAITING_NETWORK,
                    JobState.VERIFYING,
                    JobState.FAILED,
                    JobState.CANCELLED,
                ),
            JobState.PAUSED to setOf(JobState.QUEUED, JobState.CANCELLED),
            JobState.WAITING_COOLDOWN to setOf(JobState.QUEUED, JobState.CANCELLED, JobState.PAUSED),
            JobState.WAITING_NETWORK to setOf(JobState.QUEUED, JobState.CANCELLED, JobState.PAUSED),
            JobState.VERIFYING to setOf(JobState.QUEUED, JobState.COMPLETED, JobState.FAILED, JobState.CANCELLED),
            JobState.COMPLETED to emptySet(),
            JobState.FAILED to setOf(JobState.QUEUED, JobState.CANCELLED),
            JobState.CANCELLED to emptySet(),
        )

    public fun canTransition(
        from: JobState,
        to: JobState,
    ): Boolean = transitions[from].orEmpty().contains(to)

    public fun transition(
        from: JobState,
        to: JobState,
    ): JobState? = to.takeIf { canTransition(from, to) }

    public fun isTerminal(state: JobState): Boolean =
        state in setOf(JobState.COMPLETED, JobState.FAILED, JobState.CANCELLED)
}
