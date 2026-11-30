package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PinBitmapCache
import com.example.model.GlobalBorderConfig
import com.example.model.PinItem
import com.example.model.PinShape
import com.example.model.PreviewZoomMode
import com.example.model.SheetConstants
import com.example.render.PinRenderer
import com.example.render.PinSheetLayout
import com.example.ui.theme.ActionBlue
import com.example.ui.theme.StudioSlate
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun A4SheetPreviewPane(
    pins: List<PinItem>,
    borderConfig: GlobalBorderConfig,
    selectedPinId: String?,
    zoomMode: PreviewZoomMode,
    bitmapCache: PinBitmapCache,
    onZoomModeChange: (PreviewZoomMode) -> Unit,
    onSelectPin: (String) -> Unit,
    onOpen3DPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember(context) { PinRenderer(context) }

    var panX by remember(zoomMode) { mutableFloatStateOf(0f) }
    var panY by remember(zoomMode) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        // Top preview toolbar: FIT SCREEN / FULL + 3D/Foto preview
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val narrowToolbar = maxWidth < 310.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (narrowToolbar) 6.dp else 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(if (narrowToolbar) 4.dp else 6.dp)) {
                        FilledTonalButton(
                            onClick = { onZoomModeChange(PreviewZoomMode.FULL_100) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (zoomMode == PreviewZoomMode.FULL_100) ActionBlue else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (zoomMode == PreviewZoomMode.FULL_100) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = if (narrowToolbar) 7.dp else 10.dp,
                                vertical = 6.dp
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("zoom_full_button")
                        ) {
                            Icon(Icons.Default.Fullscreen, contentDescription = "Zoom Full", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("FULL", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = { onZoomModeChange(PreviewZoomMode.FIT_SCREEN) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (zoomMode == PreviewZoomMode.FIT_SCREEN) StudioSlate else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (zoomMode == PreviewZoomMode.FIT_SCREEN) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = if (narrowToolbar) 7.dp else 10.dp,
                                vertical = 6.dp
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("zoom_fit_button")
                        ) {
                            Icon(Icons.Default.AspectRatio, contentDescription = "Fit Screen", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("FIT", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }

                    FilledTonalButton(
                        onClick = onOpen3DPreview,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = if (narrowToolbar) 8.dp else 12.dp,
                            vertical = 6.dp
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("open_3d_preview_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = "Pratinjau 3D", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (narrowToolbar) "3D" else "Pratinjau 3D",
                            style = if (narrowToolbar) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // A4 Paper Stage
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val availW = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
            val availH = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
            val a4Ratio = SheetConstants.A4_WIDTH_MM / SheetConstants.A4_HEIGHT_MM

            val fitW: Float
            val fitH: Float
            if (availW / availH > a4Ratio) {
                fitH = availH
                fitW = fitH * a4Ratio
            } else {
                fitW = availW
                fitH = fitW / a4Ratio
            }

            val scaleFactor = if (zoomMode == PreviewZoomMode.FULL_100) 1.75f else 1f
            val paperWidthDp = with(density) { fitW.toDp() }
            val paperHeightDp = with(density) { fitH.toDp() }

            val maxPanX = (fitW * (scaleFactor - 1f)) / 2f + 40f
            val maxPanY = (fitH * (scaleFactor - 1f)) / 2f + 40f

            val placedPins = remember(pins, borderConfig.gapMm) {
                PinSheetLayout.computeLayout(pins, borderConfig.gapMm)
            }

            Box(
                modifier = Modifier
                    .size(paperWidthDp, paperHeightDp)
                    .graphicsLayer {
                        scaleX = scaleFactor
                        scaleY = scaleFactor
                        translationX = panX
                        translationY = panY
                    }
                    .shadow(8.dp, RoundedCornerShape(4.dp))
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
                    .pointerInput(zoomMode) {
                        if (zoomMode == PreviewZoomMode.FULL_100) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                panX = (panX + dragAmount.x).coerceIn(-maxPanX, maxPanX)
                                panY = (panY + dragAmount.y).coerceIn(-maxPanY, maxPanY)
                            }
                        }
                    }
                    .pointerInput(placedPins, fitW) {
                        detectTapGestures { tapOffset: Offset ->
                            val pxPerMm = size.width.toFloat() / SheetConstants.A4_WIDTH_MM
                            val hit = placedPins.firstOrNull { placed ->
                                val cx = placed.centerXMm * pxPerMm
                                val cy = placed.centerYMm * pxPerMm
                                if (placed.pin.shape == PinShape.RECTANGLE) {
                                    val hw = (placed.widthMm * pxPerMm) / 2f
                                    val hh = (placed.heightMm * pxPerMm) / 2f
                                    abs(tapOffset.x - cx) <= hw * 1.05f && abs(tapOffset.y - cy) <= hh * 1.05f
                                } else {
                                    val r = placed.radiusMm * pxPerMm
                                    hypot(tapOffset.x - cx, tapOffset.y - cy) <= r * 1.08f
                                }
                            }
                            if (hit != null) {
                                onSelectPin(hit.pin.id)
                            }
                        }
                    }
                    .testTag("a4_sheet_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        renderer.drawA4Sheet(
                            canvas = canvas.nativeCanvas,
                            sheetWidthPx = size.width,
                            sheetHeightPx = size.height,
                            pins = pins,
                            borderConfig = borderConfig,
                            selectedPinId = selectedPinId,
                            bitmapProvider = { path -> bitmapCache.get(path) },
                            showPlaceholders = true,
                            showSelectionHighlight = true
                        )
                    }
                }
            }

            // Bottom subtle info pill
            Surface(
                color = Color(0xCC0F172A),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
            ) {
                val selIdx = pins.indexOfFirst { it.id == selectedPinId }
                val info = if (selIdx >= 0) {
                    val item = pins[selIdx]
                    val kind = if (item.shape == PinShape.RECTANGLE) "Kotak" else "Pin"
                    "A4 (210x297mm) • ${pins.size} Slot • $kind #${selIdx + 1} (${item.dimensionLabel})"
                } else {
                    "A4 (210x297mm) • ${pins.size} Slot • Ketuk item untuk edit"
                }
                Text(
                    text = info,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
