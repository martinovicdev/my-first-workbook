package app.vjezbenica.workbook

import app.vjezbenica.font.Font
import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.Transform
import app.vjezbenica.geometry.parseSvgPath

// The drawing vocabulary every template is written in: titles, instructions, name slots,
// photo slots and line drawings. All sizes are pt on A4, origin top-left.

/** Size of page titles. */
internal const val TITLE = 59.5125

/** Size of body text and of names in a row of words. */
internal const val BODY = 47.61

/** Size of instructions and other small lines. */
internal const val SMALL = 43.6425

/** Baseline of the title at the top of a page. */
internal const val TITLE_Y = 106.5

/** Baseline of the instruction at the bottom of a page. */
internal const val INSTRUCTION_Y = 792.0

/** Opacity of the name and the letter while no name is typed yet. */
internal const val PLACEHOLDER_OPACITY = 0.3

/** Dotted lines for the child to trace: short dashes with room between them. */
internal val TRACE_DASH = listOf(9.0, 7.0)

/** Builds one page: [block] adds the marks, in drawing order. */
internal fun page(number: Int, background: Rgb, input: WorkbookInput, block: PageBuilder.() -> Unit): Page =
    Page(number, background, PageBuilder(input).apply(block).marks)

internal class PageBuilder(val input: WorkbookInput) {
    val marks = mutableListOf<Mark>()
    val titan = input.fonts.titan
    val arimo = input.fonts.arimo
    val copy: WorkbookCopy = input.language.copy()
    val theme: WorkbookTheme = input.theme

    /** Opacity for anything that shows the name: faint while it is only a placeholder. */
    val nameOpacity: Double get() = if (input.namePlaceholder) PLACEHOLDER_OPACITY else 1.0

    fun fill(path: Path, color: Rgb, opacity: Double = 1.0) {
        marks += Mark.Fill(path, color, opacity)
    }

    fun stroke(
        path: Path,
        width: Double,
        color: Rgb = Palette.dark,
        opacity: Double = 1.0,
        dash: List<Double>? = null,
    ) {
        marks += Mark.Stroke(path, color, width, dash, opacity)
    }

    /** White inside, dark outline: a shape for the child to colour in. */
    fun outline(path: Path, width: Double) {
        fill(path, Palette.white)
        stroke(path, width)
    }

    fun title(text: String, y: Double = TITLE_Y, size: Double = TITLE) =
        fill(titan.pathCentred(text, CX, y, titan.sizeToFit(text, size)), Palette.dark)

    fun line(text: String, y: Double, size: Double = SMALL) =
        fill(arimo.pathCentred(text, CX, y, arimo.sizeToFit(text, size)), Palette.dark)

    /** Fixed text keeps its size unless it would cross the margins; then it shrinks to fit. */
    private fun Font.sizeToFit(text: String, size: Double): Double {
        val width = advance(text, size)
        return if (width <= CONTENT_WIDTH) size else size * CONTENT_WIDTH / width
    }

    /** Top and bottom of [text]'s ink in Titan One at [size], relative to its baseline. */
    fun inkBox(text: String, size: Double): InkBox {
        val bounds = titan.path(text, 0.0, 0.0, size).bounds() ?: return InkBox(0.0, 0.0)
        return InkBox(bounds.top, bounds.bottom)
    }

    /** An egg-shaped photo slot of height [h], centred on ([cx], [cy]); empty until there is a photo. */
    fun photoSlot(cx: Double, cy: Double, h: Double) {
        val egg = eggPath(cx, cy, h)
        marks += if (input.hasPhoto) Mark.Photo(egg, eggBox(cx, cy, h)) else Mark.Fill(egg, Palette.emptyPhoto)
    }

    /** A name slot whose box has its top-left corner at ([x], [y]). */
    fun nameSlot(fitted: FittedName, x: Double, y: Double) {
        val w = titan.slotWidth(fitted)
        val h = slotHeight(fitted.size)
        val frame = frame(x, y, w, h)
        marks += Mark.Stroke(frame.path, theme.frameColor, frame.width, frame.dash)
        val text = titan.pathCentred(fitted.text, x + w / 2, y + 9.2 + 0.97 * fitted.size, fitted.size)
        fill(text, theme.nameColor, nameOpacity)
    }

    /** A line drawing in its own units, placed with [transform]; stroke widths scale with it. */
    fun drawing(transform: Transform, block: DrawingBuilder.() -> Unit) {
        DrawingBuilder(transform, this).block()
    }
}

/** Draws in a drawing's own units; see [PageBuilder.drawing]. */
internal class DrawingBuilder(private val transform: Transform, private val page: PageBuilder) {
    fun fill(d: String, color: Rgb) = fill(parseSvgPath(d), color)

    fun fill(path: Path, color: Rgb) = page.fill(path.transformed(transform), color)

    fun stroke(d: String, width: Double) = stroke(parseSvgPath(d), width)

    fun stroke(path: Path, width: Double) = page.stroke(path.transformed(transform), width * transform.scale)

    /** White inside, dark outline: a shape for the child to colour in. */
    fun fillAndStroke(d: String, width: Double) = fillAndStroke(parseSvgPath(d), width)

    fun fillAndStroke(path: Path, width: Double) = page.outline(path.transformed(transform), width * transform.scale)
}

internal class InkBox(val top: Double, val bottom: Double)
