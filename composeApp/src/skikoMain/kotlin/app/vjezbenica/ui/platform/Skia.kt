package app.vjezbenica.ui.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

// Desktop, iOS and the browser all draw with Skia (through Skiko), so they decode and encode
// images the same way. Skia applies the EXIF orientation while decoding.

internal fun skiaDecode(bytes: ByteArray): ImageBitmap? = try {
    Image.makeFromEncoded(bytes).toComposeImageBitmap()
} catch (e: IllegalArgumentException) {
    null
}

internal actual fun ImageBitmap.encodeJpeg(quality: Int): ByteArray {
    val data = Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.JPEG, quality)
    return checkNotNull(data) { "JPEG encoding failed" }.bytes
}
