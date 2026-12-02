package app.vjezbenica.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

// The few things each platform does its own way. Everything else, from the template to the PDF
// bytes, is common code.

/**
 * Decodes a photo with the platform's own image stack. The result is upright: EXIF orientation is
 * applied, whether the platform decoder does it or common code has to. Null if it cannot be read.
 */
internal expect suspend fun decodePhoto(bytes: ByteArray): ImageBitmap?

/** Encodes as a baseline JPEG; [quality] is 0–100. */
internal expect fun ImageBitmap.encodeJpeg(quality: Int): ByteArray

/** Takes a photo with the device camera, where there is one to hand (phones and tablets). */
internal class CameraLauncher(val launch: () -> Unit)

@Composable
internal expect fun rememberCameraLauncher(onPhoto: (suspend () -> ByteArray) -> Unit): CameraLauncher?

/** Hands the finished PDF to the person: saved where they choose, or shared to another app. */
internal class PdfOutput(
    val save: (bytes: ByteArray, fileName: String) -> Unit,
    /** Null where the platform has no share sheet for files. */
    val share: ((bytes: ByteArray, fileName: String) -> Unit)?,
)

@Composable
internal expect fun rememberPdfOutput(): PdfOutput
