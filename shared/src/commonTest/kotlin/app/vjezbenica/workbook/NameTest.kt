package app.vjezbenica.workbook

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NameTest {

    @Test
    fun printsInCapitals() {
        assertEquals(NameCheck.Ok("LJUBICA"), checkName("Ljubica"))
        assertEquals(NameCheck.Ok("ŠIME-ĐURO"), checkName("šime-đuro"))
        assertEquals(NameCheck.Ok("ŁUKASZ"), checkName("Łukasz"))
        assertEquals(NameCheck.Ok("RENÉ"), checkName("René"))
        assertEquals(NameCheck.Ok("ZOË-BJÖRN"), checkName("Zoë-Björn"))
        assertEquals(NameCheck.Ok("GROSS"), checkName("Groß"))
    }

    @Test
    fun trimsAndCollapsesSeparators() {
        assertEquals("Ana Marija ", tidyTyping("  Ana   Marija "))
        assertEquals("Ana-Marija", cleanName("-Ana--Marija- "))
    }

    @Test
    fun turnsLookalikesIntoLetters() {
        assertEquals(NameCheck.Ok("LJILJANA"), checkName("ǈiǉana"))
        assertEquals("Ana-Marija", cleanName("Ana–Marija"))
    }

    @Test
    fun composesCombiningMarks() {
        assertEquals(NameCheck.Ok("ČEDO"), checkName("Čedo"))
        assertEquals(NameCheck.Ok("RENÉ"), checkName("Rene\u0301"))
    }

    @Test
    fun refusesOtherCharacters() {
        assertEquals(NameCheck.BadCharacter("7"), checkName("Ana7"))
        assertEquals(NameCheck.BadCharacter("И"), checkName("Иван"))
        assertIs<NameCheck.BadCharacter>(checkName("Ana 😀"))
    }

    @Test
    fun emptyAndTooLong() {
        assertEquals(NameCheck.Empty, checkName(" - "))
        assertEquals(NameCheck.TooLong, checkName("A".repeat(MAX_NAME_LENGTH + 1)))
        assertEquals(NameCheck.TooLong, checkName("ß".repeat(13)))
        assertIs<NameCheck.Ok>(checkName("A".repeat(MAX_NAME_LENGTH)))
        assertEquals(MAX_NAME_LENGTH, limitTyping("B".repeat(40)).length)
        assertEquals("ß".repeat(12), limitTyping("ß".repeat(13)))
        assertIs<NameCheck.Ok>(checkName(limitTyping("A".repeat(24) + "ß")))
    }

    @Test
    fun firstLetterFollowsLanguageRules() {
        assertEquals("L", firstLetter("LJUBICA", WorkbookLanguage.ENGLISH))
        assertEquals("LJ", firstLetter("LJUBICA", WorkbookLanguage.CROATIAN))
        assertEquals("DŽ", firstLetter("DŽENAN", WorkbookLanguage.CROATIAN))
        assertEquals("N", firstLetter("NIKA", WorkbookLanguage.CROATIAN))
    }

    @Test
    fun lettersCountDigraphsOnlyInCroatian() {
        assertEquals(
            listOf("B", "E", "N", "J", "A", "M", "I", "N"),
            letters("BENJAMIN", WorkbookLanguage.ENGLISH),
        )
        assertEquals(
            listOf("L", "J", "U", "B", "I", "C", "A"),
            letters("LJUBICA", WorkbookLanguage.ENGLISH),
        )
        assertEquals(
            listOf("LJ", "U", "B", "I", "C", "A"),
            letters("LJUBICA", WorkbookLanguage.CROATIAN),
        )
        assertEquals(
            listOf("T", "A", "NJ", "A"),
            letters("TANJA", WorkbookLanguage.CROATIAN),
        )
        assertEquals(
            listOf("DŽ", "E", "N", "A", "N"),
            letters("DŽENAN", WorkbookLanguage.CROATIAN),
        )
        assertEquals(
            listOf("A", "N", "A", "M", "A", "R", "I", "J", "A"),
            letters("ANA-MARIJA", WorkbookLanguage.CROATIAN),
        )
        assertEquals(
            listOf("I", "V", "A", "N", "N", "A"),
            letters("IVAN NA", WorkbookLanguage.CROATIAN),
        )
        assertEquals(emptyList<String>(), letters(" - ", WorkbookLanguage.CROATIAN))
    }

    @Test
    fun fileNameIsAscii() {
        assertEquals("workbook-ljubica-2-3.pdf", pdfFileName("LJUBICA", AgeGroup.AGES_2_TO_3))
        assertEquals(
            "workbook-ljubica-2-3-hr.pdf",
            pdfFileName("LJUBICA", AgeGroup.AGES_2_TO_3, WorkbookLanguage.CROATIAN),
        )
        assertEquals("workbook-lukasz-5-6.pdf", pdfFileName("ŁUKASZ", AgeGroup.AGES_5_TO_6))
        assertEquals("workbook-rene-2-3.pdf", pdfFileName("RENÉ", AgeGroup.AGES_2_TO_3))
        assertEquals("workbook-dj-uro-cedo-3-4.pdf", pdfFileName("Đ URO ČEDO", AgeGroup.AGES_3_TO_4))
        assertEquals("workbook-sime-djuro-2-3.pdf", pdfFileName("ŠIME-ĐURO", AgeGroup.AGES_2_TO_3))
        assertEquals("workbook-child-3-4.pdf", pdfFileName("--", AgeGroup.AGES_3_TO_4))
    }
}
