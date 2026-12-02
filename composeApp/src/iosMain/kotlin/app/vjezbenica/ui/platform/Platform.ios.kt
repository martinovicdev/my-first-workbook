package app.vjezbenica.ui.platform

import androidx.compose.ui.graphics.ImageBitmap
import app.vjezbenica.photo.ImageHeader
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImageOrientation
import platform.posix.memcpy

/**
 * Skia first. iPhones shoot HEIC, which Skia cannot read, so those go through UIKit once, have
 * their EXIF orientation baked upright into pixels (since UIImageJPEGRepresentation drops EXIF),
 * and come back as a high-quality JPEG for Skia.
 */
internal actual suspend fun decodePhoto(bytes: ByteArray): ImageBitmap? = withContext(Dispatchers.IO) {
    skiaDecode(bytes) ?: if (ImageHeader.isHeic(bytes)) heicToJpeg(bytes)?.let(::skiaDecode) else null
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun heicToJpeg(bytes: ByteArray): ByteArray? {
    val data = bytes.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
    }
    val image = UIImage.imageWithData(data) ?: return null
    val upright = bakeOrientation(image)
    val jpeg = UIImageJPEGRepresentation(upright, 0.95) ?: return null
    val size = jpeg.length.toInt()
    if (size == 0) return null
    return ByteArray(size).also { out ->
        out.usePinned { pinned -> memcpy(pinned.addressOf(0), jpeg.bytes, jpeg.length) }
    }
}

/** Redraws a rotated [UIImage] upright at 1:1 pixel scale so JPEG bytes carry upright pixels. */
@OptIn(ExperimentalForeignApi::class)
private fun bakeOrientation(image: UIImage): UIImage {
    if (image.imageOrientation == UIImageOrientation.UIImageOrientationUp) return image
    val format = UIGraphicsImageRendererFormat.defaultFormat().apply {
        scale = 1.0
        opaque = true
    }
    val renderer = UIGraphicsImageRenderer(size = image.size, format = format)
    return renderer.imageWithActions {
        val rect = image.size.useContents { CGRectMake(0.0, 0.0, width, height) }
        image.drawInRect(rect)
    }
}
