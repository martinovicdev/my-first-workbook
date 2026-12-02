package app.vjezbenica.ui.photo

import app.vjezbenica.photo.CROP_OUTPUT_HEIGHT
import app.vjezbenica.photo.CROP_OUTPUT_WIDTH
import app.vjezbenica.photo.CropState
import kotlinx.coroutines.test.runTest
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PhotoProcessingTest {

    @Test
    fun phonePhotosComeOutUpright() = runTest {
        // A 300 × 200 landscape JPEG that says "turn me 90° clockwise", as phones write portraits.
        val photo = openPhoto(withOrientation(jpeg(300, 200), orientation = 6))
        assertEquals(200, photo.width)
        assertEquals(300, photo.height)
    }

    @Test
    fun theCropIsAJpegOfTheAgreedSize() = runTest {
        val photo = openPhoto(jpeg(1200, 1600))
        val crop = renderCrop(photo, CropState.initial(photo.width, photo.height))
        assertEquals(CROP_OUTPUT_WIDTH, crop.bitmap.width)
        assertEquals(CROP_OUTPUT_HEIGHT, crop.bitmap.height)
        val decoded = ImageIO.read(crop.jpeg.inputStream())
        assertEquals(CROP_OUTPUT_WIDTH, decoded.width)
        assertEquals(CROP_OUTPUT_HEIGHT, decoded.height)
    }

    @Test
    fun hugePhotosAreShrunkToTheWorkingSize() = runTest {
        val photo = openPhoto(jpeg(6000, 4000))
        assertTrue(photo.width.toLong() * photo.height <= 16_777_216)
        assertTrue(photo.display.width <= 1600 && photo.display.height <= 1600)
    }

    @Test
    fun notAnImageIsRefused() = runTest {
        assertFailsWith<CannotOpenPhoto> { openPhoto("not a photo".encodeToByteArray()) }
    }

    @Test
    fun samplePhotoCropsToFullPrintResolution() {
        val sample = createSamplePhoto()
        val crop = renderCrop(sample, CropState.initial(sample.width, sample.height))
        assertEquals(CROP_OUTPUT_WIDTH, crop.bitmap.width)
        assertEquals(CROP_OUTPUT_HEIGHT, crop.bitmap.height)
        val decoded = ImageIO.read(crop.jpeg.inputStream())
        assertEquals(CROP_OUTPUT_WIDTH, decoded.width)
        assertEquals(CROP_OUTPUT_HEIGHT, decoded.height)
    }

    private fun jpeg(width: Int, height: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color(0x2E86C1)
        g.fillRect(0, 0, width, height)
        g.color = Color.WHITE
        g.fillRect(0, 0, width / 4, height / 4) // marks the top-left corner
        g.dispose()
        return ByteArrayOutputStream().also { ImageIO.write(image, "jpg", it) }.toByteArray()
    }

    /** Inserts an EXIF block holding only an orientation tag right after the JPEG's SOI marker. */
    private fun withOrientation(jpeg: ByteArray, orientation: Int): ByteArray {
        val tiff = byteArrayOf(
            0x4D, 0x4D, 0x00, 0x2A, 0x00, 0x00, 0x00, 0x08, // big-endian TIFF, IFD at 8
            0x00, 0x01, // one entry
            0x01, 0x12, 0x00, 0x03, 0x00, 0x00, 0x00, 0x01, 0x00, orientation.toByte(), 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, // no next IFD
        )
        val payload = "Exif".encodeToByteArray() + byteArrayOf(0, 0) + tiff
        val length = payload.size + 2
        val app1 = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), (length shr 8).toByte(), length.toByte()) + payload
        return jpeg.copyOfRange(0, 2) + app1 + jpeg.copyOfRange(2, jpeg.size)
    }
}
