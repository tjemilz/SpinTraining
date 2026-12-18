package com.spintraining

import com.spintraining.model.ExerciseBlock
import com.spintraining.model.WorkoutTextParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorkoutTextParserTest {
    private val phases = listOf("Échauffement", "Série", "Récupération")

    @Test
    fun fullLine() {
        val r = WorkoutTextParser.parse("Série: 4x100m crawl | 1 souple, 2 allures | 30s", phases)
        assertEquals(listOf(ExerciseBlock(phase = "Série", title = "4x100m crawl", details = "1 souple, 2 allures", restSeconds = 30)), r.blocks)
        assertEquals(emptyList<Int>(), r.ignoredLines)
    }

    @Test
    fun titleOnlyGetsDefaultPhase() {
        val b = WorkoutTextParser.parse("200m souple", phases).blocks.single()
        assertEquals(ExerciseBlock(phase = "Série", title = "200m souple"), b)
    }

    @Test
    fun phaseMatchIgnoresCaseAndAccents() {
        val b = WorkoutTextParser.parse("echauffement : 400m 4N", phases).blocks.single()
        assertEquals("Échauffement", b.phase)
        assertEquals("400m 4N", b.title)
    }

    @Test
    fun unknownPhaseIsKept() {
        assertEquals("Pyramide", WorkoutTextParser.parse("pyramide: 50-100-150", phases).blocks.single().phase)
    }

    @Test
    fun colonWithDigitsStaysInTitle() {
        val b = WorkoutTextParser.parse("Footing allure 5:30/km", phases).blocks.single()
        assertEquals("Série", b.phase)
        assertEquals("Footing allure 5:30/km", b.title)
    }

    @Test
    fun restWithoutDetails() {
        val b = WorkoutTextParser.parse("Série: Squat 4x8 | 1min30", phases).blocks.single()
        assertEquals("", b.details)
        assertEquals(90, b.restSeconds)
    }

    @Test
    fun bulletsBlankAndEmptyTitleLines() {
        val r = WorkoutTextParser.parse("- 4x50 jambes\n\n2. 100 souple\nSérie:\n1.5km footing", phases)
        assertEquals(listOf("4x50 jambes", "100 souple", "1.5km footing"), r.blocks.map { it.title })
        assertEquals(listOf(3), r.ignoredLines)
    }

    @Test
    fun restFormats() {
        assertEquals(45, WorkoutTextParser.parseRest("45s"))
        assertEquals(45, WorkoutTextParser.parseRest("45 sec"))
        assertEquals(90, WorkoutTextParser.parseRest("90\""))
        assertEquals(60, WorkoutTextParser.parseRest("1min"))
        assertEquals(90, WorkoutTextParser.parseRest("1'30"))
        assertEquals(125, WorkoutTextParser.parseRest("2min05"))
        assertEquals(30, WorkoutTextParser.parseRest("repos 30s"))
        assertNull(WorkoutTextParser.parseRest("400m"))
        assertNull(WorkoutTextParser.parseRest("2 allures"))
    }

    @Test
    fun formatRoundTrip() {
        val blocks = listOf(
            ExerciseBlock(phase = "Échauffement", title = "400m", details = "NL | dos\nbrasse", restSeconds = 60),
            ExerciseBlock(phase = "Série", title = "4x100", restSeconds = 90),
            ExerciseBlock(phase = "Récupération", title = "200 souple")
        )
        val text = WorkoutTextParser.format(blocks)
        assertEquals("Échauffement: 400m | NL / dos, brasse | 1min\nSérie: 4x100 | 1min30\nRécupération: 200 souple", text)
        val back = WorkoutTextParser.parse(text, phases).blocks
        assertEquals(blocks.map { it.copy(details = it.details.replace("|", "/").replace("\n", ", ")) }, back)
    }

    @Test
    fun blockLimit() {
        val text = (1..WorkoutTextParser.MAX_BLOCKS + 5).joinToString("\n") { "bloc $it" }
        val r = WorkoutTextParser.parse(text, phases)
        assertEquals(WorkoutTextParser.MAX_BLOCKS, r.blocks.size)
        assertEquals(5, r.ignoredLines.size)
    }
}
