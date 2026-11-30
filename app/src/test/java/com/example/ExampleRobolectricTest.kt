package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.example.model.GlobalBorderConfig
import com.example.model.PinItem
import com.example.model.PinPreset
import com.example.render.PinRenderer
import com.example.render.PinSheetLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Pin Studio", appName)
    }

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
    fun `thick outer border grows strictly inward without expanding outer radius`() {
        val pxPerMm = 5f
        val outerRadiusPx = 22f * pxPerMm // 110px for 44mm pin

        val thin = PinRenderer.computeInwardBorderGeometry(outerRadiusPx, 1f, pxPerMm)!!
        val thick = PinRenderer.computeInwardBorderGeometry(outerRadiusPx, 6f, pxPerMm)!!

        // Outer boundary remains strictly fixed at outerRadiusPx regardless of thickness
        assertEquals(outerRadiusPx, thin.centerRadiusPx + thin.strokeWidthPx / 2f, 0.001f)
        assertEquals(outerRadiusPx, thick.centerRadiusPx + thick.strokeWidthPx / 2f, 0.001f)

        // Inner boundary moves strictly inward as thickness increases
        assertTrue(thick.innerRadiusPx < thin.innerRadiusPx)
        assertEquals(outerRadiusPx - (6f * pxPerMm), thick.innerRadiusPx, 0.001f)

        // Verify drawPin executes cleanly with custom border color and inward thickness
        val context = ApplicationProvider.getApplicationContext<Context>()
        val renderer = PinRenderer(context)
        val bmp = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        renderer.drawPin(
            canvas = canvas,
            cx = 150f,
            cy = 150f,
            widthPx = outerRadiusPx * 2f,
            heightPx = outerRadiusPx * 2f,
            pxPerMm = pxPerMm,
            pin = PinItem(diameterMm = 44f),
            borderConfig = GlobalBorderConfig(
                cutLineColorArgb = 0xFFDC2626.toInt(),
                cutLineWidthMm = 6f
            ),
            bitmap = null,
            isSelected = false,
            showPlaceholder = false,
            drawGuides = true
        )
    }

    @Test
    fun `empty pins hide borders during print export but keep borders in preview`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val renderer = PinRenderer(context)
        val dummyBitmap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)

        assertTrue(renderer.shouldDrawGuidesForPin(bitmap = null, hideGuidesOnEmptyPins = false))
        assertTrue(!renderer.shouldDrawGuidesForPin(bitmap = null, hideGuidesOnEmptyPins = true))
        assertTrue(renderer.shouldDrawGuidesForPin(bitmap = dummyBitmap, hideGuidesOnEmptyPins = true))
    }
}
