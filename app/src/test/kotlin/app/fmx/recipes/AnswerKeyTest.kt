package app.fmx.recipes

import app.fmx.tools.Options
import app.fmx.tools.OptionsJson
import app.fmx.tools.Tool
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AnswerKeyTest {
    /** Tools whose recipes are not written yet. A finished tool never comes back in here. */
    private val open: Set<String> =
        Tool.Simple.entries
            .map { it.name }
            .toSet() -
            setOf(
                "Compress",
                "Trim",
                "RemoveAudio",
                "Mux",
                "Rotate",
                "Split",
                "Crop",
                "Speed",
                "Delogo",
                "AddSubtitles",
                "ExtractSubtitles",
                "ExtractFrames",
                "Volume",
                "Normalize",
                "Repair",
                "Reverse",
                "Fade",
                "Stabilize",
                "Denoise",
                "Sharpen",
                "AudioDenoise",
                "TrimSilence",
                "Karaoke",
                "ThumbnailSheet",
                "WaveformVideo",
                "JoinVideo",
                "Slideshow",
                "EditTags",
                "JoinImages",
                "RemoveImageMetadata",
                "JoinAudio",
                "AudioMix",
                "VideoMix",
            )

    private val cases: List<KeyCase> by lazy {
        val text = checkNotNull(javaClass.getResourceAsStream("/answer-key.json")) { "no answer key" }.bufferedReader().readText()
        AnswerKey.read(text)
    }

    @Test
    fun theAnswerKeyIsTheWholeOne() {
        assertEquals(252, cases.size)
    }

    @Test
    fun everyCaseGivesTheSameArgumentsAsThePc() {
        var right = 0
        val wrong = mutableListOf<String>()
        val rightByTool = mutableMapOf<String, Int>()
        val countByTool = mutableMapOf<String, Int>()
        cases.forEach { case ->
            countByTool[case.toolName] = (countByTool[case.toolName] ?: 0) + 1
            val ok = agrees(case)
            if (ok) {
                right++
                rightByTool[case.toolName] = (rightByTool[case.toolName] ?: 0) + 1
            } else {
                wrong.add("${case.name} (${case.toolName})")
            }
        }
        println("ANSWER KEY: $right of ${cases.size} right")
        // The exact count is the invariant, not the printout: an open tool
        // regressing, or a finished one slipping, fails here. It moves only
        // when a tool is finished on purpose. EditTags was the last open 3;
        // MediaInfo and Download have no recipe and no key cases.
        assertEquals("answer key right count", 252, right)
        assertEquals("answer key case count", 252, cases.size)

        val brokenOutsideOpen = wrong.filter { name -> cases.first { "${it.name} (${it.toolName})" == name }.toolName !in open }
        assertTrue("wrong and not open: $brokenOutsideOpen", brokenOutsideOpen.isEmpty())

        val finishedButOpen = rightByTool.filterKeys { it in open && rightByTool[it] == countByTool[it] }.keys
        assertTrue("done, take out of open: $finishedButOpen", finishedButOpen.isEmpty())
    }

    private fun agrees(case: KeyCase): Boolean =
        try {
            val plan = buildPlan(case.tool, case.inputs, case.output, case.options)
            val wanted = case.args
            wanted != null &&
                plan.args == wanted &&
                sameSecs(plan.expectedSecs, case.expectedSecs) &&
                plan.memoryLimit == case.memoryLimit
        } catch (e: PlanException) {
            case.error == e.error.name
        }

    private fun sameSecs(
        one: Double?,
        other: Double?,
    ): Boolean = if (one == null || other == null) one == other else abs(one - other) < 0.000001

    @Test
    fun defaultsAreTheSameAsOnThePc() {
        val root =
            Json { ignoreUnknownKeys = true }
                .parseToJsonElement(checkNotNull(javaClass.getResourceAsStream("/answer-key.json")).bufferedReader().readText())
        val defaults = root.let { it as kotlinx.serialization.json.JsonObject }.getValue("defaults")
        val decoded = OptionsJson.decodeFromJsonElement(Options.serializer(), defaults)
        assertEquals(Options(), decoded)
    }
}
