package app.fmx.work

/**
 * A hot phone is left alone. Work waits while the phone is hot and goes on
 * as soon as it is below it again. The clock and the status are passed in.
 */
class HeatGate(
    private val status: () -> Int,
    private val clock: () -> Long,
    private val pause: suspend (Long) -> Unit,
) {
    var waitedMs: Long = 0
        private set

    fun isTooHot(): Boolean = status() >= THERMAL_SEVERE

    /** Waits while the phone is hot, and returns when it is not. */
    suspend fun awaitCool() {
        val started = clock()
        while (isTooHot()) pause(STEP_MS)
        waitedMs = clock() - started
    }

    companion object {
        /** `PowerManager.THERMAL_STATUS_SEVERE`. A device test keeps the two the same. */
        const val THERMAL_SEVERE = 3
        const val STEP_MS = 2_000L
    }
}
