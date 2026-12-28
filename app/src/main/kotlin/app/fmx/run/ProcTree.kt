package app.fmx.run

import java.io.File

/**
 * Finds a process and everything it started, by reading /proc.
 * Android has no pgrep, and a killed shell leaves its children running.
 */
internal object ProcTree {
    fun children(pid: Int): List<Int> {
        val parents = mutableMapOf<Int, Int>()
        File("/proc").list()?.forEach { name ->
            val child = name.toIntOrNull() ?: return@forEach
            val parent = parentOf(child) ?: return@forEach
            parents[child] = parent
        }
        val found = mutableListOf<Int>()
        var level = listOf(pid)
        while (level.isNotEmpty()) {
            val next = mutableListOf<Int>()
            parents.forEach { (child, parent) ->
                if (parent in level && child !in found) {
                    found.add(child)
                    next.add(child)
                }
            }
            level = next
        }
        return found
    }

    private fun parentOf(pid: Int): Int? {
        val stat = runCatching { File("/proc/$pid/stat").readText() }.getOrNull() ?: return null
        // The name is in brackets and may hold spaces; the fields after it are fixed.
        val afterName = stat.substringAfterLast(')')
        return afterName
            .trim()
            .split(' ')
            .getOrNull(1)
            ?.toIntOrNull()
    }
}
