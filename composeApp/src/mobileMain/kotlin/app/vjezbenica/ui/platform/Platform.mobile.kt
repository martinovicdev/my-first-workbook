package app.vjezbenica.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberShareFileLauncher
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.write
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Android and iOS: the same camera, save and share flows, provided by FileKit on both.

@Composable
internal actual fun rememberCameraLauncher(onPhoto: (suspend () -> ByteArray) -> Unit): CameraLauncher? {
    val camera = rememberCameraPickerLauncher { file ->
        if (file != null) onPhoto { file.readBytes() }
    }
    return remember(camera) { CameraLauncher { camera.launch() } }
}

/**
 * "Download" saves where the parent chooses (Files on iOS, the document picker on Android);
 * "Share / Save" opens the share sheet with the PDF, for mail, messages or a print app.
 */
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
                    // System picker declined or storage failed; stay alive without crashing.
                }
            }
        }
    }
    val sharer = rememberShareFileLauncher()
    return remember(saver, sharer) {
        PdfOutput(
            save = { bytes, fileName ->
                pending.bytes = bytes
                saver.launch(suggestedName = fileName.removeSuffix(".pdf"), defaultExtension = "pdf")
            },
            share = { bytes, fileName ->
                scope.launch {
                    try {
                        val file = FileKit.cacheDir / fileName
                        file.write(bytes)
                        sharer.launch(file)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Cache write or share sheet failed; stay alive without crashing.
                    }
                }
            },
        )
    }
}
