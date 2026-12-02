package app.vjezbenica.workbook

import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.Rect

/** An sRGB colour. */
data class Rgb(val red: Int, val green: Int, val blue: Int) {
    companion object {
        fun hex(rgb: Int): Rgb = Rgb((rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF)
    }
}

/**
 * Something drawn on a page, in pt with the origin at the top-left corner. Every renderer (the
 * Compose preview and the PDF writer) draws exactly these marks, in order, with butt caps,
 * miter joins and a miter limit of 4.
 */
sealed interface Mark {

    /** [path] filled with the non-zero winding rule. */
    data class Fill(val path: Path, val color: Rgb, val opacity: Double = 1.0) : Mark

    /** [path] outlined, with an optional on/off [dash] pattern starting at the path's start. */
    data class Stroke(
        val path: Path,
        val color: Rgb,
        val width: Double,
        val dash: List<Double>? = null,
        val opacity: Double = 1.0,
    ) : Mark

    /** The crop, stretched over [box] and clipped to [clip]: a photo slot. */
    data class Photo(val clip: Path, val box: Rect) : Mark
}

/** One A4 page of the workbook, ready to draw. */
class Page(val number: Int, val background: Rgb, val marks: List<Mark>) {
    companion object {
        /** Exact A4 in pt. */
        const val WIDTH = 595.28
        const val HEIGHT = 841.89
    }
}
