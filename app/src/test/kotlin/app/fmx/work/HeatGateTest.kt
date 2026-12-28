package app.fmx.work

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeatGateTest {
    private fun gate(statuses: List<Int>): Pair<HeatGate, MutableList<Long>> {
        val left = statuses.toMutableList()
        var now = 0L
        val pauses = mutableListOf<Long>()
        val gate =
            HeatGate(
                status = { if (left.size > 1) left.removeAt(0) else left.first() },
                clock = { now },
                pause = { ms ->
                    pauses.add(ms)
                    now += ms
                },
            )
        return gate to pauses
    }

    @Test
    fun aCoolPhoneNeverWaits() =
        runTest {
            val (gate, pauses) = gate(listOf(0))
            gate.awaitCool()
            assertTrue(pauses.isEmpty())
            assertEquals(0L, gate.waitedMs)
        }

    @Test
    fun severeIsHotAndLightIsNot() =
        runTest {
            assertFalse(gate(listOf(2)).first.isTooHot())
            assertTrue(gate(listOf(3)).first.isTooHot())
            assertTrue(gate(listOf(4)).first.isTooHot())
        }

    @Test
    fun itWaitsWhileHotAndGoesOnWhenItCools() =
        runTest {
            val (gate, pauses) = gate(listOf(3, 4, 1))
            gate.awaitCool()
            assertEquals(listOf(HeatGate.STEP_MS, HeatGate.STEP_MS), pauses)
            assertEquals(2 * HeatGate.STEP_MS, gate.waitedMs)
        }
}
