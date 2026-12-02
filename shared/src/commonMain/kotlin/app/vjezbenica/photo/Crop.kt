package app.vjezbenica.photo

import app.vjezbenica.workbook.EGG_RATIO
import kotlin.math.max
import kotlin.math.min

// The crop: an egg-shaped box 0.8275 wide to 1 tall, chosen once by dragging
// and zooming, stored once as a 1100 × 1330 px JPEG at quality 90.

const val CROP_OUTPUT_WIDTH = 1100
const val CROP_OUTPUT_HEIGHT = 1330

/** Below this many original pixels the "too small" warning shows (about 150 ppi on the cover). */
private const val WARN_WIDTH = 550
private const val WARN_HEIGHT = 665

const val MAX_ZOOM = 8.0

/** Largest working copy: 16,777,216 px, the smallest canvas limit of a current phone. */
const val MAX_WORKING_PIXELS = 16_777_216L

data class CropSize(val width: Double, val height: Double)

/**
 * Where the crop sits, independent of screen size: [zoom] 1 means the photo just covers the
 * egg's box; ([centerX], [centerY]) is the crop box's centre in source pixels.
 */
data class CropState(val zoom: Double, val centerX: Double, val centerY: Double) {

    fun size(imageWidth: Int, imageHeight: Int): CropSize = cropSize(imageWidth, imageHeight, zoom)

    fun clamped(imageWidth: Int, imageHeight: Int): CropState {
        val z = zoom.coerceIn(1.0, MAX_ZOOM)
        val (w, h) = cropSize(imageWidth, imageHeight, z)
        return CropState(
            zoom = z,
            centerX = min(imageWidth - w / 2, max(w / 2, centerX)),
            centerY = min(imageHeight - h / 2, max(h / 2, centerY)),
        )
    }

    fun isTooSmall(imageWidth: Int, imageHeight: Int): Boolean {
        val (w, h) = size(imageWidth, imageHeight)
        return w < WARN_WIDTH || h < WARN_HEIGHT
    }

    companion object {
        /** Centred, nudged up a little: faces tend to sit above the middle of a portrait. */
        fun initial(imageWidth: Int, imageHeight: Int): CropState {
            val (_, h) = cropSize(imageWidth, imageHeight, 1.0)
            return CropState(1.0, imageWidth / 2.0, imageHeight / 2.0 - (imageHeight - h) * 0.15)
                .clamped(imageWidth, imageHeight)
        }
    }
}

/** Size of the crop box in source pixels: at zoom 1, as large as fits with the egg's proportions. */
fun cropSize(imageWidth: Int, imageHeight: Int, zoom: Double): CropSize {
    val baseHeight = min(imageHeight.toDouble(), imageWidth / EGG_RATIO)
    val h = baseHeight / zoom
    return CropSize(h * EGG_RATIO, h)
}
