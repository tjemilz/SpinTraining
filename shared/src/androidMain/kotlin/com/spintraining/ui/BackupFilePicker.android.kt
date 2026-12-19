package com.spintraining.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.spintraining.model.BackupCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
actual fun rememberBackupFilePicker(
    exportContent: suspend () -> String,
    onExportResult: (success: Boolean) -> Unit,
    onImportResult: (Result<String>) -> Unit
): BackupFilePicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentExportContent by rememberUpdatedState(exportContent)

    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val content = currentExportContent()
                    // "wt" truncates: overwriting a bigger existing file must not leave trailing bytes.
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.encodeToByteArray()) }
                        ?: error("no output stream")
                }.isSuccess
            }
            onExportResult(ok)
        }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val input = context.contentResolver.openInputStream(uri) ?: error("no input stream")
                    input.use { stream ->
                        // Bounded read: never load an arbitrarily large file into memory.
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val n = stream.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            if (out.size() > BackupCodec.MAX_FILE_BYTES) throw FileTooLargeException()
                        }
                        out.toByteArray().decodeToString()
                    }
                }.recoverCatching { e ->
                    throw IllegalStateException(
                        if (e is FileTooLargeException) "Fichier trop volumineux (5 Mo maximum)." else "Impossible de lire ce fichier."
                    )
                }
            }
            onImportResult(result)
        }
    }

    return remember(createLauncher, openLauncher) {
        BackupFilePicker(
            export = { name -> createLauncher.launch(name) },
            // Some file managers label .json as text or octet-stream.
            import = { openLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }
        )
    }
}

private class FileTooLargeException : Exception()
