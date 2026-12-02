package app.vjezbenica.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.write
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal actual suspend fun decodePhoto(bytes: ByteArray): ImageBitmap? =
    withContext(Dispatchers.IO) { skiaDecode(bytes) }

/** A desktop has no camera flow worth offering. */
@Composable
internal actual fun rememberCameraLauncher(onPhoto: (suspend () -> ByteArray) -> Unit): CameraLauncher? = null

/** "Download" opens the system save dialog; a desktop has no share sheet. */
@Composable
internal actual fun rememberPdfOutput(): PdfOutput {
    val scope = rememberCoroutineScope()
    val pending = remember { PendingBytes() }
    val saver = rememberFileSaverLauncher(dialogSettings = FileKitDialogSettings.createDefault()) { file ->
        val bytes = pending.bytes
        if (file != null && bytes != null) {
            scope.launch {
                try {
                    file.write(bytes)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Save dialog target could not be written; stay alive without crashing.
                }
            }
        }
    }
    return remember(saver) {
        PdfOutput(
            save = { bytes, fileName ->
                pending.bytes = bytes
                saver.launch(suggestedName = fileName.removeSuffix(".pdf"), defaultExtension = "pdf")
            },
            share = null,
        )
    }
}
