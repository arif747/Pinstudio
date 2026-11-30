package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

private val StudioSwatchPalette = listOf(
    0xFFFFFFFF.toInt(), 0xFFF8FAFC.toInt(), 0xFF111827.toInt(), 0xFF475569.toInt(),
    0xFFEF4444.toInt(), 0xFFF97316.toInt(), 0xFFF59E0B.toInt(), 0xFFEAB308.toInt(),
    0xFF22C55E.toInt(), 0xFF16A34A.toInt(), 0xFF10B981.toInt(), 0xFF0D9488.toInt(),
    0xFF06B6D4.toInt(), 0xFF0284C7.toInt(), 0xFF2563EB.toInt(), 0xFF4F46E5.toInt(),
    0xFF7C3AED.toInt(), 0xFFA855F7.toInt(), 0xFFEC4899.toInt(), 0xFFF43F5E.toInt(),
    0xFFFEF3C7.toInt(), 0xFFD1FAE5.toInt(), 0xFFDBEAFE.toInt(), 0xFFFCE7F3.toInt()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    title: String,
    initialColorArgb: Int,
    onDismiss: () -> Unit,
    onColorSelected: (Int) -> Unit
) {
    var red by remember(initialColorArgb) { mutableIntStateOf(AndroidColor.red(initialColorArgb)) }
    var green by remember(initialColorArgb) { mutableIntStateOf(AndroidColor.green(initialColorArgb)) }
    var blue by remember(initialColorArgb) { mutableIntStateOf(AndroidColor.blue(initialColorArgb)) }

    val currentColorArgb = AndroidColor.rgb(red, green, blue)
    val hexString = remember(currentColorArgb) {
        String.format("#%06X", 0xFFFFFF and currentColorArgb)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(currentColorArgb))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text("Warna Aktif", style = MaterialTheme.typography.bodySmall)
                        Text(hexString, style = MaterialTheme.typography.labelLarge)
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioSwatchPalette.forEach { swatchArgb ->
                        val isSelected = swatchArgb == currentColorArgb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(swatchArgb))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable {
                                    red = AndroidColor.red(swatchArgb)
                                    green = AndroidColor.green(swatchArgb)
                                    blue = AndroidColor.blue(swatchArgb)
                                }
                        )
                    }
                }

                RgbChannelSlider("R", red, Color(0xFFEF4444)) { red = it }
                RgbChannelSlider("G", green, Color(0xFF22C55E)) { green = it }
                RgbChannelSlider("B", blue, Color(0xFF3B82F6)) { blue = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { onColorSelected(currentColorArgb) },
                modifier = Modifier.testTag("color_picker_apply")
            ) {
                Text("Pilih")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    trackColor: Color,
    onChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(20.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = trackColor,
                activeTrackColor = trackColor
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value.toString().padStart(3, ' '),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
fun ColorSwatchButton(
    colorArgb: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(colorArgb))
                .border(0.5.dp, Color(0x33000000), RoundedCornerShape(5.dp))
        )
    }
}
