package app.vjezbenica

import app.vjezbenica.font.Font
import app.vjezbenica.workbook.WorkbookFonts
import java.io.File

/** The template's fonts, read from the app's resources (they live in one place only). */
object TestFonts {
    private val dir = File("../composeApp/src/commonMain/composeResources/font")

    val titan: Font by lazy { Font.parse(File(dir, "titan_one.ttf").readBytes()) }
    val arimo: Font by lazy { Font.parse(File(dir, "arimo.ttf").readBytes()) }
    val workbook: WorkbookFonts by lazy { WorkbookFonts(titan, arimo) }
}
