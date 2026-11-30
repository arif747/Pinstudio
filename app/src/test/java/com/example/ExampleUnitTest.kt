package com.example

import com.example.model.CustomPinPreset
import com.example.model.PinItem
import com.example.model.PinPage
import com.example.model.PinPreset
import com.example.model.PinShape
import com.example.render.PinRenderer
import com.example.render.PinSheetLayout
import com.example.ui.PinStudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `preset 44mm 3x5 places 15 pins within A4 bounds`() {
        val pins = List(PinPreset.PIN_44_3X5.count) {
            PinItem(diameterMm = PinPreset.PIN_44_3X5.diameterMm)
        }
        val placed = PinSheetLayout.computeLayout(pins, gapMm = PinPreset.PIN_44_3X5.recommendedGapMm)
        assertEquals(15, placed.size)
        assertTrue(placed.all { it.centerXMm - it.radiusMm >= 0f && it.centerXMm + it.radiusMm <= 210f })
        assertTrue(placed.all { it.centerYMm - it.radiusMm >= 0f && it.centerYMm + it.radiusMm <= 297f })
    }

    @Test
    fun `rectangular photo presets fit within A4 bounds with exact width and height`() {
        val rectPresets = listOf(PinPreset.FOTO_3X4, PinPreset.FOTO_4X6, PinPreset.FOTO_2R, PinPreset.FOTO_4R)
        for (preset in rectPresets) {
            val items = List(preset.count) {
                PinItem(
                    shape = preset.shape,
                    diameterMm = preset.diameterMm,
                    heightMm = preset.heightMm
                )
            }
            val placed = PinSheetLayout.computeLayout(items, gapMm = preset.recommendedGapMm)
            assertEquals(preset.count, placed.size)
            assertTrue(placed.all {
                it.widthMm == preset.diameterMm &&
                    it.heightMm == preset.heightMm &&
                    it.centerXMm - it.widthMm / 2f >= 0f &&
                    it.centerXMm + it.widthMm / 2f <= 210f &&
                    it.centerYMm - it.heightMm / 2f >= 0f &&
                    it.centerYMm + it.heightMm / 2f <= 297f
            })
        }
    }

    @Test
    fun `empty pins hide borders during print export but keep borders in preview`() {
        assertTrue(PinRenderer.shouldDrawGuidesForPin(hasPhoto = false, hideGuidesOnEmptyPins = false))
        assertFalse(PinRenderer.shouldDrawGuidesForPin(hasPhoto = false, hideGuidesOnEmptyPins = true))
        assertTrue(PinRenderer.shouldDrawGuidesForPin(hasPhoto = true, hideGuidesOnEmptyPins = true))
    }

    @Test
    fun `inward border grows strictly inward without expanding outer radius`() {
        val pxPerMm = 5f
        val outerRadiusPx = 22f * pxPerMm
        val thin = PinRenderer.computeInwardBorderGeometry(outerRadiusPx, 1f, pxPerMm)!!
        val thick = PinRenderer.computeInwardBorderGeometry(outerRadiusPx, 6f, pxPerMm)!!

        assertEquals(outerRadiusPx, thin.centerRadiusPx + thin.strokeWidthPx / 2f, 0.001f)
        assertEquals(outerRadiusPx, thick.centerRadiusPx + thick.strokeWidthPx / 2f, 0.001f)
        assertTrue(thick.innerRadiusPx < thin.innerRadiusPx)
    }

    @Test
    fun `bulk upload distributes different images into empty pins and creates new page on overflow`() {
        val page1 = PinPage(pins = List(3) { PinItem(diameterMm = 44f) })
        val images = listOf("/img/a.png", "/img/b.png", "/img/c.png", "/img/d.png", "/img/e.png")

        val result = PinStudioViewModel.distributeImagesAcrossPages(
            pages = listOf(page1),
            currentPageIndex = 0,
            selectedPinId = page1.pins.first().id,
            imagePaths = images,
            preset = PinPreset.PIN_44_3X5
        )

        assertEquals(2, result.pages.size)
        assertEquals(listOf("/img/a.png", "/img/b.png", "/img/c.png"), result.pages[0].pins.map { it.imagePath })
        assertEquals("/img/d.png", result.pages[1].pins[0].imagePath)
        assertEquals("/img/e.png", result.pages[1].pins[1].imagePath)
        assertEquals(null, result.pages[1].pins[2].imagePath)
    }

    @Test
    fun `bulk upload overflow uses active custom rectangular preset dimensions`() {
        val custom = CustomPinPreset(
            name = "Foto Custom",
            shape = PinShape.RECTANGLE,
            widthMm = 50f,
            heightMm = 70f,
            count = 4,
            gapMm = 6f
        )
        val page1 = PinPage(pins = List(1) { PinItem(shape = PinShape.RECTANGLE, diameterMm = 50f, heightMm = 70f) })
        val result = PinStudioViewModel.distributeImagesAcrossPages(
            pages = listOf(page1),
            currentPageIndex = 0,
            selectedPinId = page1.pins.first().id,
            imagePaths = listOf("/img/1.jpg", "/img/2.jpg"),
            preset = PinPreset.PIN_44_3X5,
            customPreset = custom
        )

        assertEquals(2, result.pages.size)
        assertEquals(4, result.pages[1].pins.size)
        assertEquals(PinShape.RECTANGLE, result.pages[1].pins[0].shape)
        assertEquals(50f, result.pages[1].pins[0].diameterMm, 0.001f)
        assertEquals(70f, result.pages[1].pins[0].heightMm, 0.001f)
        assertEquals("/img/2.jpg", result.pages[1].pins[0].imagePath)
    }
}
