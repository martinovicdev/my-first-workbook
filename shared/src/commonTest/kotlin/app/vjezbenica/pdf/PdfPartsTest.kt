package app.vjezbenica.pdf

import app.vjezbenica.geometry.PathCommand
import app.vjezbenica.geometry.parseSvgPath
import app.vjezbenica.photo.ImageHeader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PdfPartsTest {

    @Test
    fun numbersAreShortAndPlain() {
        assertEquals("0", pdfNumber(0.0))
        assertEquals("0", pdfNumber(-0.0001))
        assertEquals("595.28", pdfNumber(595.28))
        assertEquals("-12.5", pdfNumber(-12.5))
        assertEquals("1000000", pdfNumber(1e6))
        assertEquals("0.333", pdfNumber(1.0 / 3))
    }

    @Test
    fun adlerMatchesTheReferenceValue() {
        // RFC 1950's checksum of "Wikipedia", a commonly quoted test vector.
        assertEquals(0x11E60398, Deflate.adler32("Wikipedia".encodeToByteArray()))
    }

    @Test
    fun repetitiveInputShrinks() {
        val text = "10.5 20.25 l\n".repeat(2000).encodeToByteArray()
        val packed = Deflate.zlib(text)
        assertTrue(packed.size < text.size / 20, "packed to ${packed.size} of ${text.size}")
    }

    @Test
    fun svgPathReadsAllCommands() {
        val path = parseSvgPath("M10 60 L14 44 Q16 40 22 40 H30 V50 C1 2 3 4 5 6 Z")
        assertEquals(
            listOf(
                PathCommand.MoveTo(10.0, 60.0),
                PathCommand.LineTo(14.0, 44.0),
                PathCommand.QuadTo(16.0, 40.0, 22.0, 40.0),
                PathCommand.LineTo(30.0, 40.0),
                PathCommand.LineTo(30.0, 50.0),
                PathCommand.CubicTo(1.0, 2.0, 3.0, 4.0, 5.0, 6.0),
                PathCommand.Close,
            ),
            path.commands,
        )
    }

    @Test
    fun heicIsRecognisedByBrand() {
        fun ftyp(vararg brands: String): ByteArray {
            val body = brands.joinToString("") { it }.let { it.take(4) + "\u0000\u0000\u0000\u0000" + it.drop(4) }
            val size = 8 + body.length
            return byteArrayOf(0, 0, 0, size.toByte()) + "ftyp$body".encodeToByteArray()
        }
        assertTrue(ImageHeader.isHeic(ftyp("heic", "mif1", "heic")))
        assertFalse(ImageHeader.isHeic(ftyp("avif", "mif1", "miaf")))
        assertFalse(ImageHeader.isHeic(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0, 0)))
    }

    @Test
    fun malformedJpegSegmentLengthIsRejected() {
        val bad = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), // SOI
            0xFF.toByte(), 0xE0.toByte(), 0x00, 0x00, // length 0 (< 2)
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        )
        assertFailsWith<IllegalArgumentException> { JpegInfo.read(bad) }
    }
}
