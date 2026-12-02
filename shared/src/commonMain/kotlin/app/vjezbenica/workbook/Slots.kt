package app.vjezbenica.workbook

import app.vjezbenica.font.Font
import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.Point
import app.vjezbenica.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Geometry shared by every page: name-slot frames and the egg-shaped photo slot.
// All numbers are pt on exact A4, origin top-left.

/** The two typefaces of the template, both SIL OFL 1.1. */
class WorkbookFonts(val titan: Font, val arimo: Font)

internal const val CX = Page.WIDTH / 2

/** Nothing comes closer than 34 pt to the left or right edge. */
internal const val MARGIN = 34.0
internal const val CONTENT_WIDTH = Page.WIDTH - 2 * MARGIN

/** Fixed x positions were laid out on a page 594.96 pt wide; they shift by half the difference. */
internal const val DX = (Page.WIDTH - 594.96) / 2

internal object Palette {
    val dark = Rgb.hex(0x2C2C2A)
    val white = Rgb.hex(0xFFFFFF)
    val red = Rgb.hex(0xE24B4A)
    val leaf = Rgb.hex(0x97C459)
    val star = Rgb.hex(0xEF9F27)
    val blue = Rgb.hex(0x4A8FD8)
    val yellow = Rgb.hex(0xF6C944)
    val emptyPhoto = Rgb.hex(0xE9E3D8)
}

// ---------- name slot ----------

/** Space between the name and the frame on each side. */
internal const val SLOT_PADDING = 36.975
private const val FRAME_WIDTH = 5.25
private const val FRAME_RADIUS = 23.805
private const val DASH = 10.5

/** A name at the size it prints in one particular slot. */
data class FittedName(val text: String, val size: Double)

internal fun slotHeight(size: Double): Double = 1.145 * size + 18.4

internal fun Font.slotWidth(name: FittedName): Double = advance(name.text, name.size) + 2 * SLOT_PADDING

/** One line, never wrapped: full size if it fits in [maxBoxWidth], otherwise shrunk to fit. */
internal fun Font.fitName(text: String, fullSize: Double, maxBoxWidth: Double): FittedName {
    val available = maxBoxWidth - 2 * SLOT_PADDING
    val width = advance(text, fullSize)
    return FittedName(text, if (width <= available) fullSize else fullSize * available / width)
}

internal class Frame(val path: Path, val dash: List<Double>, val width: Double)

/**
 * The dashed frame of a name slot: a rounded rectangle drawn inside the box, with one even dash
 * pattern fitted to its perimeter so the dashes close cleanly where they meet.
 */
internal fun frame(x: Double, y: Double, w: Double, h: Double): Frame {
    val inset = FRAME_WIDTH / 2
    val innerW = w - FRAME_WIDTH
    val innerH = h - FRAME_WIDTH
    val r = min(FRAME_RADIUS - inset, min(innerW / 2, innerH / 2))
    val path = Path.roundRect(x + inset, y + inset, innerW, innerH, r)
    val perimeter = 2 * (innerW - 2 * r) + 2 * (innerH - 2 * r) + 2 * PI * r
    fun gap(n: Int) = (perimeter - n * DASH) / n
    val n0 = max(1, floor(perimeter / (DASH + FRAME_WIDTH)).toInt())
    val n = if (abs(gap(n0) - FRAME_WIDTH) <= abs(gap(n0 + 1) - FRAME_WIDTH)) n0 else n0 + 1
    return Frame(path, listOf(DASH, gap(n)), FRAME_WIDTH)
}

// ---------- photo slot ----------

/** Width of the egg as a share of its height. */
const val EGG_RATIO = 0.8275

/**
 * The egg: inside when (x / (0.82 (1 − 0.13 y)))² + y² ≤ 1, y from −1 (top) to 1 (chin).
 * Returned as a polygon whose bounding box is centred on ([cx], [cy]) with height [h].
 */
fun eggPath(cx: Double, cy: Double, h: Double, steps: Int = 180): Path {
    val unit = (0 until steps).map { k ->
        val t = 2 * PI * k / steps
        val y = -cos(t)
        Point(0.82 * (1 - 0.13 * y) * sin(t), y)
    }
    val midX = (unit.maxOf { it.x } + unit.minOf { it.x }) / 2
    val s = h / 2
    return Path.polygon(unit.map { Point(cx + (it.x - midX) * s, cy + it.y * s) })
}

/** The egg's bounding box for a given height: 0.8275 × h wide. */
internal fun eggBox(cx: Double, cy: Double, h: Double): Rect {
    val w = h * EGG_RATIO
    return Rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
}
