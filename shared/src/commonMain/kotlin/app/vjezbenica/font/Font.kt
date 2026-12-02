package app.vjezbenica.font

import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.PathBuilder

/**
 * A TrueType font read straight from its file, in common code, so every platform turns text into
 * the same outlines. No word in the workbook is ever set as text: each one becomes a [Path],
 * which keeps the PDF free of font embedding and the preview identical to print.
 *
 * Reads `cmap` (formats 4 and 12), `hmtx`, `loca`/`glyf` (simple and composite glyphs) and
 * pair kerning from `GPOS`, which is all Titan One and Arimo need.
 */
class Font private constructor(private val data: ByteReader, private val tables: Map<String, Int>) {

    val unitsPerEm: Int = data.u16(table("head") + 18)
    private val indexToLocFormat = data.i16(table("head") + 50)
    private val glyphCount = data.u16(table("maxp") + 4)
    private val advances: IntArray = readAdvances()
    private val characterMap: Map<Int, Int> = CharacterMap.read(data, table("cmap"))
    private val kerning: PairKerning? = tables["GPOS"]?.let { PairKerning.read(data, it) }

    private fun table(tag: String): Int = tables[tag] ?: throw FontFormatException("Missing table $tag")

    private fun readAdvances(): IntArray {
        val metricsCount = data.u16(table("hhea") + 34)
        val hmtx = table("hmtx")
        var last = 0
        return IntArray(glyphCount) { gid ->
            if (gid < metricsCount) last = data.u16(hmtx + 4 * gid)
            last
        }
    }

    fun glyphIndex(codePoint: Int): Int = characterMap[codePoint] ?: 0

    /** Width of [text] at [size] pt, kerning included. */
    fun advance(text: String, size: Double): Double {
        val glyphs = glyphsOf(text)
        var units = 0
        glyphs.forEachIndexed { i, gid ->
            if (gid in advances.indices) units += advances[gid]
            if (i > 0) units += kerningUnits(glyphs[i - 1], gid)
        }
        return units * size / unitsPerEm
    }

    /** The outline of [text] with its baseline starting at ([x], [y]), y growing downwards. */
    fun path(text: String, x: Double, y: Double, size: Double): Path {
        val scale = size / unitsPerEm
        val glyphs = glyphsOf(text)
        val builder = PathBuilder()
        var pen = 0
        glyphs.forEachIndexed { i, gid ->
            if (i > 0) pen += kerningUnits(glyphs[i - 1], gid)
            val originX = x + pen * scale
            for (contour in readGlyph(gid, depth = 0)) {
                contour.appendTo(builder) { gx, gy -> originX + gx * scale to y - gy * scale }
            }
            if (gid in advances.indices) pen += advances[gid]
        }
        return builder.build()
    }

    fun pathCentred(text: String, cx: Double, y: Double, size: Double): Path =
        path(text, cx - advance(text, size) / 2, y, size)

    private fun kerningUnits(left: Int, right: Int): Int = kerning?.value(left, right) ?: 0

    private fun glyphsOf(text: String): IntArray {
        val codePoints = text.codePointArray()
        return IntArray(codePoints.size) { glyphIndex(codePoints[it]) }
    }

    private fun glyphOffset(gid: Int): Pair<Int, Int> {
        val loca = table("loca")
        val (start, end) = if (indexToLocFormat == 0) {
            data.u16(loca + 2 * gid) * 2 to data.u16(loca + 2 * gid + 2) * 2
        } else {
            data.u32(loca + 4 * gid).toInt() to data.u32(loca + 4 * gid + 4).toInt()
        }
        return table("glyf") + start to end - start
    }

    private fun readGlyph(gid: Int, depth: Int): List<Contour> {
        if (gid !in 0 until glyphCount || depth > MAX_COMPOSITE_DEPTH) return emptyList()
        val (offset, length) = glyphOffset(gid)
        if (length == 0) return emptyList()
        val contourCount = data.i16(offset)
        return if (contourCount >= 0) readSimpleGlyph(offset, contourCount) else readCompositeGlyph(offset, depth)
    }

    private fun readSimpleGlyph(offset: Int, contourCount: Int): List<Contour> {
        var p = offset + 10
        val endPoints = IntArray(contourCount) { data.u16(p + 2 * it) }
        p += 2 * contourCount
        val pointCount = if (contourCount == 0) 0 else endPoints.last() + 1
        p += 2 + data.u16(p) // skip the hinting instructions

        val flags = IntArray(pointCount)
        var i = 0
        while (i < pointCount) {
            val flag = data.u8(p++)
            flags[i++] = flag
            if (flag and REPEAT != 0) {
                repeat(data.u8(p++)) { flags[i++] = flag }
            }
        }

        fun readCoordinates(shortBit: Int, sameOrPositiveBit: Int): IntArray {
            var value = 0
            return IntArray(pointCount) { n ->
                val flag = flags[n]
                value += when {
                    flag and shortBit != 0 -> {
                        val delta = data.u8(p++)
                        if (flag and sameOrPositiveBit != 0) delta else -delta
                    }
                    flag and sameOrPositiveBit != 0 -> 0
                    else -> data.i16(p).also { p += 2 }
                }
                value
            }
        }
        val xs = readCoordinates(X_SHORT, X_SAME_OR_POSITIVE)
        val ys = readCoordinates(Y_SHORT, Y_SAME_OR_POSITIVE)

        var first = 0
        return endPoints.map { last ->
            val points = (first..last).map { n ->
                GlyphPoint(
                    xs[n].toDouble(),
                    ys[n].toDouble(),
                    flags[n] and ON_CURVE != 0,
                )
            }
            first = last + 1
            Contour(points)
        }
    }

    private fun readCompositeGlyph(offset: Int, depth: Int): List<Contour> {
        val result = mutableListOf<Contour>()
        var p = offset + 10
        do {
            val flags = data.u16(p)
            val component = data.u16(p + 2)
            p += 4
            val dx: Double
            val dy: Double
            if (flags and ARG_1_AND_2_ARE_WORDS != 0) {
                dx = data.i16(p).toDouble()
                dy = data.i16(p + 2).toDouble()
                p += 4
            } else {
                dx = data.i8(p).toDouble()
                dy = data.i8(p + 1).toDouble()
                p += 2
            }
            var a = 1.0
            var b = 0.0
            var c = 0.0
            var d = 1.0
            when {
                flags and WE_HAVE_A_SCALE != 0 -> {
                    a = data.f2dot14(p)
                    d = a
                    p += 2
                }
                flags and WE_HAVE_AN_X_AND_Y_SCALE != 0 -> {
                    a = data.f2dot14(p)
                    d = data.f2dot14(p + 2)
                    p += 4
                }
                flags and WE_HAVE_A_TWO_BY_TWO != 0 -> {
                    a = data.f2dot14(p)
                    b = data.f2dot14(p + 2)
                    c = data.f2dot14(p + 4)
                    d = data.f2dot14(p + 6)
                    p += 8
                }
            }
            // Point-matched placement (ARGS_ARE_XY_VALUES unset) is not used by these fonts.
            val offsetX = if (flags and ARGS_ARE_XY_VALUES != 0) dx else 0.0
            val offsetY = if (flags and ARGS_ARE_XY_VALUES != 0) dy else 0.0
            for (contour in readGlyph(component, depth + 1)) {
                result += Contour(
                    contour.points.map { pt ->
                        GlyphPoint(a * pt.x + c * pt.y + offsetX, b * pt.x + d * pt.y + offsetY, pt.onCurve)
                    },
                )
            }
        } while (flags and MORE_COMPONENTS != 0)
        return result
    }

    companion object {
        private const val MAX_COMPOSITE_DEPTH = 8

        private const val ON_CURVE = 0x01
        private const val X_SHORT = 0x02
        private const val Y_SHORT = 0x04
        private const val REPEAT = 0x08
        private const val X_SAME_OR_POSITIVE = 0x10
        private const val Y_SAME_OR_POSITIVE = 0x20

        private const val ARG_1_AND_2_ARE_WORDS = 0x0001
        private const val ARGS_ARE_XY_VALUES = 0x0002
        private const val WE_HAVE_A_SCALE = 0x0008
        private const val MORE_COMPONENTS = 0x0020
        private const val WE_HAVE_AN_X_AND_Y_SCALE = 0x0040
        private const val WE_HAVE_A_TWO_BY_TWO = 0x0080

        fun parse(bytes: ByteArray): Font {
            val data = ByteReader(bytes)
            if (data.size < 12) throw FontFormatException("Too short to be a font")
            val version = data.u32(0)
            if (version != 0x00010000L && version != 0x74727565L) {
                throw FontFormatException("Not a TrueType font")
            }
            val count = data.u16(4)
            val tables = (0 until count).associate { i ->
                val record = 12 + 16 * i
                data.tag(record) to data.u32(record + 8).toInt()
            }
            return Font(data, tables)
        }
    }
}

class FontFormatException(message: String) : Exception(message)

private class GlyphPoint(val x: Double, val y: Double, val onCurve: Boolean)

/** One closed contour of quadratic B-splines, the way TrueType stores outlines. */
private class Contour(val points: List<GlyphPoint>) {

    /**
     * Turns implied on-curve points (the midpoint between two off-curve points) into explicit
     * quadratic segments, starting from an on-curve point.
     */
    fun appendTo(builder: PathBuilder, map: (Double, Double) -> Pair<Double, Double>) {
        if (points.isEmpty()) return
        val first = points.first()
        val last = points.last()
        val start: GlyphPoint
        val sequence: List<GlyphPoint>
        when {
            first.onCurve -> {
                start = first
                sequence = points.drop(1) + first
            }
            last.onCurve -> {
                start = last
                sequence = points
            }
            else -> {
                start = GlyphPoint((first.x + last.x) / 2, (first.y + last.y) / 2, true)
                sequence = points + start
            }
        }
        val (sx, sy) = map(start.x, start.y)
        builder.moveTo(sx, sy)
        var control: GlyphPoint? = null
        for (point in sequence) {
            val pending = control
            if (point.onCurve) {
                val (x, y) = map(point.x, point.y)
                if (pending == null) {
                    if (point !== sequence.last() || x != sx || y != sy) builder.lineTo(x, y)
                } else {
                    val (cx, cy) = map(pending.x, pending.y)
                    builder.quadTo(cx, cy, x, y)
                }
                control = null
            } else {
                if (pending != null) {
                    val (cx, cy) = map(pending.x, pending.y)
                    val (mx, my) = map((pending.x + point.x) / 2, (pending.y + point.y) / 2)
                    builder.quadTo(cx, cy, mx, my)
                }
                control = point
            }
        }
        builder.close()
    }
}

/** The code points of a string, surrogate pairs joined. */
internal fun String.codePointArray(): IntArray {
    val result = ArrayList<Int>(length)
    var i = 0
    while (i < length) {
        val c = this[i]
        if (c.isHighSurrogate() && i + 1 < length && this[i + 1].isLowSurrogate()) {
            result += ((c.code - 0xD800) shl 10) + (this[i + 1].code - 0xDC00) + 0x10000
            i += 2
        } else {
            result += c.code
            i++
        }
    }
    return result.toIntArray()
}
