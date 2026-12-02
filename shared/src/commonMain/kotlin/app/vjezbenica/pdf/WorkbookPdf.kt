package app.vjezbenica.pdf

import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.PathCommand
import app.vjezbenica.workbook.Mark
import app.vjezbenica.workbook.Page
import app.vjezbenica.workbook.Rgb

/**
 * Writes the workbook as an A4 PDF entirely in common Kotlin: the same [Page]s the preview shows,
 * vector paths for every word and drawing, and the crop stored once and shown in every photo slot.
 */
object WorkbookPdf {

    private const val TITLE = "My first workbook"

    /**
     * @param cropJpeg the crop as JPEG bytes, or null when the pages have no photo marks.
     * @param title PDF document metadata title (defaults to English).
     */
    fun write(pages: List<Page>, cropJpeg: ByteArray?, title: String = TITLE): ByteArray {
        require(cropJpeg != null || pages.none { page -> page.marks.any { it is Mark.Photo } }) {
            "Pages contain photo marks but no crop JPEG was provided"
        }
        val pdf = PdfWriter()
        val catalog = pdf.reserve()
        val pageTree = pdf.reserve()
        val info = pdf.reserve()
        val image = cropJpeg?.let { ImageObject(pdf.reserve(), it) }

        val opacities = pages.flatMap { page -> page.marks.map { it.opacity } }.filter { it < 1.0 }.distinct()
        val graphicStates = opacities.withIndex().associate { (index, opacity) -> opacity to "GS$index" }
        val resources = buildString {
            append("<< ")
            if (image != null) append("/XObject << /Crop ${image.number} 0 R >> ")
            if (graphicStates.isNotEmpty()) {
                append("/ExtGState << ")
                for ((opacity, name) in graphicStates) {
                    append("/$name << /Type /ExtGState /ca ${pdfNumber(opacity)} /CA ${pdfNumber(opacity)} >> ")
                }
                append(">> ")
            }
            append(">>")
        }

        val pageObjects = pages.map { page ->
            val pageObject = pdf.reserve()
            val content = pdf.reserve()
            val stream = ContentStream(graphicStates).apply { draw(page) }.toByteArray()
            pdf.writeObject(
                pageObject,
                "<< /Type /Page /Parent $pageTree 0 R " +
                    "/MediaBox [0 0 ${pdfNumber(Page.WIDTH)} ${pdfNumber(Page.HEIGHT)}] " +
                    "/Resources $resources /Contents $content 0 R >>",
            )
            pdf.writeStream(content, "/Filter /FlateDecode", Deflate.zlib(stream))
            pageObject
        }

        if (image != null) {
            val jpeg = JpegInfo.read(image.jpeg)
            val colorSpace = when (jpeg.components) {
                1 -> "/DeviceGray"
                4 -> "/DeviceCMYK"
                else -> "/DeviceRGB"
            }
            pdf.writeStream(
                image.number,
                "/Type /XObject /Subtype /Image /Width ${jpeg.width} /Height ${jpeg.height} " +
                    "/ColorSpace $colorSpace /BitsPerComponent 8 /Filter /DCTDecode",
                image.jpeg,
            )
        }

        pdf.writeObject(
            pageTree,
            "<< /Type /Pages /Kids [${pageObjects.joinToString(" ") { "$it 0 R" }}] /Count ${pageObjects.size} >>",
        )
        pdf.writeObject(catalog, "<< /Type /Catalog /Pages $pageTree 0 R >>")
        pdf.writeObject(
            info,
            "<< /Title ${pdfTextString(title)} /Creator ${pdfTextString(TITLE)} /Producer (My first workbook) >>",
        )
        return pdf.finish(catalog, info)
    }

    private class ImageObject(val number: Int, val jpeg: ByteArray)

    private val Mark.opacity: Double
        get() = when (this) {
            is Mark.Fill -> opacity
            is Mark.Stroke -> opacity
            is Mark.Photo -> 1.0
        }
}

/** The drawing operators of one page. */
private class ContentStream(private val graphicStates: Map<Double, String>) {
    private val out = StringBuilder()

    fun draw(page: Page) {
        // Flip to the template's coordinates: origin top-left, y down, units in pt.
        op("1 0 0 -1 0 ${n(Page.HEIGHT)} cm")
        op("0 J 0 j 4 M")
        color(page.background, fill = true)
        op("0 0 ${n(Page.WIDTH)} ${n(Page.HEIGHT)} re f")
        for (mark in page.marks) {
            when (mark) {
                is Mark.Fill -> {
                    op("q")
                    opacity(mark.opacity)
                    color(mark.color, fill = true)
                    path(mark.path)
                    op("f")
                    op("Q")
                }
                is Mark.Stroke -> {
                    op("q")
                    opacity(mark.opacity)
                    color(mark.color, fill = false)
                    op("${n(mark.width)} w")
                    mark.dash?.let { dash -> op("[${dash.joinToString(" ") { n(it) }}] 0 d") }
                    path(mark.path)
                    op("S")
                    op("Q")
                }
                is Mark.Photo -> {
                    val box = mark.box
                    op("q")
                    path(mark.clip)
                    op("W n")
                    // Image space has its first row at the top of the unit square; undo the flip.
                    op("${n(box.width)} 0 0 ${n(-box.height)} ${n(box.left)} ${n(box.bottom)} cm")
                    op("/Crop Do")
                    op("Q")
                }
            }
        }
    }

    private fun opacity(value: Double) {
        if (value < 1.0) op("/${graphicStates.getValue(value)} gs")
    }

    private fun color(rgb: Rgb, fill: Boolean) {
        val components = "${n(rgb.red / 255.0)} ${n(rgb.green / 255.0)} ${n(rgb.blue / 255.0)}"
        op(if (fill) "$components rg" else "$components RG")
    }

    private fun path(path: Path) {
        var x = 0.0
        var y = 0.0
        for (c in path.commands) {
            when (c) {
                is PathCommand.MoveTo -> {
                    op("${n(c.x)} ${n(c.y)} m")
                    x = c.x
                    y = c.y
                }
                is PathCommand.LineTo -> {
                    op("${n(c.x)} ${n(c.y)} l")
                    x = c.x
                    y = c.y
                }
                is PathCommand.QuadTo -> {
                    // PDF has no quadratic curves; this cubic traces the same one exactly.
                    val c1x = x + 2.0 / 3 * (c.x1 - x)
                    val c1y = y + 2.0 / 3 * (c.y1 - y)
                    val c2x = c.x + 2.0 / 3 * (c.x1 - c.x)
                    val c2y = c.y + 2.0 / 3 * (c.y1 - c.y)
                    op("${n(c1x)} ${n(c1y)} ${n(c2x)} ${n(c2y)} ${n(c.x)} ${n(c.y)} c")
                    x = c.x
                    y = c.y
                }
                is PathCommand.CubicTo -> {
                    op("${n(c.x1)} ${n(c.y1)} ${n(c.x2)} ${n(c.y2)} ${n(c.x)} ${n(c.y)} c")
                    x = c.x
                    y = c.y
                }
                PathCommand.Close -> op("h")
            }
        }
    }

    private fun n(value: Double) = pdfNumber(value)

    private fun op(text: String) {
        out.append(text).append('\n')
    }

    fun toByteArray(): ByteArray = out.toString().encodeToByteArray()
}
