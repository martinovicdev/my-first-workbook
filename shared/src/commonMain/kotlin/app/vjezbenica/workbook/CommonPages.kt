package app.vjezbenica.workbook

import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.Transform

// Pages and rows that every age group's workbook uses: it opens with a cover and "This is me!"
// and ends with "Well done!".

/** The cover: title, the big photo, the name and a pill with the age group, e.g. "Ages 2–3". */
internal fun coverPage(number: Int, input: WorkbookInput, ages: String) = page(number, input.theme.coverColor, input) {
    val full = TITLE
    val fitted = titan.fitName(input.name, full, CONTENT_WIDTH)
    val w = titan.slotWidth(fitted)
    val fullTop = 648.75
    val top = fullTop + slotHeight(full) / 2 - slotHeight(fitted.size) / 2
    val pillTop = fullTop + slotHeight(full) + 8 // 8 pt gap under the slot
    title(copy.coverMy, 141.75, 71.415)
    title(copy.coverWorkbook, 227.25, 71.415)
    photoSlot(297.375 + DX, 457.875, 318.75)
    nameSlot(fitted, CX - w / 2, top)
    fill(Path.roundRect(157.5 + DX, pillTop, 279.75, 66.75, 33.375), Palette.white)
    line(copy.agesLabel(ages), pillTop + 48.75)
}

/** "This is me!": photo, "My name is NAME" and two ages to circle. */
internal fun aboutMePage(number: Int, input: WorkbookInput, younger: Int, older: Int) =
    page(number, Palette.white, input) {
        val wordsWidth = arimo.advance(copy.myNameIs, BODY)
        // The row never breaks: the name shrinks into what is left beside the words.
        val fitted = titan.fitName(input.name, BODY, CONTENT_WIDTH - wordsWidth)
        val w = titan.slotWidth(fitted)
        val x0 = CX - (wordsWidth + w) / 2
        val top = 421.5 + slotHeight(BODY) / 2 - slotHeight(fitted.size) / 2
        title(copy.aboutMeTitle)
        photoSlot(297.375 + DX, 274.875, 264.75)
        fill(arimo.path(copy.myNameIs, x0, 477.75, BODY), Palette.dark)
        nameSlot(fitted, x0 + wordsWidth, top)
        line(copy.iAm, 547.5, BODY)
        stroke(Path.circle(237 + DX, 618.75, 46.125), 5.25)
        stroke(Path.circle(358.5 + DX, 618.75, 46.125), 5.25)
        fill(titan.pathCentred("$younger", 236.754 + DX, 643.5, 63.48), Palette.dark)
        fill(titan.pathCentred("$older", 358.341 + DX, 643.5, 63.48), Palette.dark)
        line(copy.circleAgeLine1, 741.75)
        line(copy.circleAgeLine2, INSTRUCTION_Y)
    }

/**
 * Smallest share of its full size the name prints at on [aboutMePage], where it has the least
 * room. Used for the small-name notice.
 */
internal fun aboutMeNameShare(
    fonts: WorkbookFonts,
    name: String,
    language: WorkbookLanguage = WorkbookLanguage.ENGLISH,
): Double {
    val words = fonts.arimo.advance(language.copy().myNameIs, BODY)
    return fonts.titan.fitName(name, BODY, CONTENT_WIDTH - words).size / BODY
}

/**
 * The row "[letter] is for [NAME]" with its box tops at [rowTop]. When the full-size name does not
 * fit beside the words, it moves onto a second line.
 *
 * @return the bottom of the row's last line.
 */
internal fun PageBuilder.letterIsForRow(letter: String, rowTop: Double): Double {
    val name = input.name
    val baseline = rowTop + 56.25
    val letterFit = FittedName(letter, BODY)
    val letterWidth = titan.slotWidth(letterFit)
    val fullHeight = slotHeight(BODY)
    val isForWidth = arimo.advance(copy.isFor, BODY)
    val breaks = titan.advance(name, BODY) + 2 * SLOT_PADDING > CONTENT_WIDTH - letterWidth - isForWidth
    if (!breaks) {
        val fitted = titan.fitName(name, BODY, CONTENT_WIDTH - letterWidth - isForWidth)
        val w = titan.slotWidth(fitted)
        val x0 = CX - (letterWidth + isForWidth + w) / 2
        nameSlot(letterFit, x0, rowTop)
        fill(arimo.path(copy.isFor, x0 + letterWidth, baseline, BODY), Palette.dark)
        nameSlot(fitted, x0 + letterWidth + isForWidth, rowTop + fullHeight / 2 - slotHeight(fitted.size) / 2)
        return rowTop + fullHeight
    }
    val isForAloneWidth = arimo.advance(copy.isForAlone, BODY)
    val x0 = CX - (letterWidth + isForAloneWidth) / 2
    val fitted = titan.fitName(name, BODY, CONTENT_WIDTH)
    val w = titan.slotWidth(fitted)
    val secondTop = rowTop + fullHeight + 10
    nameSlot(letterFit, x0, rowTop)
    fill(arimo.path(copy.isForAlone, x0 + letterWidth, baseline, BODY), Palette.dark)
    nameSlot(fitted, CX - w / 2, secondTop + fullHeight / 2 - slotHeight(fitted.size) / 2)
    return secondTop + fullHeight
}

/** The last page: "Well done!", the photo, "NAME has finished My first workbook" and three stars. */
internal fun wellDonePage(number: Int, input: WorkbookInput) = page(number, input.theme.coverColor, input) {
    val full = 55.545
    val fitted = titan.fitName(input.name, full, CONTENT_WIDTH)
    val w = titan.slotWidth(fitted)
    val top = 420 + slotHeight(full) / 2 - slotHeight(fitted.size) / 2
    title(copy.wellDoneTitle, 126.75, 63.48)
    photoSlot(297.75 + DX, 279.75, 232.5)
    nameSlot(fitted, CX - w / 2, top)
    line(copy.finishedLine1, 566.25)
    line(copy.finishedLine2, 616.5)
    drawing(Transform(166.9394 + DX, 714.0, 4.364063)) {
        fill(
            "M10 2 L12 8 L18 8 L13 12 L15 18 L10 14 L5 18 L7 12 L2 8 L8 8 L10 2 Z " +
                "M30 2 L32 8 L38 8 L33 12 L35 18 L30 14 L25 18 L27 12 L22 8 L28 8 L30 2 Z " +
                "M50 2 L52 8 L58 8 L53 12 L55 18 L50 14 L45 18 L47 12 L42 8 L48 8 L50 2 Z",
            Palette.star,
        )
    }
}
