package com.example.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.withClip
import androidx.core.graphics.withSave
import com.example.model.GlobalBorderConfig
import com.example.model.PinFontOption
import com.example.model.PinItem
import com.example.model.PinShape
import com.example.model.SheetConstants
import com.example.model.TextLayerConfig
import kotlin.math.max
import kotlin.math.min

data class PlacedPin(
    val pin: PinItem,
    val centerXMm: Float,
    val centerYMm: Float,
    val widthMm: Float,
    val heightMm: Float,
    val radiusMm: Float = min(widthMm, heightMm) / 2f
)

data class InwardBorderGeometry(
    val centerRadiusPx: Float,
    val strokeWidthPx: Float,
    val outerRadiusPx: Float,
    val innerRadiusPx: Float
)

object PinSheetLayout {
    fun computeLayout(
        pins: List<PinItem>,
        gapMm: Float
    ): List<PlacedPin> {
        if (pins.isEmpty()) return emptyList()

        val usableWidth = SheetConstants.A4_WIDTH_MM - (SheetConstants.SHEET_MARGIN_MM * 2f)
        val rows = mutableListOf<MutableList<PinItem>>()
        var currentRow = mutableListOf<PinItem>()
        var currentRowWidth = 0f

        for (pin in pins) {
            val w = pin.effectiveWidthMm
            val needed = if (currentRow.isEmpty()) w else currentRowWidth + gapMm + w
            if (currentRow.isNotEmpty() && needed > usableWidth) {
                rows.add(currentRow)
                currentRow = mutableListOf(pin)
                currentRowWidth = w
            } else {
                currentRow.add(pin)
                currentRowWidth = needed
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
        }

        val totalHeight = rows.sumOf { row ->
            (row.maxOfOrNull { it.effectiveHeightMm } ?: 44f).toDouble()
        }.toFloat() + max(0, rows.size - 1) * gapMm

        val startY = if (totalHeight + SheetConstants.SHEET_MARGIN_MM * 2f < SheetConstants.A4_HEIGHT_MM) {
            (SheetConstants.A4_HEIGHT_MM - totalHeight) / 2f
        } else {
            SheetConstants.SHEET_MARGIN_MM
        }

        val placed = mutableListOf<PlacedPin>()
        var cursorY = startY
        for (row in rows) {
            val rowMaxHeight = row.maxOfOrNull { it.effectiveHeightMm } ?: 44f
            val rowWidth = row.sumOf { it.effectiveWidthMm.toDouble() }.toFloat() +
                max(0, row.size - 1) * gapMm
            var cursorX = (SheetConstants.A4_WIDTH_MM - rowWidth) / 2f
            val centerY = cursorY + rowMaxHeight / 2f

            for (pin in row) {
                val w = pin.effectiveWidthMm
                val h = pin.effectiveHeightMm
                placed.add(
                    PlacedPin(
                        pin = pin,
                        centerXMm = cursorX + (w / 2f),
                        centerYMm = centerY,
                        widthMm = w,
                        heightMm = h
                    )
                )
                cursorX += w + gapMm
            }
            cursorY += rowMaxHeight + gapMm
        }
        return placed
    }
}

class PinRenderer(private val context: Context) {

    companion object {
        fun computeInwardBorderGeometry(
            outerRadiusPx: Float,
            borderWidthMm: Float,
            pxPerMm: Float
        ): InwardBorderGeometry? {
            if (borderWidthMm <= 0f || outerRadiusPx <= 0f) return null
            val rawStrokePx = max(1.2f, borderWidthMm * pxPerMm)
            val clampedStrokePx = min(rawStrokePx, outerRadiusPx * 0.95f)
            val centerRadiusPx = outerRadiusPx - (clampedStrokePx / 2f)
            return InwardBorderGeometry(
                centerRadiusPx = centerRadiusPx,
                strokeWidthPx = clampedStrokePx,
                outerRadiusPx = outerRadiusPx,
                innerRadiusPx = outerRadiusPx - clampedStrokePx
            )
        }

        fun shouldDrawGuidesForPin(hasPhoto: Boolean, hideGuidesOnEmptyPins: Boolean): Boolean {
            return !hideGuidesOnEmptyPins || hasPhoto
        }
    }

    private val typefaceCache = mutableMapOf<PinFontOption, Typeface>()

    private fun getTypeface(option: PinFontOption): Typeface {
        return typefaceCache.getOrPut(option) { option.loadTypeface(context) }
    }

    fun shouldDrawGuidesForPin(bitmap: Bitmap?, hideGuidesOnEmptyPins: Boolean): Boolean {
        val hasPhoto = bitmap != null && !bitmap.isRecycled
        return shouldDrawGuidesForPin(hasPhoto = hasPhoto, hideGuidesOnEmptyPins = hideGuidesOnEmptyPins)
    }

    fun drawA4Sheet(
        canvas: Canvas,
        sheetWidthPx: Float,
        sheetHeightPx: Float,
        pins: List<PinItem>,
        borderConfig: GlobalBorderConfig,
        selectedPinId: String?,
        bitmapProvider: (String) -> Bitmap?,
        showPlaceholders: Boolean,
        showSelectionHighlight: Boolean,
        hideGuidesOnEmptyPins: Boolean = false
    ) {
        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, sheetWidthPx, sheetHeightPx, paperPaint)

        val pxPerMm = sheetWidthPx / SheetConstants.A4_WIDTH_MM
        val placedPins = PinSheetLayout.computeLayout(pins, borderConfig.gapMm)

        for (placed in placedPins) {
            val cx = placed.centerXMm * pxPerMm
            val cy = placed.centerYMm * pxPerMm
            val widthPx = placed.widthMm * pxPerMm
            val heightPx = placed.heightMm * pxPerMm
            val bitmap = placed.pin.imagePath?.let(bitmapProvider)

            drawPin(
                canvas = canvas,
                cx = cx,
                cy = cy,
                widthPx = widthPx,
                heightPx = heightPx,
                pxPerMm = pxPerMm,
                pin = placed.pin,
                borderConfig = borderConfig,
                bitmap = bitmap,
                isSelected = showSelectionHighlight && placed.pin.id == selectedPinId,
                showPlaceholder = showPlaceholders,
                drawGuides = shouldDrawGuidesForPin(bitmap, hideGuidesOnEmptyPins)
            )
        }
    }

    fun drawPin(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        widthPx: Float,
        heightPx: Float,
        pxPerMm: Float,
        pin: PinItem,
        borderConfig: GlobalBorderConfig,
        bitmap: Bitmap?,
        isSelected: Boolean,
        showPlaceholder: Boolean,
        drawGuides: Boolean
    ) {
        if (pin.shape == PinShape.RECTANGLE) {
            drawRectPhotoItem(
                canvas = canvas,
                cx = cx,
                cy = cy,
                halfW = widthPx / 2f,
                halfH = heightPx / 2f,
                pxPerMm = pxPerMm,
                pin = pin,
                borderConfig = borderConfig,
                bitmap = bitmap,
                isSelected = isSelected,
                showPlaceholder = showPlaceholder,
                drawGuides = drawGuides
            )
            return
        }

        val radiusPx = min(widthPx, heightPx) / 2f
        val bleedPx = if (borderConfig.borderless) 0.1f * pxPerMm else 0f
        val artworkRadius = radiusPx + bleedPx

        val clipPath = Path().apply {
            addCircle(cx, cy, artworkRadius, Path.Direction.CW)
        }

        canvas.withClip(clipPath) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pin.backgroundColorArgb
                style = Paint.Style.FILL
            }
            drawCircle(cx, cy, artworkRadius, bgPaint)

            if (bitmap != null && !bitmap.isRecycled) {
                drawAdjustedBitmap(
                    canvas = this,
                    bitmap = bitmap,
                    cx = cx,
                    cy = cy,
                    halfW = artworkRadius,
                    halfH = artworkRadius,
                    zoom = pin.zoom,
                    brightness = pin.brightness,
                    offsetX = pin.offsetX,
                    offsetY = pin.offsetY
                )
            } else if (showPlaceholder) {
                drawEmptyPlaceholder(this, cx, cy, radiusPx, pin.dimensionLabel)
            }

            val safeRadius = radiusPx * SheetConstants.SAFE_FACE_RATIO
            drawTextLayers(this, cx, cy, safeRadius, pxPerMm, pin)
        }

        if (drawGuides) {
            computeInwardBorderGeometry(
                outerRadiusPx = artworkRadius,
                borderWidthMm = borderConfig.cutLineWidthMm,
                pxPerMm = pxPerMm
            )?.let { geom ->
                val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.cutLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = geom.strokeWidthPx
                }
                canvas.drawCircle(cx, cy, geom.centerRadiusPx, cutPaint)
            }

            if (borderConfig.safeLineWidthMm > 0f) {
                val safePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.safeLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = max(1f, borderConfig.safeLineWidthMm * pxPerMm)
                }
                canvas.drawCircle(cx, cy, radiusPx * SheetConstants.SAFE_FACE_RATIO, safePaint)
            }
        }

        if (isSelected) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF059669.toInt()
                style = Paint.Style.STROKE
                strokeWidth = max(3f, 0.9f * pxPerMm)
            }
            canvas.drawCircle(cx, cy, radiusPx + max(4f, 1.4f * pxPerMm), haloPaint)

            val outerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33059669
                style = Paint.Style.STROKE
                strokeWidth = max(8f, 2.6f * pxPerMm)
            }
            canvas.drawCircle(cx, cy, radiusPx + max(4f, 1.4f * pxPerMm), outerGlow)
        }
    }

    private fun drawRectPhotoItem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        halfW: Float,
        halfH: Float,
        pxPerMm: Float,
        pin: PinItem,
        borderConfig: GlobalBorderConfig,
        bitmap: Bitmap?,
        isSelected: Boolean,
        showPlaceholder: Boolean,
        drawGuides: Boolean
    ) {
        val bleedPx = if (borderConfig.borderless) 0.1f * pxPerMm else 0f
        val artHalfW = halfW + bleedPx
        val artHalfH = halfH + bleedPx
        val artRect = RectF(cx - artHalfW, cy - artHalfH, cx + artHalfW, cy + artHalfH)
        val minArtHalf = min(artHalfW, artHalfH)
        val safeInset = min(halfW, halfH) * 0.12f

        val clipPath = Path().apply {
            addRect(artRect, Path.Direction.CW)
        }

        canvas.withClip(clipPath) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pin.backgroundColorArgb
                style = Paint.Style.FILL
            }
            drawRect(artRect, bgPaint)

            if (bitmap != null && !bitmap.isRecycled) {
                drawAdjustedBitmap(
                    canvas = this,
                    bitmap = bitmap,
                    cx = cx,
                    cy = cy,
                    halfW = artHalfW,
                    halfH = artHalfH,
                    zoom = pin.zoom,
                    brightness = pin.brightness,
                    offsetX = pin.offsetX,
                    offsetY = pin.offsetY
                )
            } else if (showPlaceholder) {
                drawEmptyPlaceholder(this, cx, cy, min(halfW, halfH), pin.dimensionLabel)
            }

            val safeRect = RectF(
                cx - halfW + safeInset,
                cy - halfH + safeInset,
                cx + halfW - safeInset,
                cy + halfH - safeInset
            )
            drawRectTextLayers(this, cx, cy, safeRect, pxPerMm, pin)
        }

        if (drawGuides) {
            computeInwardBorderGeometry(
                outerRadiusPx = minArtHalf,
                borderWidthMm = borderConfig.cutLineWidthMm,
                pxPerMm = pxPerMm
            )?.let { geom ->
                val halfStroke = geom.strokeWidthPx / 2f
                val strokeRect = RectF(
                    artRect.left + halfStroke,
                    artRect.top + halfStroke,
                    artRect.right - halfStroke,
                    artRect.bottom - halfStroke
                )
                val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.cutLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = geom.strokeWidthPx
                }
                canvas.drawRect(strokeRect, cutPaint)
            }

            if (borderConfig.safeLineWidthMm > 0f) {
                val safeRect = RectF(
                    cx - halfW + safeInset,
                    cy - halfH + safeInset,
                    cx + halfW - safeInset,
                    cy + halfH - safeInset
                )
                val safePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.safeLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = max(1f, borderConfig.safeLineWidthMm * pxPerMm)
                }
                canvas.drawRect(safeRect, safePaint)
            }
        }

        if (isSelected) {
            val pad = max(4f, 1.4f * pxPerMm)
            val corner = max(4f, 1.6f * pxPerMm)
            val selRect = RectF(cx - halfW - pad, cy - halfH - pad, cx + halfW + pad, cy + halfH + pad)
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF059669.toInt()
                style = Paint.Style.STROKE
                strokeWidth = max(3f, 0.9f * pxPerMm)
            }
            canvas.drawRoundRect(selRect, corner, corner, haloPaint)

            val outerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33059669
                style = Paint.Style.STROKE
                strokeWidth = max(8f, 2.6f * pxPerMm)
            }
            canvas.drawRoundRect(selRect, corner, corner, outerGlow)
        }
    }

    private fun drawAdjustedBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        cx: Float,
        cy: Float,
        halfW: Float,
        halfH: Float,
        zoom: Float,
        brightness: Float,
        offsetX: Float,
        offsetY: Float
    ) {
        val targetW = halfW * 2f
        val targetH = halfH * 2f
        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
        val baseScale = max(targetW / bmpW, targetH / bmpH)
        val finalScale = baseScale * zoom.coerceIn(0.3f, 4.0f)

        val drawW = bmpW * finalScale
        val drawH = bmpH * finalScale
        val shiftX = offsetX * halfW
        val shiftY = offsetY * halfH

        val left = cx - (drawW / 2f) + shiftX
        val top = cy - (drawH / 2f) + shiftY
        val dst = RectF(left, top, left + drawW, top + drawH)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (brightness != 0f) {
            val delta = brightness.coerceIn(-0.8f, 0.8f) * 255f
            val cm = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, delta,
                    0f, 1f, 0f, 0f, delta,
                    0f, 0f, 1f, 0f, delta,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        canvas.drawBitmap(bitmap, null, dst, paint)
    }

    private fun drawEmptyPlaceholder(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        minHalfPx: Float,
        dimensionLabel: String
    ) {
        val labelSizePx = (minHalfPx * 0.22f).coerceIn(8f, 40f)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = labelSizePx
            typeface = getTypeface(PinFontOption.JETBRAINS_MONO)
            textAlign = Paint.Align.CENTER
        }
        val iconRadius = minHalfPx * 0.16f
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, minHalfPx * 0.03f)
        }
        val boxW = iconRadius * 1.9f
        val boxH = iconRadius * 1.35f
        val iconCy = cy - labelSizePx * 0.65f
        val camRect = RectF(cx - boxW / 2f, iconCy - boxH / 2f, cx + boxW / 2f, iconCy + boxH / 2f)
        canvas.drawRoundRect(camRect, iconRadius * 0.25f, iconRadius * 0.25f, iconPaint)
        canvas.drawCircle(cx, iconCy, iconRadius * 0.36f, iconPaint)

        canvas.drawText(dimensionLabel, cx, cy + labelSizePx * 0.85f, labelPaint)
    }

    private fun drawTextLayers(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        safeRadius: Float,
        pxPerMm: Float,
        pin: PinItem
    ) {
        if (pin.topText.text.isNotBlank()) {
            drawCurvedTopText(canvas, cx, cy, safeRadius, pxPerMm, pin.topText)
        }
        if (pin.centerText.text.isNotBlank()) {
            drawStraightCenterText(canvas, cx, cy, pxPerMm, pin.centerText)
        }
        if (pin.bottomText.text.isNotBlank()) {
            drawCurvedBottomText(canvas, cx, cy, safeRadius, pxPerMm, pin.bottomText)
        }
    }

    private fun drawRectTextLayers(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        safeRect: RectF,
        pxPerMm: Float,
        pin: PinItem
    ) {
        if (pin.topText.text.isNotBlank()) {
            val textPx = max(4f, (pin.topText.fontSizeSp * 0.36f) * pxPerMm)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pin.topText.colorArgb
                textSize = textPx
                typeface = getTypeface(pin.topText.font)
                textAlign = Paint.Align.CENTER
            }
            val fm = paint.fontMetrics
            canvas.drawText(pin.topText.text, cx, safeRect.top - fm.ascent, paint)
        }
        if (pin.centerText.text.isNotBlank()) {
            drawStraightCenterText(canvas, cx, cy, pxPerMm, pin.centerText)
        }
        if (pin.bottomText.text.isNotBlank()) {
            val textPx = max(4f, (pin.bottomText.fontSizeSp * 0.36f) * pxPerMm)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pin.bottomText.colorArgb
                textSize = textPx
                typeface = getTypeface(pin.bottomText.font)
                textAlign = Paint.Align.CENTER
            }
            val fm = paint.fontMetrics
            canvas.drawText(pin.bottomText.text, cx, safeRect.bottom - fm.descent, paint)
        }
    }

    private fun drawCurvedTopText(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        safeRadius: Float,
        pxPerMm: Float,
        layer: TextLayerConfig
    ) {
        val textPx = (layer.fontSizeSp * 0.36f) * pxPerMm
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.colorArgb
            textSize = max(4f, textPx)
            typeface = getTypeface(layer.font)
            textAlign = Paint.Align.CENTER
        }
        val arcR = (safeRadius - textPx * 0.45f).coerceAtLeast(safeRadius * 0.45f)
        val oval = RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
        val path = Path().apply {
            addArc(oval, 180f, 180f)
        }
        canvas.drawTextOnPath(layer.text, path, 0f, textPx * 0.35f, paint)
    }

    private fun drawCurvedBottomText(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        safeRadius: Float,
        pxPerMm: Float,
        layer: TextLayerConfig
    ) {
        val textPx = (layer.fontSizeSp * 0.36f) * pxPerMm
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.colorArgb
            textSize = max(4f, textPx)
            typeface = getTypeface(layer.font)
            textAlign = Paint.Align.CENTER
        }
        val arcR = (safeRadius - textPx * 0.15f).coerceAtLeast(safeRadius * 0.50f)
        val oval = RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
        val path = Path().apply {
            addArc(oval, 180f, -180f)
        }
        canvas.drawTextOnPath(layer.text, path, 0f, -textPx * 0.12f, paint)
    }

    private fun drawStraightCenterText(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        pxPerMm: Float,
        layer: TextLayerConfig
    ) {
        val textPx = (layer.fontSizeSp * 0.36f) * pxPerMm
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.colorArgb
            textSize = max(4f, textPx)
            typeface = getTypeface(layer.font)
            textAlign = Paint.Align.CENTER
        }
        val lines = layer.text.split("\n")
        val lineHeight = paint.fontSpacing
        val totalHeight = lines.size * lineHeight
        val fm = paint.fontMetrics
        val startY = cy - (totalHeight / 2f) - fm.ascent - (lineHeight - (fm.descent - fm.ascent)) / 2f
        lines.forEachIndexed { index, line ->
            canvas.drawText(line, cx, startY + index * lineHeight, paint)
        }
    }

    /**
     * Draws a realistic physical button pin (front view) with metallic bevel,
     * convex shading, glossy acrylic highlight, and optional safe-zone guide.
     */
    fun drawRealisticPinFront(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        faceRadiusPx: Float,
        pin: PinItem,
        borderConfig: GlobalBorderConfig,
        bitmap: Bitmap?,
        showSafeGuide: Boolean
    ) {
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx + faceRadiusPx * 0.04f,
                cy + faceRadiusPx * 0.08f,
                faceRadiusPx * 1.12f,
                intArrayOf(0x550F172A, 0x220F172A, 0x000F172A),
                floatArrayOf(0.75f, 0.90f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx + faceRadiusPx * 0.04f, cy + faceRadiusPx * 0.08f, faceRadiusPx * 1.12f, shadowPaint)

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - faceRadiusPx, cy - faceRadiusPx,
                cx + faceRadiusPx, cy + faceRadiusPx,
                intArrayOf(0xFFE2E8F0.toInt(), 0xFF94A3B8.toInt(), 0xFFCBD5E1.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, faceRadiusPx * 1.025f, rimPaint)

        val fullArtworkRadius = faceRadiusPx / SheetConstants.SAFE_FACE_RATIO
        val pxPerMm = (fullArtworkRadius * 2f) / pin.effectiveWidthMm.coerceAtLeast(15f)

        val faceClip = Path().apply { addCircle(cx, cy, faceRadiusPx, Path.Direction.CW) }
        canvas.withClip(faceClip) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pin.backgroundColorArgb
                style = Paint.Style.FILL
            }
            drawCircle(cx, cy, faceRadiusPx, bgPaint)

            if (bitmap != null && !bitmap.isRecycled) {
                drawAdjustedBitmap(
                    canvas = this,
                    bitmap = bitmap,
                    cx = cx,
                    cy = cy,
                    halfW = fullArtworkRadius,
                    halfH = fullArtworkRadius,
                    zoom = pin.zoom,
                    brightness = pin.brightness,
                    offsetX = pin.offsetX,
                    offsetY = pin.offsetY
                )
            } else {
                drawEmptyPlaceholder(this, cx, cy, faceRadiusPx, pin.dimensionLabel)
            }

            drawTextLayers(this, cx, cy, faceRadiusPx, pxPerMm, pin)

            computeInwardBorderGeometry(
                outerRadiusPx = fullArtworkRadius,
                borderWidthMm = borderConfig.cutLineWidthMm,
                pxPerMm = pxPerMm
            )?.let { geom ->
                val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.cutLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = geom.strokeWidthPx
                }
                drawCircle(cx, cy, geom.centerRadiusPx, cutPaint)
            }

            val domeVignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, faceRadiusPx,
                    intArrayOf(0x00000000, 0x00000000, 0x26000000, 0x55000000),
                    floatArrayOf(0f, 0.72f, 0.92f, 1.0f),
                    Shader.TileMode.CLAMP
                )
            }
            drawCircle(cx, cy, faceRadiusPx, domeVignette)

            canvas.withSave {
                val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx - faceRadiusPx * 0.6f, cy - faceRadiusPx * 0.9f,
                        cx + faceRadiusPx * 0.2f, cy + faceRadiusPx * 0.1f,
                        intArrayOf(0x66FFFFFF, 0x18FFFFFF, 0x00FFFFFF),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                val glossOval = RectF(
                    cx - faceRadiusPx * 0.85f,
                    cy - faceRadiusPx * 0.94f,
                    cx + faceRadiusPx * 0.55f,
                    cy + faceRadiusPx * 0.05f
                )
                drawOval(glossOval, glossPaint)
            }

            if (showSafeGuide) {
                val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.safeLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                drawCircle(cx, cy, faceRadiusPx * 0.97f, guidePaint)
            }
        }
    }

    /**
     * Draws a realistic physical photo print card (Kotak Custom) preserving exact mm aspect ratio.
     */
    fun drawRealisticPhotoCardFront(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        maxWidthPx: Float,
        maxHeightPx: Float,
        pin: PinItem,
        borderConfig: GlobalBorderConfig,
        bitmap: Bitmap?,
        showSafeGuide: Boolean
    ) {
        val wMm = pin.effectiveWidthMm
        val hMm = pin.effectiveHeightMm
        val pxPerMm = min(maxWidthPx / wMm, maxHeightPx / hMm)
        val halfW = (wMm * pxPerMm) / 2f
        val halfH = (hMm * pxPerMm) / 2f

        val cardRect = RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH)

        // Realistic soft drop shadow beneath glossy photo paper
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x3A0F172A
            setShadowLayer(max(8f, min(halfW, halfH) * 0.10f), 4f, 10f, 0x4D0F172A)
        }
        canvas.drawRect(cardRect, shadowPaint)

        val clipPath = Path().apply { addRect(cardRect, Path.Direction.CW) }
        canvas.withClip(clipPath) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pin.backgroundColorArgb
                style = Paint.Style.FILL
            }
            drawRect(cardRect, bgPaint)

            if (bitmap != null && !bitmap.isRecycled) {
                drawAdjustedBitmap(
                    canvas = this,
                    bitmap = bitmap,
                    cx = cx,
                    cy = cy,
                    halfW = halfW,
                    halfH = halfH,
                    zoom = pin.zoom,
                    brightness = pin.brightness,
                    offsetX = pin.offsetX,
                    offsetY = pin.offsetY
                )
            } else {
                drawEmptyPlaceholder(this, cx, cy, min(halfW, halfH), pin.dimensionLabel)
            }

            val safeInset = min(halfW, halfH) * 0.12f
            val safeRect = RectF(
                cx - halfW + safeInset,
                cy - halfH + safeInset,
                cx + halfW - safeInset,
                cy + halfH - safeInset
            )
            drawRectTextLayers(this, cx, cy, safeRect, pxPerMm, pin)

            computeInwardBorderGeometry(
                outerRadiusPx = min(halfW, halfH),
                borderWidthMm = borderConfig.cutLineWidthMm,
                pxPerMm = pxPerMm
            )?.let { geom ->
                val halfStroke = geom.strokeWidthPx / 2f
                val strokeRect = RectF(
                    cardRect.left + halfStroke,
                    cardRect.top + halfStroke,
                    cardRect.right - halfStroke,
                    cardRect.bottom - halfStroke
                )
                val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.cutLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = geom.strokeWidthPx
                }
                drawRect(strokeRect, cutPaint)
            }

            // Subtle glossy photo paper sheen diagonal highlight
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cardRect.left, cardRect.top,
                    cardRect.right * 0.7f, cardRect.bottom * 0.55f,
                    intArrayOf(0x38FFFFFF, 0x0CFFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            drawRect(cardRect, sheenPaint)

            if (showSafeGuide) {
                val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderConfig.safeLineColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                drawRect(safeRect, guidePaint)
            }
        }
    }

    /**
     * Draws the back of a printed rectangular photo paper with dimension stamp.
     */
    fun drawRealisticPhotoCardBack(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        maxWidthPx: Float,
        maxHeightPx: Float,
        pin: PinItem
    ) {
        val wMm = pin.effectiveWidthMm
        val hMm = pin.effectiveHeightMm
        val pxPerMm = min(maxWidthPx / wMm, maxHeightPx / hMm)
        val halfW = (wMm * pxPerMm) / 2f
        val halfH = (hMm * pxPerMm) / 2f
        val cardRect = RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x330F172A
            setShadowLayer(max(8f, min(halfW, halfH) * 0.10f), 4f, 10f, 0x440F172A)
        }
        canvas.drawRect(cardRect, shadowPaint)

        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top,
                cardRect.right, cardRect.bottom,
                intArrayOf(0xFFFDFCFB.toInt(), 0xFFF1F5F9.toInt(), 0xFFE2E8F0.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cardRect, paperPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(cardRect, borderPaint)

        val minHalf = min(halfW, halfH)
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF64748B.toInt()
            textSize = (minHalf * 0.16f).coerceIn(10f, 28f)
            typeface = getTypeface(PinFontOption.JETBRAINS_MONO)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("PHOTO PAPER", cx, cy - stampPaint.textSize * 0.4f, stampPaint)
        canvas.drawText(pin.dimensionLabel.uppercase(), cx, cy + stampPaint.textSize * 1.1f, stampPaint)
    }

    /**
     * Draws the realistic back view of a button pin (metal shell + safety pin / peniti clasp).
     */
    fun drawRealisticPinBack(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        faceRadiusPx: Float,
        diameterMm: Float
    ) {
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx + faceRadiusPx * 0.04f,
                cy + faceRadiusPx * 0.08f,
                faceRadiusPx * 1.10f,
                intArrayOf(0x500F172A, 0x1A0F172A, 0x000F172A),
                floatArrayOf(0.75f, 0.90f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx + faceRadiusPx * 0.04f, cy + faceRadiusPx * 0.08f, faceRadiusPx * 1.10f, shadowPaint)

        val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - faceRadiusPx, cy - faceRadiusPx,
                cx + faceRadiusPx, cy + faceRadiusPx,
                intArrayOf(0xFFF1F5F9.toInt(), 0xFF94A3B8.toInt(), 0xFFE2E8F0.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, faceRadiusPx, lipPaint)

        val innerR = faceRadiusPx * 0.86f
        val backPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, innerR,
                intArrayOf(0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt(), 0xFFCBD5E1.toInt()),
                floatArrayOf(0f, 0.82f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, innerR, backPaint)

        val crimpRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF64748B.toInt()
            style = Paint.Style.STROKE
            strokeWidth = max(2f, faceRadiusPx * 0.025f)
        }
        canvas.drawCircle(cx, cy, innerR, crimpRing)

        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = faceRadiusPx * 0.14f
            typeface = getTypeface(PinFontOption.JETBRAINS_MONO)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("PIN ${diameterMm.toInt()}MM", cx, cy + faceRadiusPx * 0.56f, stampPaint)

        val pinLeft = cx - faceRadiusPx * 0.62f
        val pinRight = cx + faceRadiusPx * 0.62f
        val barY = cy - faceRadiusPx * 0.04f

        val wireShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x440F172A
            style = Paint.Style.STROKE
            strokeWidth = max(4f, faceRadiusPx * 0.045f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(pinLeft, barY + 6f, pinRight, barY + 6f, wireShadow)

        val steelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pinLeft, barY - 20f, pinRight, barY + 20f,
                intArrayOf(0xFFCBD5E1.toInt(), 0xFF64748B.toInt(), 0xFFF8FAFC.toInt(), 0xFF475569.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.STROKE
            strokeWidth = max(4f, faceRadiusPx * 0.042f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(pinLeft + faceRadiusPx * 0.10f, barY - faceRadiusPx * 0.11f, pinRight - faceRadiusPx * 0.12f, barY - faceRadiusPx * 0.11f, steelPaint)
        canvas.drawLine(pinLeft + faceRadiusPx * 0.08f, barY + faceRadiusPx * 0.07f, pinRight - faceRadiusPx * 0.10f, barY + faceRadiusPx * 0.07f, steelPaint)

        val coilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF475569.toInt()
            style = Paint.Style.STROKE
            strokeWidth = max(4f, faceRadiusPx * 0.045f)
        }
        canvas.drawCircle(pinLeft + faceRadiusPx * 0.08f, barY - faceRadiusPx * 0.02f, faceRadiusPx * 0.09f, coilPaint)

        val claspPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            style = Paint.Style.FILL
        }
        val claspRect = RectF(
            pinRight - faceRadiusPx * 0.18f,
            barY - faceRadiusPx * 0.16f,
            pinRight,
            barY + faceRadiusPx * 0.14f
        )
        canvas.drawRoundRect(claspRect, faceRadiusPx * 0.05f, faceRadiusPx * 0.05f, claspPaint)
        canvas.drawRoundRect(claspRect, faceRadiusPx * 0.05f, faceRadiusPx * 0.05f, crimpRing)
    }
}
