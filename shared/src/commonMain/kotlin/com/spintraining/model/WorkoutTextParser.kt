package com.spintraining.model

data class ParsedWorkoutText(
    val blocks: List<ExerciseBlock>,
    /** 0-based indices (in the input's lines) of non-blank lines that produced no block. */
    val ignoredLines: List<Int>
)

/**
 * Quick-entry format, one block per line:
 *   [Phase:] title [| details] [| rest]
 * e.g. "Série: 4x100m crawl | 1 souple, 2 allures | 30s"
 */
object WorkoutTextParser {
    // Bounds the work done on pasted/shared text.
    const val MAX_INPUT_CHARS = 10_000
    const val MAX_BLOCKS = 100

    const val DEFAULT_PHASE = "Série"
    private const val MAX_PHASE_LENGTH = 24

    private val bulletPrefix = Regex("""^(?:[-•*·]|\d{1,3}[.)])\s+""")
    private const val REST_WORD = """(?:repos|récup|recup|r)?\s*"""
    private val secondsRest = Regex("""^$REST_WORD(\d{1,4})\s*(?:s|sec|secs|secondes?|")$""", RegexOption.IGNORE_CASE)
    private val minutesRest = Regex("""^$REST_WORD(\d{1,3})\s*(?:min|mn|')\s*(?:(\d{1,2})\s*(?:s|sec|")?)?$""", RegexOption.IGNORE_CASE)

    fun parse(text: String, knownPhases: List<String>): ParsedWorkoutText {
        val blocks = mutableListOf<ExerciseBlock>()
        val ignored = mutableListOf<Int>()

        text.take(MAX_INPUT_CHARS).lines().forEachIndexed { index, rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEachIndexed
            val block = parseLine(line.replace(bulletPrefix, ""), knownPhases)
            if (block == null || blocks.size >= MAX_BLOCKS) {
                ignored.add(index)
            } else {
                blocks.add(block)
            }
        }

        return ParsedWorkoutText(blocks, ignored)
    }

    private fun parseLine(line: String, knownPhases: List<String>): ExerciseBlock? {
        val segments = line.split('|').map { it.trim() }
        val (phase, title) = splitPhase(segments.first(), knownPhases)
        if (title.isBlank()) return null

        val extras = segments.drop(1).filter { it.isNotEmpty() }
        val restIndex = extras.indexOfLast { parseRest(it) != null }
        val rest = if (restIndex >= 0) parseRest(extras[restIndex]) else null
        val details = extras.filterIndexed { i, _ -> i != restIndex }.joinToString(", ")

        return InputSanitizer.cleanBlock(
            ExerciseBlock(phase = phase, title = title, details = details, restSeconds = rest)
        ).takeIf { it.title.isNotBlank() }
    }

    private fun splitPhase(head: String, knownPhases: List<String>): Pair<String, String> {
        val colon = head.indexOf(':')
        if (colon <= 0) return DEFAULT_PHASE to head

        val prefix = head.substring(0, colon).trim()
        // Digits mean it's part of the title ("Allure 4:30/km"), not a phase.
        if (prefix.length > MAX_PHASE_LENGTH || prefix.any { it.isDigit() }) {
            return DEFAULT_PHASE to head
        }

        val key = normalize(prefix)
        val phase = knownPhases.firstOrNull { normalize(it) == key }
            ?: prefix.replaceFirstChar { it.uppercase() }
        return phase to head.substring(colon + 1).trim()
    }

    /** Returns seconds for inputs like "45s", "90\"", "1min", "1'30", "1min30", "repos 30s". */
    fun parseRest(input: String): Int? {
        val s = input.trim()
        secondsRest.matchEntire(s)?.let { return it.groupValues[1].toInt() }
        minutesRest.matchEntire(s)?.let { m ->
            val minutes = m.groupValues[1].toInt()
            val seconds = m.groupValues[2].toIntOrNull() ?: 0
            return minutes * 60 + seconds
        }
        return null
    }

    fun formatRest(seconds: Int): String = when {
        seconds < 60 -> "${seconds}s"
        seconds % 60 == 0 -> "${seconds / 60}min"
        else -> "${seconds / 60}min${(seconds % 60).toString().padStart(2, '0')}"
    }

    fun format(blocks: List<ExerciseBlock>): String = blocks.joinToString("\n") { block ->
        buildString {
            append(InputSanitizer.cleanLabel(block.phase).ifBlank { DEFAULT_PHASE }).append(": ").append(clean(block.title))
            if (block.details.isNotBlank()) append(" | ").append(clean(block.details))
            block.restSeconds?.takeIf { it > 0 }?.let { append(" | ").append(formatRest(it)) }
        }
    }

    // Keeps a field from breaking the one-line, pipe-separated format.
    private fun clean(field: String): String =
        field.replace('|', '/').replace(Regex("""\s*\n\s*"""), ", ").trim()

    private fun normalize(s: String): String = s.lowercase()
        .replace(Regex("[éèêë]"), "e")
        .replace(Regex("[àâä]"), "a")
        .replace(Regex("[îï]"), "i")
        .replace(Regex("[ôö]"), "o")
        .replace(Regex("[ùûü]"), "u")
        .replace("ç", "c")
        .trim()
}
