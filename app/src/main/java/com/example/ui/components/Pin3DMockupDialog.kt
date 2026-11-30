package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PinBitmapCache
import com.example.model.GlobalBorderConfig
import com.example.model.PinItem
import com.example.model.PinShape
import com.example.render.PinRenderer
import kotlin.math.min

@Composable
fun Pin3DMockupDialog(
    pin: PinItem,
    pinNumber: Int,
    totalPins: Int,
    borderConfig: GlobalBorderConfig,
    bitmapCache: PinBitmapCache,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onPrevPin: () -> Unit,
    onNextPin: () -> Unit,
    onPanPhoto: (dxNorm: Float, dyNorm: Float) -> Unit,
    onZoomChange: (Float) -> Unit
) {
    val context = LocalContext.current
    val renderer = remember(context) { PinRenderer(context) }

    var showBackView by remember { mutableStateOf(false) }
    var showSafeGuide by remember { mutableStateOf(false) }
    val isRect = pin.shape == PinShape.RECTANGLE

    val rotationY by animateFloatAsState(
        targetValue = if (showBackView) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pinFlipRotation"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isRect) "Pratinjau Cetak Foto" else "Pratinjau Bentuk Pin 3D",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${if (isRect) "Kotak" else "Pin"} #$pinNumber dari $totalPins • Ukuran ${pin.dimensionLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_3d_preview")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup pratinjau")
                    }
                }

                // Interactive studio stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.1f)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFF1F5F9),
                                    Color(0xFFCBD5E1)
                                )
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val showingFront = rotationY <= 90f
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize(0.84f)
                            .graphicsLayer {
                                this.rotationY = rotationY
                                cameraDistance = 14f * density
                            }
                            .pointerInput(pin.id, showingFront) {
                                if (!showingFront) return@pointerInput
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val radius = (min(size.width, size.height) * 0.44f).coerceAtLeast(1f)
                                    onPanPhoto(dragAmount.x / radius, dragAmount.y / radius)
                                }
                            }
                    ) {
                        val faceRadius = min(size.width, size.height) * 0.44f
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val bmp = pin.imagePath?.let { bitmapCache.get(it) }
                        drawIntoCanvas { canvas ->
                            if (showingFront) {
                                if (isRect) {
                                    renderer.drawRealisticPhotoCardFront(
                                        canvas = canvas.nativeCanvas,
                                        cx = cx,
                                        cy = cy,
                                        maxWidthPx = size.width * 0.88f,
                                        maxHeightPx = size.height * 0.88f,
                                        pin = pin,
                                        borderConfig = borderConfig,
                                        bitmap = bmp,
                                        showSafeGuide = showSafeGuide
                                    )
                                } else {
                                    renderer.drawRealisticPinFront(
                                        canvas = canvas.nativeCanvas,
                                        cx = cx,
                                        cy = cy,
                                        faceRadiusPx = faceRadius,
                                        pin = pin,
                                        borderConfig = borderConfig,
                                        bitmap = bmp,
                                        showSafeGuide = showSafeGuide
                                    )
                                }
                            } else {
                                canvas.nativeCanvas.save()
                                canvas.nativeCanvas.scale(-1f, 1f, cx, cy)
                                if (isRect) {
                                    renderer.drawRealisticPhotoCardBack(
                                        canvas = canvas.nativeCanvas,
                                        cx = cx,
                                        cy = cy,
                                        maxWidthPx = size.width * 0.88f,
                                        maxHeightPx = size.height * 0.88f,
                                        pin = pin
                                    )
                                } else {
                                    renderer.drawRealisticPinBack(
                                        canvas = canvas.nativeCanvas,
                                        cx = cx,
                                        cy = cy,
                                        faceRadiusPx = faceRadius,
                                        diameterMm = pin.diameterMm
                                    )
                                }
                                canvas.nativeCanvas.restore()
                            }
                        }
                    }

                    // Cycle arrows on left/right
                    if (totalPins > 1) {
                        IconButton(
                            onClick = onPrevPin,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(4.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Item sebelumnya",
                                tint = Color(0xFF334155)
                            )
                        }
                        IconButton(
                            onClick = onNextPin,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(4.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Item berikutnya",
                                tint = Color(0xFF334155)
                            )
                        }
                    }
                }

                Text(
                    text = if (showBackView) {
                        if (isRect) {
                            "Bagian Belakang Kertas Foto (${pin.dimensionLabel})"
                        } else {
                            "Tampilan Belakang: Peniti baja & lipatan tepi pin ${pin.diameterMm.toInt()}mm"
                        }
                    } else {
                        "Geser foto langsung di atas pratinjau untuk mengatur posisi"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick controls row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { showBackView = !showBackView },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flip_pin_button")
                    ) {
                        Icon(
                            Icons.Default.FlipCameraAndroid,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                showBackView -> "Lihat Depan"
                                isRect -> "Balik Kertas"
                                else -> "Putar Peniti"
                            }
                        )
                    }

                    FilterChip(
                        selected = showSafeGuide,
                        onClick = { showSafeGuide = !showSafeGuide },
                        label = { Text("Garis Aman") }
                    )
                }

                if (!showBackView) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Zoom",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(44.dp)
                        )
                        Slider(
                            value = pin.zoom,
                            onValueChange = onZoomChange,
                            valueRange = 0.4f..3.0f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format("%.1fx", pin.zoom),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(40.dp)
                        )
                    }
                }

                Button(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("preview_3d_pick_photo")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            pin.imagePath != null -> "Ganti Desain Foto"
                            isRect -> "Unggah Foto ke Kotak Ini"
                            else -> "Unggah Desain ke Pin Ini"
                        }
                    )
                }
            }
        }
    }
}
