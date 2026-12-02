package app.vjezbenica.ui.photo

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.vjezbenica.photo.CROP_OUTPUT_HEIGHT
import app.vjezbenica.photo.CROP_OUTPUT_WIDTH
import app.vjezbenica.photo.CropState
import app.vjezbenica.photo.MAX_WORKING_PIXELS
import app.vjezbenica.ui.platform.decodePhoto
import app.vjezbenica.ui.platform.encodeJpeg
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * A photo ready for cropping. Everything stays on the device.
 *
 * @property source the working copy, shrunk once on arrival; the crop is always drawn from it.
 * @property display a smaller copy for the cropper on screen.
 */
class OpenedPhoto(val source: ImageBitmap, val display: ImageBitmap) {
    val width: Int get() = source.width
    val height: Int get() = source.height
}

/** The crop, as the preview draws it and as the PDF stores it. */
class CropImage(val bitmap: ImageBitmap, val jpeg: ByteArray)

class CannotOpenPhoto : Exception("This image cannot be opened")

private const val DISPLAY_MAX_SIDE = 1600
private const val CROP_JPEG_QUALITY = 90

suspend fun openPhoto(bytes: ByteArray): OpenedPhoto {
    val decoded = decodePhoto(bytes) ?: throw CannotOpenPhoto()
    if (decoded.width == 0 || decoded.height == 0) throw CannotOpenPhoto()
    val source = shrinkToPixels(decoded, MAX_WORKING_PIXELS)
    val k = min(1.0, DISPLAY_MAX_SIDE.toDouble() / max(source.width, source.height))
    val display = if (k < 1.0) {
        scaled(source, (source.width * k).roundToInt(), (source.height * k).roundToInt())
    } else {
        source
    }
    return OpenedPhoto(source, display)
}

/** Draws the crop from the working copy, never from the display copy. */
fun renderCrop(photo: OpenedPhoto, crop: CropState): CropImage {
    val (w, h) = crop.size(photo.width, photo.height)
    val target = ImageBitmap(CROP_OUTPUT_WIDTH, CROP_OUTPUT_HEIGHT)
    val canvas = Canvas(target)
    canvas.drawRect(
        0f,
        0f,
        CROP_OUTPUT_WIDTH.toFloat(),
        CROP_OUTPUT_HEIGHT.toFloat(),
        Paint().apply { color = Color.White },
    )
    val left = (crop.centerX - w / 2).roundToInt().coerceIn(0, photo.width - 1)
    val top = (crop.centerY - h / 2).roundToInt().coerceIn(0, photo.height - 1)
    canvas.drawImageRect(
        image = photo.source,
        srcOffset = IntOffset(left, top),
        srcSize = IntSize(
            w.roundToInt().coerceIn(1, photo.width - left),
            h.roundToInt().coerceIn(1, photo.height - top),
        ),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(CROP_OUTPUT_WIDTH, CROP_OUTPUT_HEIGHT),
        paint = smoothPaint(),
    )
    return CropImage(target, target.encodeJpeg(CROP_JPEG_QUALITY))
}

private fun shrinkToPixels(image: ImageBitmap, maxPixels: Long): ImageBitmap {
    val pixels = image.width.toLong() * image.height
    if (pixels <= maxPixels) return image
    val k = sqrt(maxPixels.toDouble() / pixels)
    return scaled(image, max(1, floor(image.width * k).toInt()), max(1, floor(image.height * k).toInt()))
}

private fun scaled(image: ImageBitmap, width: Int, height: Int): ImageBitmap {
    val target = ImageBitmap(width, height)
    Canvas(target).drawImageRect(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(width, height),
        paint = smoothPaint(),
    )
    return target
}

private fun smoothPaint() = Paint().apply {
    filterQuality = FilterQuality.High
    isAntiAlias = true
}
