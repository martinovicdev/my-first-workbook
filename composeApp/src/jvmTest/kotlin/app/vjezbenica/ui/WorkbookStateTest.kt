package app.vjezbenica.ui

import app.vjezbenica.workbook.AgeGroup
import app.vjezbenica.workbook.NameCheck
import app.vjezbenica.workbook.WorkbookLanguage
import app.vjezbenica.workbook.WorkbookTheme
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkbookStateTest {

    @Test
    fun missingStatusTracksNameAndPhotoState() {
        val state = WorkbookState()
        assertEquals(WorkbookState.Missing.PhotoAndName, state.missing)

        state.onNameTyped("Łukasz")
        assertEquals(NameCheck.Ok("ŁUKASZ"), state.nameCheck)
        assertEquals(WorkbookState.Missing.Photo, state.missing)

        state.onNameTyped("Ana7")
        assertIs<NameCheck.BadCharacter>(state.nameCheck)
        assertEquals(WorkbookState.Missing.FixName, state.missing)

        state.onNameTyped("")
        assertEquals(WorkbookState.Missing.PhotoAndName, state.missing)
    }

    @Test
    fun ageLanguageThemeAndPuzzleShuffleUpdateState() {
        val state = WorkbookState()
        assertEquals(AgeGroup.AGES_2_TO_3, state.ageGroup)
        assertEquals(WorkbookLanguage.ENGLISH, state.language)
        assertEquals(WorkbookTheme.TERRACOTTA, state.theme)
        assertEquals(0, state.puzzleSeed)

        state.onAgeGroupChosen(AgeGroup.AGES_5_TO_6)
        state.onLanguageChosen(WorkbookLanguage.CROATIAN)
        state.onThemeChosen(WorkbookTheme.FOREST)
        state.onShufflePuzzles()

        assertEquals(AgeGroup.AGES_5_TO_6, state.ageGroup)
        assertEquals(WorkbookLanguage.CROATIAN, state.language)
        assertEquals(WorkbookTheme.FOREST, state.theme)
        assertEquals(1, state.puzzleSeed)
    }

    @Test
    fun samplePhotoReadyImmediatelyAndPrefillsBlankName() = runTest {
        val state = WorkbookState()
        state.loadSamplePhoto()

        assertEquals(PhotoStatus.Ready, state.photoStatus)
        assertNotNull(state.photo)
        assertNotNull(state.crop)
        assertFalse(state.isCropTooSmall)
        assertEquals("Luka", state.typedName)
        assertNull(state.missing)
    }

    @Test
    fun samplePhotoKeepsExistingName() = runTest {
        val state = WorkbookState()
        state.onNameTyped("Zofia")
        state.loadSamplePhoto()

        assertEquals("Zofia", state.typedName)
    }

    @Test
    fun failingPhotoSourceSetsErrorAndKeepsPreviousState() = runTest {
        val state = WorkbookState()
        state.openPhotoSource { error("disk error") }

        assertTrue(state.photoError)
        assertEquals(PhotoStatus.Empty, state.photoStatus)

        state.loadSamplePhoto()
        assertFalse(state.photoError)
        assertEquals(PhotoStatus.Ready, state.photoStatus)

        state.openPhotoSource { error("permission denied") }
        assertTrue(state.photoError)
        assertEquals(PhotoStatus.Ready, state.photoStatus)
        assertNotNull(state.photo)
    }
}
