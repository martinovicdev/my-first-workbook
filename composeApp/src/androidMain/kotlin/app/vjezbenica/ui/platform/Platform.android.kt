package app.vjezbenica.ui.platform

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.vjezbenica.photo.MAX_WORKING_PIXELS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer

/**
 * ImageDecoder reads JPEG, PNG, WebP and HEIC, and turns the photo upright from its EXIF data.
 * Large photos are subsampled while decoding, so a 50 MP picture never sits in memory at full size.
 */
internal actual suspend fun decodePhoto(bytes: ByteArray): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            var sample = 1
            while (info.size.width.toLong() / sample * (info.size.height / sample) > MAX_WORKING_PIXELS) sample *= 2
            decoder.setTargetSampleSize(sample)
        }.asImageBitmap()
    } catch (e: ImageDecoder.DecodeException) {
        null
    } catch (e: IOException) {
        null
    }
}

internal actual fun ImageBitmap.encodeJpeg(quality: Int): ByteArray = ByteArrayOutputStream().use { out ->
    check(asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, quality, out)) { "JPEG encoding failed" }
    out.toByteArray()
}
