package app.vjezbenica.photo

import app.vjezbenica.workbook.EGG_RATIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CropTest {

    @Test
    fun zoomOneCoversTheWholeHeightOfATallPhoto() {
        val size = cropSize(3000, 4000, 1.0)
        assertEquals(3000 / EGG_RATIO, size.height, 1e-9)
        assertEquals(3000.0, size.width, 1e-9)
    }

    @Test
    fun clampingKeepsTheBoxInsideThePhoto() {
        val state = CropState(20.0, -500.0, 99_999.0).clamped(1200, 1600)
        assertEquals(MAX_ZOOM, state.zoom)
        val (w, h) = state.size(1200, 1600)
        assertTrue(abs(state.centerX - w / 2) < 1e-9)
        assertTrue(abs(state.centerY - (1600 - h / 2)) < 1e-9)
    }

    @Test
    fun initialCropSitsSlightlyAboveTheMiddle() {
        val state = CropState.initial(1000, 3000)
        assertEquals(500.0, state.centerX, 1e-9)
        assertTrue(state.centerY < 1500)
    }

    @Test
    fun smallCropsWarn() {
        assertFalse(CropState.initial(3000, 4000).isTooSmall(3000, 4000))
        assertTrue(CropState.initial(400, 500).isTooSmall(400, 500))
        assertTrue(CropState(8.0, 1500.0, 2000.0).isTooSmall(3000, 4000))
    }
}
