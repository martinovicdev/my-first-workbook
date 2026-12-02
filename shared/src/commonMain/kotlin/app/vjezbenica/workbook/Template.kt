package app.vjezbenica.workbook

/**
 * What fills the template's slots.
 *
 * @property name the name in capitals, or a placeholder while none is typed yet.
 * @property namePlaceholder true while [name] is only a placeholder: it is drawn faintly.
 * @property hasPhoto false shows every photo slot empty.
 * @property language language of the printed pages and alphabet rules.
 * @property theme colour theme for cover, certificate, frames, tiles and name text.
 * @property puzzleSeed extra seed for shuffling procedural pages (maze, sums).
 */
data class WorkbookInput(
    val fonts: WorkbookFonts,
    val name: String,
    val namePlaceholder: Boolean,
    val hasPhoto: Boolean,
    val language: WorkbookLanguage = WorkbookLanguage.ENGLISH,
    val theme: WorkbookTheme = WorkbookTheme.TERRACOTTA,
    val puzzleSeed: Int = 0,
)

/**
 * A workbook design for one age group: A4 pages with empty slots for the photo and the name.
 * The same pages are the on-screen preview and the source of the PDF.
 */
interface Template {
    fun pages(input: WorkbookInput): List<Page>

    /** Smallest share of its full size the name prints at, for the small-name notice. */
    fun smallestNameShare(
        fonts: WorkbookFonts,
        name: String,
        language: WorkbookLanguage = WorkbookLanguage.ENGLISH,
    ): Double = aboutMeNameShare(fonts, name, language)
}

/**
 * The age groups a parent can choose from, youngest first.
 *
 * To add one: write an `object` implementing [Template] (see [AgesFiveToSix]), then add an
 * entry here. The app's age picker lists every entry.
 *
 * @property label the ages as printed, e.g. "2–3".
 */
enum class AgeGroup(val label: String, val template: Template) {
    AGES_2_TO_3("2–3", AgesTwoToThree),
    AGES_3_TO_4("3–4", AgesThreeToFour),
    AGES_5_TO_6("5–6", AgesFiveToSix),
}
