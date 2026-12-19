package com.spintraining.model

/**
 * Single place where user- or file-provided text is normalized before storage.
 * Applied at the repository and backup boundaries; the UI only enforces the same limits while typing.
 */
object InputSanitizer {
    const val MAX_NAME = 80
    const val MAX_LABEL = 24
    const val MAX_TITLE = 200
    const val MAX_DETAILS = 1_000
    const val MAX_NOTE = 1_000
    const val MAX_REST_SECONDS = 3_600
    const val MAX_LABELS_PER_LIST = 50

    /** Separators with a meaning in storage (`|` joins category lists) or in the quick-entry format (`:` ends the phase). */
    private val RESERVED_IN_LABELS = setOf('|', ':')

    /**
     * Removes control characters (newlines kept only if [allowNewlines]) and bidi overrides/isolates,
     * which can make text display differently from what it contains, then trims and caps the length.
     */
    fun clean(text: String, maxLength: Int, allowNewlines: Boolean = false): String {
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        return buildString(minOf(normalized.length, maxLength)) {
            for (c in normalized) {
                when {
                    c == '\n' -> append(if (allowNewlines) '\n' else ' ')
                    c == '\t' -> append(' ')
                    isUnsafe(c) -> Unit
                    else -> append(c)
                }
            }
        }.trim().take(maxLength).trimEnd()
    }

    /** Like [clean], for names that are stored in separator-joined lists or used as phase prefixes. */
    fun cleanLabel(text: String, maxLength: Int = MAX_LABEL): String =
        clean(text.filterNot { it in RESERVED_IN_LABELS }, maxLength)

    /** Filter applied while typing a label, so the user never sees a character silently dropped on save. */
    fun filterLabelInput(text: String, maxLength: Int = MAX_LABEL): String =
        text.filterNot { it in RESERVED_IN_LABELS || it == '\n' || isUnsafe(it) }.take(maxLength)

    /** Joins labels with '|' once each is stripped of '|', so a name can never split into several entries when read back. */
    fun joinLabels(labels: List<String>): String =
        labels.map { cleanLabel(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_LABELS_PER_LIST)
            .joinToString("|")

    fun cleanBlock(block: ExerciseBlock): ExerciseBlock = block.copy(
        phase = cleanLabel(block.phase).ifBlank { WorkoutTextParser.DEFAULT_PHASE },
        title = clean(block.title, MAX_TITLE),
        details = clean(block.details, MAX_DETAILS, allowNewlines = true),
        restSeconds = block.restSeconds?.takeIf { it > 0 }?.coerceAtMost(MAX_REST_SECONDS)
    )

    private fun isUnsafe(c: Char): Boolean =
        c.isISOControl() || c in '\u202A'..'\u202E' || c in '\u2066'..'\u2069' || c == '\u200E' || c == '\u200F'
}
