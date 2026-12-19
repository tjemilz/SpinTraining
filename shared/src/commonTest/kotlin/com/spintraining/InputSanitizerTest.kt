package com.spintraining

import com.spintraining.model.ExerciseBlock
import com.spintraining.model.InputSanitizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InputSanitizerTest {
    @Test
    fun removesControlAndBidiCharacters() {
        // U+202E would display "exe.txt" as "txt.exe"
        assertEquals("abcexe.txt", InputSanitizer.clean("a\u0000b\u0007c\u202Eexe.txt\u2066\u200F", 100))
        assertEquals("a b", InputSanitizer.clean("a\tb", 100))
    }

    @Test
    fun newlinesOnlyWhereAllowed() {
        assertEquals("a b", InputSanitizer.clean("a\r\nb", 100))
        assertEquals("a\nb\nc", InputSanitizer.clean("a\r\nb\rc", 100, allowNewlines = true))
    }

    @Test
    fun trimsAndCapsLength() {
        assertEquals("abc", InputSanitizer.clean("  abcdef  ", 3))
        assertEquals("ab", InputSanitizer.clean("ab   cd", 4))
        assertEquals(InputSanitizer.MAX_NAME, InputSanitizer.clean("x".repeat(100_000), InputSanitizer.MAX_NAME).length)
    }

    @Test
    fun labelsCannotCarrySeparators() {
        assertEquals("PushPull", InputSanitizer.cleanLabel("Push|Pull"))
        assertEquals("Phase titre", InputSanitizer.cleanLabel("Phase: titre"))
        assertEquals("ab", InputSanitizer.filterLabelInput("a|:\nb"))
        assertEquals(InputSanitizer.MAX_LABEL, InputSanitizer.filterLabelInput("y".repeat(50)).length)
    }

    @Test
    fun joinedLabelsReadBackAsTheSameList() {
        val joined = InputSanitizer.joinLabels(listOf("Push|Legs", "Pull", "Pull", " ", "Core"))
        assertEquals(listOf("PushLegs", "Pull", "Core"), joined.split('|'))
        assertEquals(InputSanitizer.MAX_LABELS_PER_LIST, InputSanitizer.joinLabels(List(80) { "c$it" }).split('|').size)
    }

    @Test
    fun blocksAreBounded() {
        val b = InputSanitizer.cleanBlock(
            ExerciseBlock(phase = " : ", title = "t".repeat(500), details = "d\nd", restSeconds = 999_999)
        )
        assertEquals("Série", b.phase)
        assertEquals(InputSanitizer.MAX_TITLE, b.title.length)
        assertEquals("d\nd", b.details)
        assertEquals(InputSanitizer.MAX_REST_SECONDS, b.restSeconds)
        assertNull(InputSanitizer.cleanBlock(ExerciseBlock(title = "x", restSeconds = -5)).restSeconds)
    }
}
