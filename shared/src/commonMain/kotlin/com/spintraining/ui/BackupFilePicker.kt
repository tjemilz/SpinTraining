package com.spintraining.ui

import androidx.compose.runtime.Composable

class BackupFilePicker(
    /** Opens a "save as" dialog, then writes the produced content to the chosen file. */
    val export: (suggestedName: String) -> Unit,
    /** Opens a file chooser, then reads the chosen file as text. */
    val import: () -> Unit
)

/**
 * [exportContent] is called only once a destination is chosen, so nothing is held across the system dialog.
 * [onExportResult]: true once written, false on write error (cancelling calls nothing).
 * [onImportResult]: file text, or a failure with a user-facing message (cancelling calls nothing).
 */
@Composable
expect fun rememberBackupFilePicker(
    exportContent: suspend () -> String,
    onExportResult: (success: Boolean) -> Unit,
    onImportResult: (Result<String>) -> Unit
): BackupFilePicker
