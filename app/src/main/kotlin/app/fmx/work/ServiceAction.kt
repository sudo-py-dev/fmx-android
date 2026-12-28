package app.fmx.work

/** What a start of the service asks for: go on, or stop one job. */
sealed interface ServiceAction {
    data object Start : ServiceAction

    data class Stop(
        val jobId: String,
    ) : ServiceAction

    companion object {
        fun of(
            action: String?,
            jobId: String?,
        ): ServiceAction = if (action == QueueService.ACTION_STOP && jobId != null) Stop(jobId) else Start
    }
}
