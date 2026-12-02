package app.vjezbenica.font

import app.vjezbenica.TestFonts
import app.vjezbenica.workbook.ALLOWED_LETTERS
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FontTest {

    @Test
    fun everyLetterOfTheNameAlphabetHasAGlyph() {
        val extras = listOf('–', '?', '!', ',', '+', '=', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
        val letters = buildSet {
            addAll(ALLOWED_LETTERS)
            for (c in ALLOWED_LETTERS) addAll(c.toString().uppercase().toList())
            addAll(extras)
        }
        for (font in listOf(TestFonts.titan, TestFonts.arimo)) {
            for (c in letters) assertNotEquals(0, font.glyphIndex(c.code), "missing $c (U+${c.code.toString(16)})")
        }
    }

    @Test
    fun kerningTightensKnownPairs() {
        val titan = TestFonts.titan
        val apart = titan.advance("A", 100.0) + titan.advance("V", 100.0)
        assertTrue(titan.advance("AV", 100.0) < apart, "AV should be kerned in Titan One")
    }

    @Test
    fun outlinesSitOnTheBaseline() {
        val bounds = TestFonts.titan.path("H", 0.0, 0.0, 100.0).bounds()!!
        assertEquals(0.0, bounds.bottom, 0.5)
        assertTrue(bounds.top < -60, "cap height of H at 100 pt: ${bounds.top}")
    }

    @Test
    fun compositeLettersHaveTheirAccent() {
        // Č is usually a C plus a caron component; its ink must reach higher than C's.
        val titan = TestFonts.titan
        val c = titan.path("C", 0.0, 0.0, 100.0).bounds()!!
        val cCaron = titan.path("Č", 0.0, 0.0, 100.0).bounds()!!
        assertTrue(cCaron.top < c.top - 5)
    }

    @Test
    fun concurrentReadsAreThreadSafe() {
        val names = listOf("LJUBICA", "ŁUKASZ", "RENÉ", "BENJAMIN", "DŽENANA", "MAŁGORZATA", "ZOË", "BJÖRN")
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = (0 until 32).map { index ->
                Callable {
                    val name = names[index % names.size]
                    val titanWidth = TestFonts.titan.advance(name, 48.0)
                    val titanPath = TestFonts.titan.path(name, 0.0, 0.0, 48.0)
                    val arimoPath = TestFonts.arimo.path(name, 0.0, 0.0, 44.0)
                    assertTrue(titanWidth > 0)
                    assertTrue(!titanPath.isEmpty && !arimoPath.isEmpty)
                    titanWidth
                }
            }
            val results = pool.invokeAll(tasks).map { it.get() }
            assertEquals(32, results.size)
        } finally {
            pool.shutdown()
        }
    }
}
