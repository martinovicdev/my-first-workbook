# Adding an age group

The app has three age groups: 2–3, 3–4 and 5–6. This guide is for adding another one, say **6–7**. It covers where the code goes, what you can reuse, and how to check your pages.

## How age groups fit together

| File (in `shared/src/commonMain/kotlin/app/vjezbenica/workbook/`) | What it is |
|---|---|
| `Template.kt` | `WorkbookInput`, the `Template` interface (`pages(input)`, `smallestNameShare`), and the `AgeGroup` enum. The app's age picker lists every `AgeGroup` entry. |
| `AgesTwoToThree.kt`, `AgesThreeToFour.kt`, `AgesFiveToSix.kt` | One `object` per age group. Each returns its 8 pages. |
| `CommonPages.kt` | Pages and rows that every age group shares: `coverPage`, `aboutMePage`, `wellDonePage`, `letterIsForRow`. |
| `WorkbookLanguage.kt` | Printed copy in English and Croatian (`WorkbookCopy`), plus alphabet/digraph rules. |
| `WorkbookTheme.kt` | Print colour themes (`coverColor`, `frameColor`, `nameColor`, `onCoverColor`) used by every template. |
| `PageBuilder.kt` | What a page is drawn with: `title`, `line`, `fill`, `stroke`, `outline`, `photoSlot`, `nameSlot`, `drawing`, and the shared sizes (`TITLE`, `BODY`, `SMALL`, `TITLE_Y`, `INSTRUCTION_Y`). |
| `Drawings.kt` | Line drawings you can reuse: `apple()`, `cat()`, `balloon(cx, cy)`, `STAR`. |
| `Slots.kt` | Page geometry (`CX`, `MARGIN`, `CONTENT_WIDTH`), `Palette`, name fitting (`fitName`, `slotWidth`, `slotHeight`), the egg photo slot. |

Nothing outside `shared` needs to change, apart from updating `age_hint` in `strings.xml` (step 5 below) — and `PreviewStep` in `WorkbookScreen.kt` if your new age group also supports the "New maze & sums" shuffle button.

## Steps

1. **Create `AgesSixToSeven.kt`** next to the others, as `object AgesSixToSeven : Template`. Start by copying the shape of `AgesFiveToSix.pages`: `coverPage(1, input, "6–7")` (localized automatically via `copy.agesLabel`), `aboutMePage(2, input, younger = 6, older = 7)`, your own pages 3–7, and `wellDonePage(8, input)`.
2. **Add the entry** to `AgeGroup` in `Template.kt`: `AGES_6_TO_7("6–7", AgesSixToSeven)`. The picker, the preview and the PDF pick it up from there. The file name becomes `workbook-<name>-6-7.pdf` (with `-hr` for Croatian).
3. **Add bilingual page copy** to `WorkbookCopy`, `ENGLISH_COPY`, and `CROATIAN_COPY` in `WorkbookLanguage.kt` for any new titles or instructions.
4. **Write pages 3 to 7.** Each page is
   ```kotlin
   private fun myPage(input: WorkbookInput) = page(3, Palette.white, input) {
       title(copy.myPageTitle)
       // marks, top to bottom
       line(copy.myPageInstruction, INSTRUCTION_Y)
   }
   ```
   Everything is in pt on A4 (595.28 × 841.89), with the origin at the **top-left** and y going down. Keep inside `MARGIN` (34 pt) left and right: `CONTENT_WIDTH` is the width you have, and `CX` is the centre line. Titles sit on `TITLE_Y`, instructions on `INSTRUCTION_Y`, so you have roughly y = 150 to 740 for the activity. Use `theme` (from `PageBuilder`) for themed accents instead of hardcoded colours.
5. **Update the age hint** in `composeApp/src/commonMain/composeResources/values/strings.xml` (`age_hint`) so it mentions the new ages.
6. **Update the README** where it lists the age groups.

## Examples to copy from

`AgesFiveToSix.kt` has the most varied pages: handwriting lines (`writeMyNamePage`), tiles laid out in rows (`countMyLettersPage`), points on a circle (`joinTheDotsPage`), procedural arithmetic (`firstSumsPage`), and a generated maze (`mazePage`), both seeded deterministically from `input.puzzleSeed` so parents can shuffle fresh puzzles while keeping the preview and PDF identical.

New drawings go in `Drawings.kt` as `DrawingBuilder` extensions, written in their own units in SVG path syntax (`M`, `L`, `H`, `V`, `Q`, `C`, `Z`). You place one with `drawing(Transform(x, y, scale)) { … }`.

## Checking your pages

- Add your age group's minimum photo-slot count and Croatian sample theme to `minPhotoSlots` and `themes` in `WorkbookPdfTest.everyAgeGroupHasEightA4PagesAndValidXref` (`shared/src/jvmTest/kotlin/app/vjezbenica/pdf/WorkbookPdfTest.kt`).
- `./gradlew :shared:jvmTest` builds every age group's PDF (English and Croatian), including yours, into `shared/build/test-output/workbook-6-7.pdf` and `workbook-6-7-hr.pdf`. Open them to inspect your pages.
- The same tests fail if anything crosses the side margins or leaves the page. They try long names, short names, diacritics and Croatian digraph names (`LJ`, `DŽ`) for every `AgeGroup` and `WorkbookLanguage`, so you get these checks automatically.
- `./gradlew ktlintCheck` checks the coding conventions; `./gradlew ktlintFormat` fixes most of what it finds.
- To see it live: `./gradlew :composeApp:run` (desktop) or `./gradlew :composeApp:wasmJsBrowserDevelopmentRun` (web), then choose "6–7 years".
