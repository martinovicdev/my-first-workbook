package app.vjezbenica.pdf

import app.vjezbenica.TestFonts
import app.vjezbenica.workbook.AgeGroup
import app.vjezbenica.workbook.Mark
import app.vjezbenica.workbook.WorkbookInput
import app.vjezbenica.workbook.WorkbookLanguage
import app.vjezbenica.workbook.WorkbookTheme
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Inflater
import javax.imageio.ImageIO
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class WorkbookPdfTest {

    @Test
    fun deflateRoundTripsThroughZlib() {
        val random = Random(7)
        val samples = listOf(
            ByteArray(0),
            "a".encodeToByteArray(),
            "abcabcabcabcabcabc".repeat(500).encodeToByteArray(),
            ByteArray(100_000) { random.nextInt(4).toByte() },
            ByteArray(70_000) { random.nextInt().toByte() },
        )
        for (input in samples) {
            val inflater = Inflater()
            inflater.setInput(Deflate.zlib(input))
            val out = ByteArray(input.size + 16)
            val n = inflater.inflate(out)
            assertTrue(inflater.finished(), "stream ended for ${input.size} bytes")
            assertContentEquals(input, out.copyOf(n))
        }
    }

    @Test
    fun everyAgeGroupHasEightA4PagesAndValidXref() {
        val minPhotoSlots = mapOf(
            AgeGroup.AGES_2_TO_3 to 7,
            AgeGroup.AGES_3_TO_4 to 10,
            AgeGroup.AGES_5_TO_6 to 8,
        )
        val themes = mapOf(
            AgeGroup.AGES_2_TO_3 to WorkbookTheme.TERRACOTTA,
            AgeGroup.AGES_3_TO_4 to WorkbookTheme.OCEAN,
            AgeGroup.AGES_5_TO_6 to WorkbookTheme.FOREST,
        )
        for (language in WorkbookLanguage.entries) {
            for (ageGroup in AgeGroup.entries) {
                val theme = if (language == WorkbookLanguage.ENGLISH) {
                    WorkbookTheme.TERRACOTTA
                } else {
                    themes.getValue(ageGroup)
                }
                val pages = ageGroup.template.pages(
                    WorkbookInput(
                        fonts = TestFonts.workbook,
                        name = "LJUBICA",
                        namePlaceholder = false,
                        hasPhoto = true,
                        language = language,
                        theme = theme,
                    ),
                )
                assertEquals(8, pages.size, "$ageGroup/$language")
                assertEquals((1..8).toList(), pages.map { it.number }, "$ageGroup/$language")
                val photos = pages.sumOf { page -> page.marks.count { it is Mark.Photo } }
                assertTrue(photos >= minPhotoSlots.getValue(ageGroup), "$ageGroup/$language had $photos photo slots")

                val pdf = WorkbookPdf.write(pages, sampleJpeg(), title = language.documentTitle)
                val text = pdf.decodeToString()
                assertTrue(text.startsWith("%PDF-1.4"))
                assertTrue(text.contains("/Title ${pdfTextString(language.documentTitle)}"))
                assertEquals(8, Regex("/Type /Page ").findAll(text).count())
                assertEquals(1, Regex("/Subtype /Image").findAll(text).count(), "the crop is stored once")
                assertTrue(text.contains("/MediaBox [0 0 595.28 841.89]"))
                verifyXrefOffsets(pdf)

                // Kept for a look in a PDF viewer: shared/build/test-output/workbook-2-3.pdf, etc.
                val suffix = if (language == WorkbookLanguage.ENGLISH) "" else "-${language.code}"
                val fileName = "workbook-${ageGroup.label.replace('–', '-')}$suffix.pdf"
                File("build/test-output").apply { mkdirs() }.resolve(fileName).writeBytes(pdf)
            }
        }
    }

    @Test
    fun themesChangeCoverBackgroundColor() {
        val covers = WorkbookTheme.entries.map { theme ->
            AgeGroup.AGES_2_TO_3.template.pages(
                WorkbookInput(TestFonts.workbook, "ANA", namePlaceholder = false, hasPhoto = false, theme = theme),
            ).first().background
        }
        assertEquals(WorkbookTheme.entries.size, covers.distinct().size)
    }

    @Test
    fun photoPagesWithoutJpegAreRejected() {
        val pages = AgeGroup.AGES_2_TO_3.template.pages(
            WorkbookInput(TestFonts.workbook, "ANA", namePlaceholder = false, hasPhoto = true),
        )
        assertFailsWith<IllegalArgumentException> { WorkbookPdf.write(pages, cropJpeg = null) }
    }

    @Test
    fun puzzleSeedChangesMazeAndSums() {
        val first = AgeGroup.AGES_5_TO_6.template.pages(
            WorkbookInput(TestFonts.workbook, "ŁUKASZ", namePlaceholder = false, hasPhoto = false, puzzleSeed = 0),
        )
        val second = AgeGroup.AGES_5_TO_6.template.pages(
            WorkbookInput(TestFonts.workbook, "ŁUKASZ", namePlaceholder = false, hasPhoto = false, puzzleSeed = 1),
        )
        assertNotEquals(first[5].marks, second[5].marks, "sums page should change on shuffle")
        assertNotEquals(first[6].marks, second[6].marks, "maze page should change on shuffle")
    }

    @Test
    fun everythingStaysInsideTheMargins() {
        val names = listOf(
            "ANA-MARIJA KATARINA LJUBA",
            "LJUBICA",
            "DŽENANA",
            "ŁUKASZ",
            "BENJAMIN",
            "WWWWWWWWWWWWWWWWWWWWWWWWW",
            "O",
        )
        for (language in WorkbookLanguage.entries) {
            for (ageGroup in AgeGroup.entries) {
                for (name in names) {
                    val input = WorkbookInput(
                        fonts = TestFonts.workbook,
                        name = name,
                        namePlaceholder = false,
                        hasPhoto = false,
                        language = language,
                    )
                    for (page in ageGroup.template.pages(input)) {
                        for (mark in page.marks) {
                            val bounds = when (mark) {
                                is Mark.Fill -> mark.path.bounds()
                                is Mark.Stroke -> mark.path.bounds()
                                is Mark.Photo -> mark.box
                            } ?: continue
                            val where = "$ageGroup/$language, $name, page ${page.number}: $bounds"
                            assertTrue(bounds.left >= 34 - 3 && bounds.right <= 595.28 - 34 + 3, where)
                            assertTrue(bounds.top >= 20 && bounds.bottom <= 841.89 - 20, where)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun longNamesAreReportedAsSmall() {
        for (language in WorkbookLanguage.entries) {
            for (ageGroup in AgeGroup.entries) {
                val template = ageGroup.template
                assertTrue(template.smallestNameShare(TestFonts.workbook, "ANA-MARIJA KATARINA LJUBA", language) < 0.6)
                assertEquals(1.0, template.smallestNameShare(TestFonts.workbook, "ANA", language))
            }
        }
    }

    /** Verifies startxref points to xref and every object offset points to `<n> 0 obj\n`. */
    private fun verifyXrefOffsets(pdf: ByteArray) {
        val ascii = pdf.map { (it.toInt() and 0xFF).toChar() }.joinToString("")
        val startXrefMatch = Regex("startxref\\n(\\d+)\\n%%EOF\\n$").find(ascii)
        assertTrue(startXrefMatch != null, "missing startxref/EOF")
        val xrefOffset = startXrefMatch.groupValues[1].toInt()
        assertTrue(ascii.startsWith("xref\n", xrefOffset), "startxref does not point to xref")
        val xrefLines = ascii.substring(xrefOffset).lines()
        val count = xrefLines[1].split(" ")[1].toInt()
        assertTrue(count > 1)
        for (objNum in 1 until count) {
            val offset = xrefLines[2 + objNum].substring(0, 10).toInt()
            assertTrue(
                ascii.startsWith("$objNum 0 obj\n", offset),
                "xref entry $objNum at $offset does not start with '$objNum 0 obj'",
            )
        }
    }

    private fun sampleJpeg(): ByteArray {
        val image = BufferedImage(110, 133, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until 133) for (x in 0 until 110) image.setRGB(x, y, (x * 2 shl 16) or (y shl 8) or 0x80)
        return ByteArrayOutputStream().also { ImageIO.write(image, "jpg", it) }.toByteArray()
    }
}
