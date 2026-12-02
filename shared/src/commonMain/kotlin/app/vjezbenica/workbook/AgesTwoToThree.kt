package app.vjezbenica.workbook

import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.Transform
import kotlin.math.min

/** Ages 2–3, the original template: colouring, a first letter and the number 2. */
object AgesTwoToThree : Template {

    override fun pages(input: WorkbookInput): List<Page> = listOf(
        coverPage(1, input, "2–3"),
        aboutMePage(2, input, younger = 2, older = 3),
        myLetter(input),
        applePage(input),
        catPage(input),
        carPage(input),
        numberTwo(input),
        wellDonePage(8, input),
    )

    private const val BIG_LETTER = 376.905
    private const val BIG_LETTER_STROKE = 9.4226

    private fun myLetter(input: WorkbookInput) = page(3, Palette.white, input) {
        val letter = firstLetter(input.name, input.language)

        // Big letter: always 376.9 pt, lifted 8 pt clear of the row when its tail would reach it,
        // shrunk only if it would then come within 8 pt of the title.
        val rowTop = 518.25
        val titleBottom = TITLE_Y + 0.175 * TITLE
        val halfStroke = BIG_LETTER_STROKE / 2
        var size = min(BIG_LETTER, BIG_LETTER * (CONTENT_WIDTH - BIG_LETTER_STROKE) / titan.advance(letter, BIG_LETTER))
        var base = 474.1875
        var ink = inkBox(letter, size)
        if (base + ink.bottom + halfStroke > rowTop - 8) base = rowTop - 8 - ink.bottom - halfStroke
        if (base + ink.top - halfStroke < titleBottom + 8) {
            val band = rowTop - 8 - (titleBottom + 8)
            size *= band / (ink.bottom - ink.top + 2 * halfStroke)
            ink = inkBox(letter, size)
            base = rowTop - 8 - ink.bottom - halfStroke
        }

        title(copy.myLetterTitle)
        val bigLetter = titan.path(letter, CX - titan.advance(letter, size) / 2, base, size)
        fill(bigLetter, Palette.white)
        stroke(bigLetter, BIG_LETTER_STROKE, opacity = nameOpacity)
        letterIsForRow(letter, rowTop)
        line(copy.colorYourLetter, INSTRUCTION_Y)
    }

    private fun applePage(input: WorkbookInput) = page(4, Palette.white, input) {
        title(copy.appleTitle)
        drawing(Transform(99 + DX, 142.5, DRAWING_UNIT)) { apple() }
        photoSlot(222.0, 610.0, 114.0)
        fill(Path.circle(374.0, 610.0, 51.5), Palette.red)
        line(copy.appleInstruction, INSTRUCTION_Y)
    }

    private const val CAT_SCALE = 4.0

    private fun catPage(input: WorkbookInput) = page(5, Palette.white, input) {
        title(copy.catTitle)
        photoSlot(175.0, 440.0, 175.0)
        drawing(Transform(395.0 - 50 * CAT_SCALE, 440.0 - 48 * CAT_SCALE, CAT_SCALE)) { cat() }
        line(copy.catInstruction, INSTRUCTION_Y)
    }

    private const val CAR_X = 59.252 + DX
    private const val CAR_Y = 260.0
    private const val CAR_UNIT = 3.967448

    // Car window: the slot moves straight down so the roof line stays unbroken,
    // about 4 pt under the roof outline's inner edge.
    private const val CAR_SLOT_HEIGHT = 101.17
    private const val CAR_ROOF_INNER = CAR_Y + (22 + 1.25) * CAR_UNIT
    private const val CAR_SLOT_CY = CAR_ROOF_INNER + 4 + CAR_SLOT_HEIGHT / 2

    private fun carPage(input: WorkbookInput) = page(6, Palette.white, input) {
        val full = 51.57
        val wordsSize = TITLE
        val words = copy.drivesACar
        val wordsWidth = titan.advance(words, wordsSize)
        val top0 = 47.25
        val fullHeight = slotHeight(full)
        val breaks = titan.advance(input.name, full) + 2 * SLOT_PADDING > CONTENT_WIDTH - wordsWidth
        if (!breaks) {
            val fitted = titan.fitName(input.name, full, CONTENT_WIDTH - wordsWidth)
            val w = titan.slotWidth(fitted)
            val x0 = CX - (w + wordsWidth) / 2
            nameSlot(fitted, x0, top0 + fullHeight / 2 - slotHeight(fitted.size) / 2)
            fill(titan.path(words, x0 + w, TITLE_Y, wordsSize), Palette.dark)
        } else {
            val fitted = titan.fitName(input.name, full, CONTENT_WIDTH)
            val w = titan.slotWidth(fitted)
            val h = slotHeight(fitted.size)
            nameSlot(fitted, CX - w / 2, top0)
            fill(titan.pathCentred(copy.drivesACarAlone, CX, top0 + h + 8 + 0.71 * wordsSize, wordsSize), Palette.dark)
        }
        drawing(Transform(CAR_X, CAR_Y, CAR_UNIT)) {
            fillAndStroke(
                "M10 60 L14 44 Q16 40 22 40 L36 40 L46 24 Q48 22 54 22 L80 22 Q86 22 90 28 L98 40 " +
                    "L106 42 Q112 44 112 50 L112 60 L10 60 Z",
                width = 2.5,
            )
            fillAndStroke(Path.circle(34.0, 64.0, 11.0), width = 2.5)
            fillAndStroke(Path.circle(90.0, 64.0, 11.0), width = 2.5)
        }
        photoSlot(336.973 + DX, CAR_SLOT_CY, CAR_SLOT_HEIGHT)
        line(copy.colorTheCar, INSTRUCTION_Y)
    }

    private fun numberTwo(input: WorkbookInput) = page(7, Palette.white, input) {
        title(copy.numberTwoTitle)
        val two = titan.pathCentred("2", CX, 355.0, 245.0)
        fill(two, Palette.white)
        stroke(two, 9.5)
        drawing(Transform(99 + DX, 372.0, DRAWING_UNIT)) {
            balloon(32.0, 20.0)
            balloon(68.0, 20.0)
        }
        photoSlot(CX, 658.0, 112.0)
        line(copy.colorTwoBalloons, INSTRUCTION_Y)
    }

    /** Size in pt of one unit of the apple and balloon drawings in Drawings.kt. */
    private const val DRAWING_UNIT = 3.9675
}
