package app.vjezbenica.workbook

import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.Point
import app.vjezbenica.geometry.Transform
import kotlin.math.floor
import kotlin.math.min

/**
 * Ages 3–4: first pre-writing practice (tracing lines and the child's letter), shapes, counting to
 * three, and big and small. The child's photo is in the house window and at the start of every line.
 */
object AgesThreeToFour : Template {

    override fun pages(input: WorkbookInput): List<Page> = listOf(
        coverPage(1, input, "3–4"),
        aboutMePage(2, input, younger = 3, older = 4),
        traceLinesPage(input),
        traceLetterPage(input),
        shapesPage(input),
        countPage(input),
        bigAndSmallPage(input),
        wellDonePage(8, input),
    )

    private const val OUTLINE = 5.25
    private const val TRACE_WIDTH = 5.0

    // ---------- 3: trace the lines ----------

    private val traceRows = listOf(255.0, 445.0, 635.0)
    private const val LINE_START = 165.0
    private const val LINE_END = 420.0
    private const val TARGET_X = 490.0
    private const val WAVE = 30.0

    /** From the child's photo along a dotted line to something nice: straight, wavy, zigzag. */
    private fun traceLinesPage(input: WorkbookInput) = page(3, Palette.white, input) {
        title(copy.traceLinesTitle)
        val (straight, wavy, zigzag) = traceRows
        val lines = listOf(
            Path.build {
                moveTo(LINE_START, straight)
                lineTo(LINE_END, straight)
            },
            wave(wavy),
            zigzag(zigzag),
        )
        for ((y, line) in traceRows.zip(lines)) {
            photoSlot(95.0, y, 120.0)
            fill(Path.circle(LINE_START, y, 7.0), Palette.dark)
            stroke(line, TRACE_WIDTH, dash = TRACE_DASH)
        }
        drawing(Transform(TARGET_X - 50 * 1.25, straight - 52 * 1.25, 1.25)) { apple() }
        drawing(Transform(TARGET_X - 50 * 1.6, wavy - 48 * 1.6, 1.6)) { cat() }
        drawing(Transform(TARGET_X - 10 * 6, zigzag - 10 * 6, 6.0)) { fillAndStroke(STAR, width = 0.6) }
        line(copy.startAtDot, INSTRUCTION_Y)
    }

    /** Four half waves between the line's ends, [WAVE] pt up and down. */
    private fun wave(y: Double) = Path.build {
        val halves = 4
        val step = (LINE_END - LINE_START) / halves
        moveTo(LINE_START, y)
        for (i in 0 until halves) {
            val x = LINE_START + i * step
            val peak = if (i % 2 == 0) -2 * WAVE else 2 * WAVE
            quadTo(x + step / 2, y + peak, x + step, y)
        }
    }

    /** Five straight strokes between the line's ends, [WAVE] pt up and down. */
    private fun zigzag(y: Double) = Path.build {
        val strokes = 5
        val step = (LINE_END - LINE_START) / strokes
        moveTo(LINE_START, y)
        for (i in 1..strokes) lineTo(LINE_START + i * step, if (i % 2 == 1) y - WAVE else y + WAVE)
    }

    // ---------- 4: trace my letter ----------

    private const val LETTER_TOP = 150.0
    private const val LETTER_INK = 260.0
    private const val LETTER_ROW_TOP = 440.0
    private const val SMALL_LETTER_INK = 80.0
    private const val SMALL_LETTER_GAP = 30.0
    private const val DIGRAPH_TRACKING = 0.1
    private val smallTraceDash = listOf(5.0, 4.5)

    /** The child's first letter, big and dotted, then "L is for NAME" and a row of small ones. */
    private fun traceLetterPage(input: WorkbookInput) = page(4, Palette.white, input) {
        val letter = firstLetter(input.name, input.language)
        title(copy.traceLetterTitle)

        val size = letterSize(letter, LETTER_INK, CONTENT_WIDTH - 20)
        val ink = inkBox(letter, size)
        val big = spacedLetterPath(letter, CX - spacedLetterWidth(letter, size) / 2, LETTER_TOP - ink.top, size)
        stroke(big, TRACE_WIDTH, opacity = nameOpacity, dash = TRACE_DASH)

        val rowBottom = letterIsForRow(letter, LETTER_ROW_TOP)

        val smallSize = letterSize(letter, SMALL_LETTER_INK, CONTENT_WIDTH)
        val advance = spacedLetterWidth(letter, smallSize)
        val count = min(4, floor((CONTENT_WIDTH + SMALL_LETTER_GAP) / (advance + SMALL_LETTER_GAP)).toInt())
        val rowWidth = count * advance + (count - 1) * SMALL_LETTER_GAP
        val base = rowBottom + 35 - inkBox(letter, smallSize).top
        for (i in 0 until count) {
            val x = CX - rowWidth / 2 + i * (advance + SMALL_LETTER_GAP)
            stroke(spacedLetterPath(letter, x, base, smallSize), 2.5, opacity = nameOpacity, dash = smallTraceDash)
        }
        line(copy.traceDottedLetters, INSTRUCTION_Y)
    }

    /** Extra breathing room between characters of a digraph so dotted outlines never collide. */
    private fun PageBuilder.spacedLetterWidth(letter: String, size: Double): Double {
        if (letter.length <= 1) return titan.advance(letter, size)
        val extra = DIGRAPH_TRACKING * size
        return letter.sumOf { titan.advance(it.toString(), size) } + extra * (letter.length - 1)
    }

    private fun PageBuilder.spacedLetterPath(letter: String, x: Double, baseline: Double, size: Double): Path {
        if (letter.length <= 1) return titan.path(letter, x, baseline, size)
        val extra = DIGRAPH_TRACKING * size
        var cursor = x
        var combined = Path.EMPTY
        for (c in letter) {
            val s = c.toString()
            combined += titan.path(s, cursor, baseline, size)
            cursor += titan.advance(s, size) + extra
        }
        return combined
    }

    /** The font size at which [letter]'s ink is [inkHeight] tall, made smaller if wider than [maxWidth]. */
    private fun PageBuilder.letterSize(letter: String, inkHeight: Double, maxWidth: Double): Double {
        val probe = 100.0
        val ink = inkBox(letter, probe)
        val byHeight = probe * inkHeight / (ink.bottom - ink.top)
        val byWidth = probe * maxWidth / spacedLetterWidth(letter, probe)
        return min(byHeight, byWidth)
    }

    // ---------- 5: shapes ----------

    private const val ROOF_TOP = 175.0
    private const val WALL_TOP = 345.0
    private const val WALL_BOTTOM = 605.0
    private const val WALL_HALF = 130.0
    private const val ROOF_HALF = 165.0
    private const val KEY_Y = 690.0
    private const val KEY_HALF = 28.0

    /** A house drawn from a triangle, squares and circles, the child at the window, and a colour key. */
    private fun shapesPage(input: WorkbookInput) = page(5, Palette.white, input) {
        title(copy.shapesTitle)
        outline(Path.circle(CX + 200, 195.0, 35.0), OUTLINE)
        outline(Path.rect(CX - WALL_HALF, WALL_TOP, 2 * WALL_HALF, WALL_BOTTOM - WALL_TOP), OUTLINE)
        outline(triangle(CX, ROOF_TOP, ROOF_HALF, WALL_TOP - ROOF_TOP), OUTLINE)
        outline(Path.rect(CX + 20, WALL_BOTTOM - 80, 80.0, 80.0), OUTLINE)
        val windowX = CX - 62
        val windowY = 440.0
        outline(Path.circle(windowX, windowY, 50.0), OUTLINE)
        photoSlot(windowX, windowY, 84.0)

        val key = listOf(
            triangle(CX - 150, KEY_Y - KEY_HALF, KEY_HALF, 2 * KEY_HALF) to Palette.red,
            Path.rect(CX - KEY_HALF, KEY_Y - KEY_HALF, 2 * KEY_HALF, 2 * KEY_HALF) to Palette.blue,
            Path.circle(CX + 150, KEY_Y, KEY_HALF) to Palette.yellow,
        )
        for ((shape, color) in key) {
            fill(shape, color)
            stroke(shape, 3.0)
        }
        line(copy.colorShapesToMatch, INSTRUCTION_Y)
    }

    /** A triangle with its apex at ([cx], [top]) and a base [halfWidth] × 2 wide, [height] lower. */
    private fun triangle(cx: Double, top: Double, halfWidth: Double, height: Double) = Path.polygon(
        listOf(Point(cx, top), Point(cx + halfWidth, top + height), Point(cx - halfWidth, top + height)),
    )

    // ---------- 6: count and match ----------

    private val countRows = listOf(250.0, 440.0, 630.0)
    private const val NUMBER_X = 480.0
    private const val NUMBER_SIZE = 80.0

    /** One photo of the child, three stars and two balloons, each to be joined to its number on the right. */
    private fun countPage(input: WorkbookInput) = page(6, Palette.white, input) {
        title(copy.countMatchTitle)
        val (first, second, third) = countRows
        photoSlot(155.0, first, 112.0)
        for (cx in listOf(85.0, 165.0, 245.0)) {
            drawing(Transform(cx - 10 * 3.8, second - 10 * 3.8, 3.8)) { fillAndStroke(STAR, width = 0.7) }
        }
        for (cx in listOf(115.0, 195.0)) {
            drawing(Transform(cx, third - 7 * 2.6, 2.6)) { balloon(0.0, 0.0) }
        }
        // Shuffled so that no group sits straight across from its number.
        for ((y, number) in countRows.zip(listOf(3, 2, 1))) {
            fill(Path.circle(310.0, y, 7.0), Palette.dark)
            fill(Path.circle(410.0, y, 7.0), Palette.dark)
            stroke(Path.circle(NUMBER_X, y, 48.0), OUTLINE)
            fill(titan.pathCentred("$number", NUMBER_X, y + 0.39 * NUMBER_SIZE, NUMBER_SIZE), Palette.dark)
        }
        line(copy.drawLineToNumber, INSTRUCTION_Y)
    }

    // ---------- 7: big and small ----------

    private const val PHOTO_BOTTOM = 445.0
    private const val CAT_BOTTOM = 700.0
    private const val CAT_INK_BOTTOM = 78.0

    /** A big and a small photo of the child, and a big and a small cat. */
    private fun bigAndSmallPage(input: WorkbookInput) = page(7, Palette.white, input) {
        title(copy.bigAndSmallTitle)
        photoSlot(200.0, PHOTO_BOTTOM - 125, 250.0)
        photoSlot(430.0, PHOTO_BOTTOM - 55, 110.0)
        for ((cx, scale) in listOf(200.0 to 2.6, 430.0 to 1.2)) {
            drawing(Transform(cx - 50 * scale, CAT_BOTTOM - CAT_INK_BOTTOM * scale, scale)) { cat() }
        }
        line(copy.circleBigOnes, INSTRUCTION_Y)
    }
}
