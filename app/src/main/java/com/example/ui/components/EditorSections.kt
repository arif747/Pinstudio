package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CustomPinPreset
import com.example.model.GlobalBorderConfig
import com.example.model.PinFontOption
import com.example.model.PinItem
import com.example.model.PinPreset
import com.example.model.PinShape
import com.example.model.TextLayerConfig
import com.example.ui.theme.ActionBlue
import com.example.ui.theme.ActionCoral
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionPurple
import com.example.ui.theme.BorderlessAmberBg
import com.example.ui.theme.BorderlessAmberText
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSlate

@Composable
fun StudioSectionCard(
    title: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 10.dp else 14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(thickness = 2.dp, color = StudioEmerald)
            content()
        }
    }
}

@Composable
fun PresetSectionCard(
    selectedPreset: PinPreset,
    customPresets: List<CustomPinPreset>,
    selectedCustomPresetId: String?,
    activePresetLabel: String,
    onApplyPreset: (PinPreset) -> Unit,
    onApplyCustomPreset: (CustomPinPreset) -> Unit,
    onAddCustomPreset: (name: String, shape: PinShape, widthMm: Float, heightMm: Float, count: Int, gapMm: Float) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onAddManualPin: (PinShape, Float, Float) -> Unit,
    compactSidebar: Boolean = false
) {
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var showAddPresetDialog by remember { mutableStateOf(false) }
    var manualShape by remember { mutableStateOf(PinShape.CIRCLE) }
    var manualWidthText by remember { mutableStateOf("44") }
    var manualHeightText by remember { mutableStateOf("60") }

    StudioSectionCard(title = "1. PRESET & TAMBAH", compact = compactSidebar) {
        Text("Pilih Formasi Cepat", style = MaterialTheme.typography.bodySmall)

        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .clickable { presetMenuExpanded = true }
                    .padding(horizontal = 12.dp)
                    .testTag("preset_dropdown_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = activePresetLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Pilih formasi")
            }

            DropdownMenu(
                expanded = presetMenuExpanded,
                onDismissRequest = { presetMenuExpanded = false }
            ) {
                if (customPresets.isNotEmpty()) {
                    customPresets.forEach { custom ->
                        val isActive = custom.id == selectedCustomPresetId
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = custom.displayLabel,
                                    color = if (isActive) StudioEmerald else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isActive) Icons.Default.Check else if (custom.shape == PinShape.RECTANGLE) Icons.Default.CropSquare else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isActive) StudioEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { onDeleteCustomPreset(custom.id) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("delete_custom_preset_${custom.id}")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Hapus preset",
                                        tint = ActionCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                presetMenuExpanded = false
                                onApplyCustomPreset(custom)
                            }
                        )
                    }
                    HorizontalDivider()
                }

                PinPreset.entries.forEach { preset ->
                    val isActive = selectedCustomPresetId == null && preset == selectedPreset
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = preset.label,
                                color = if (isActive) StudioEmerald else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (preset.shape == PinShape.RECTANGLE) Icons.Default.CropSquare else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isActive) StudioEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            presetMenuExpanded = false
                            onApplyPreset(preset)
                        }
                    )
                }
            }
        }

        OutlinedButton(
            onClick = { showAddPresetDialog = true },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("add_preset_button")
        ) {
            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (compactSidebar) "Add Preset" else "Add Preset Ukuran Custom",
                maxLines = 1
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

        Text("Tambah Manual (mm)", style = MaterialTheme.typography.bodySmall)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = manualShape == PinShape.CIRCLE,
                onClick = { manualShape = PinShape.CIRCLE },
                label = { Text("Bulat", maxLines = 1) },
                leadingIcon = {
                    Icon(Icons.Default.RadioButtonUnchecked, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_shape_circle")
            )
            FilterChip(
                selected = manualShape == PinShape.RECTANGLE,
                onClick = {
                    manualShape = PinShape.RECTANGLE
                    if (manualWidthText == "44") manualWidthText = "40"
                },
                label = { Text("Kotak", maxLines = 1) },
                leadingIcon = {
                    Icon(Icons.Default.CropSquare, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_shape_rectangle")
            )
        }

        if (manualShape == PinShape.CIRCLE) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = manualWidthText,
                    onValueChange = { input ->
                        manualWidthText = input.filter { it.isDigit() || it == '.' }.take(5)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Diameter") },
                    placeholder = { Text("44") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_pin_size_input")
                )

                Button(
                    onClick = {
                        val mm = manualWidthText.toFloatOrNull() ?: 44f
                        onAddManualPin(PinShape.CIRCLE, mm, mm)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ActionPurple),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    modifier = Modifier
                        .width(if (compactSidebar) 44.dp else 56.dp)
                        .height(52.dp)
                        .testTag("add_manual_pin_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah pin")
                }
            }
        } else {
            if (compactSidebar) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = manualWidthText,
                        onValueChange = { input ->
                            manualWidthText = input.filter { it.isDigit() || it == '.' }.take(5)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("L (mm)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_pin_size_input")
                    )
                    OutlinedTextField(
                        value = manualHeightText,
                        onValueChange = { input ->
                            manualHeightText = input.filter { it.isDigit() || it == '.' }.take(5)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("T (mm)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_pin_height_input")
                    )
                }
                Button(
                    onClick = {
                        val w = manualWidthText.toFloatOrNull() ?: 40f
                        val h = manualHeightText.toFloatOrNull() ?: 60f
                        onAddManualPin(PinShape.RECTANGLE, w, h)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ActionPurple),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("add_manual_pin_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah Kotak", maxLines = 1)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = manualWidthText,
                        onValueChange = { input ->
                            manualWidthText = input.filter { it.isDigit() || it == '.' }.take(5)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("Lebar") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_pin_size_input")
                    )
                    OutlinedTextField(
                        value = manualHeightText,
                        onValueChange = { input ->
                            manualHeightText = input.filter { it.isDigit() || it == '.' }.take(5)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("Tinggi") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_pin_height_input")
                    )
                    Button(
                        onClick = {
                            val w = manualWidthText.toFloatOrNull() ?: 40f
                            val h = manualHeightText.toFloatOrNull() ?: 60f
                            onAddManualPin(PinShape.RECTANGLE, w, h)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ActionPurple),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier
                            .width(52.dp)
                            .height(52.dp)
                            .testTag("add_manual_pin_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah kotak foto")
                    }
                }
            }
        }
    }

    if (showAddPresetDialog) {
        AddCustomPresetDialog(
            onDismiss = { showAddPresetDialog = false },
            onSave = { name, shape, widthMm, heightMm, count, gapMm ->
                onAddCustomPreset(name, shape, widthMm, heightMm, count, gapMm)
                showAddPresetDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomPresetDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, shape: PinShape, widthMm: Float, heightMm: Float, count: Int, gapMm: Float) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var shape by remember { mutableStateOf(PinShape.RECTANGLE) }
    var widthText by remember { mutableStateOf("40") }
    var heightText by remember { mutableStateOf("60") }
    var countText by remember { mutableStateOf("16") }
    var gapText by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Add Preset Ukuran Custom", style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text("Nama Preset") },
                    placeholder = {
                        Text(if (shape == PinShape.RECTANGLE) "Misal: Pas Foto 4x6" else "Misal: Pin Event 50mm")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_preset_name_input")
                )

                Text("Bentuk Cetak", style = MaterialTheme.typography.bodySmall)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = shape == PinShape.CIRCLE,
                        onClick = {
                            shape = PinShape.CIRCLE
                            if (widthText == "40") widthText = "44"
                        },
                        label = { Text("Bulat (Pin)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_preset_shape_circle")
                    )
                    FilterChip(
                        selected = shape == PinShape.RECTANGLE,
                        onClick = {
                            shape = PinShape.RECTANGLE
                            if (widthText == "44") {
                                widthText = "40"
                                heightText = "60"
                            }
                        },
                        label = { Text("Kotak (Foto)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_preset_shape_rect")
                    )
                }

                if (shape == PinShape.RECTANGLE) {
                    Text("Ukuran Cepat Foto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(
                            Triple("3x4", "30", "40") to "30",
                            Triple("4x6", "40", "60") to "16",
                            Triple("2R", "60", "90") to "4",
                            Triple("4R", "102", "152") to "1"
                        ).forEach { (dims, recCount) ->
                            val (label, w, h) = dims
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        widthText = w
                                        heightText = h
                                        countText = recCount
                                        if (name.isBlank()) name = "Foto $label"
                                    }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = widthText,
                            onValueChange = { s -> widthText = s.filter { it.isDigit() || it == '.' }.take(5) },
                            label = { Text("Lebar (mm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_preset_width_input")
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { s -> heightText = s.filter { it.isDigit() || it == '.' }.take(5) },
                            label = { Text("Tinggi (mm)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_preset_height_input")
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { s -> widthText = s.filter { it.isDigit() || it == '.' }.take(5) },
                        label = { Text("Diameter (mm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_preset_width_input")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = countText,
                        onValueChange = { s -> countText = s.filter { it.isDigit() }.take(2) },
                        label = { Text("Jumlah / Hal") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_preset_count_input")
                    )
                    OutlinedTextField(
                        value = gapText,
                        onValueChange = { s -> gapText = s.filter { it.isDigit() || it == '.' }.take(4) },
                        label = { Text("Gap (mm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_preset_gap_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = (widthText.toFloatOrNull() ?: 40f).coerceIn(15f, 195f)
                    val h = if (shape == PinShape.CIRCLE) w else (heightText.toFloatOrNull() ?: 60f).coerceIn(15f, 275f)
                    val count = (countText.toIntOrNull() ?: 12).coerceIn(1, 80)
                    val gap = (gapText.toFloatOrNull() ?: 5f).coerceIn(1f, 20f)
                    onSave(name, shape, w, h, count, gap)
                },
                modifier = Modifier.testTag("save_custom_preset_button")
            ) {
                Text("Simpan & Pakai")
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
fun BorderSectionCard(
    borderConfig: GlobalBorderConfig,
    onUpdate: ((GlobalBorderConfig) -> GlobalBorderConfig) -> Unit,
    onRequestColorPick: (title: String, initialArgb: Int, onPicked: (Int) -> Unit) -> Unit,
    compactSidebar: Boolean = false
) {
    StudioSectionCard(title = "2. BORDER GLOBAL", compact = compactSidebar) {
        Surface(
            color = BorderlessAmberBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onUpdate { it.copy(borderless = !it.borderless) }
                }
                .testTag("borderless_toggle")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Checkbox(
                    checked = borderConfig.borderless,
                    onCheckedChange = { checked ->
                        onUpdate { it.copy(borderless = checked) }
                    }
                )
                Text(
                    text = "Borderless (+0.1mm)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BorderlessAmberText
                )
            }
        }

        // Border Luar (Menebal ke Dalam)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Border Luar (Menebal ke Dalam)", style = MaterialTheme.typography.bodySmall)
            Text(
                text = String.format("%.2f mm", borderConfig.cutLineWidthMm),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ColorSwatchButton(
                colorArgb = borderConfig.cutLineColorArgb,
                contentDescription = "Warna border luar",
                onClick = {
                    onRequestColorPick("Warna Border Luar", borderConfig.cutLineColorArgb) { argb ->
                        onUpdate { it.copy(cutLineColorArgb = argb) }
                    }
                },
                modifier = Modifier.testTag("cut_line_color_swatch")
            )
            Slider(
                value = borderConfig.cutLineWidthMm,
                onValueChange = { v -> onUpdate { it.copy(cutLineWidthMm = v) } },
                valueRange = 0f..8.0f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cut_line_width_slider")
            )
        }

        // Garis Aman (Dalam)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Garis Aman (Dalam)", style = MaterialTheme.typography.bodySmall)
            Text(
                text = String.format("%.2f mm", borderConfig.safeLineWidthMm),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ColorSwatchButton(
                colorArgb = borderConfig.safeLineColorArgb,
                contentDescription = "Warna garis aman",
                onClick = {
                    onRequestColorPick("Warna Garis Aman", borderConfig.safeLineColorArgb) { argb ->
                        onUpdate { it.copy(safeLineColorArgb = argb) }
                    }
                },
                modifier = Modifier.testTag("safe_line_color_swatch")
            )
            Slider(
                value = borderConfig.safeLineWidthMm,
                onValueChange = { v -> onUpdate { it.copy(safeLineWidthMm = v) } },
                valueRange = 0f..1.2f,
                modifier = Modifier.weight(1f)
            )
        }

        // Jarak Antar Pin (Gap)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Jarak Antar Pin (Gap)", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "${borderConfig.gapMm.toInt()} mm",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = borderConfig.gapMm,
            onValueChange = { v -> onUpdate { it.copy(gapMm = v) } },
            valueRange = 1f..20f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gap_slider")
        )
    }
}

@Composable
fun PinEditorSectionCard(
    pin: PinItem?,
    pinIndex: Int,
    onPickPhoto: () -> Unit,
    onPickMultiplePhotos: () -> Unit,
    onClearPhoto: () -> Unit,
    onOpen3DPreview: () -> Unit,
    onUpdatePin: ((PinItem) -> PinItem) -> Unit,
    onRequestColorPick: (title: String, initialArgb: Int, onPicked: (Int) -> Unit) -> Unit,
    compactSidebar: Boolean = false
) {
    val isRect = pin?.shape == PinShape.RECTANGLE
    StudioSectionCard(
        title = when {
            pin == null -> "3. EDITOR ITEM"
            isRect -> "3. EDITOR KOTAK (#${pinIndex + 1})"
            else -> "3. EDITOR PIN (#${pinIndex + 1})"
        },
        compact = compactSidebar
    ) {
        if (pin == null) {
            Text(
                text = "Pilih pin atau kotak foto di kertas A4 untuk mulai mengedit.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@StudioSectionCard
        }

        // Bentuk Item: Bulat (Pin) vs Kotak (Foto)
        Text("Bentuk", style = MaterialTheme.typography.bodySmall)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = pin.shape == PinShape.CIRCLE,
                onClick = {
                    onUpdatePin {
                        it.copy(shape = PinShape.CIRCLE, heightMm = it.diameterMm)
                    }
                },
                label = { Text("Bulat", maxLines = 1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_shape_circle")
            )
            FilterChip(
                selected = pin.shape == PinShape.RECTANGLE,
                onClick = {
                    onUpdatePin {
                        val nextH = if (it.heightMm == it.diameterMm) (it.diameterMm * 1.5f).coerceAtMost(275f) else it.heightMm
                        it.copy(shape = PinShape.RECTANGLE, heightMm = nextH)
                    }
                },
                label = { Text("Kotak Foto", maxLines = 1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_shape_rectangle")
            )
        }

        // Ukuran (mm)
        var sizeField by remember(pin.id, pin.diameterMm) {
            mutableStateOf(pin.diameterMm.toInt().toString())
        }
        var heightField by remember(pin.id, pin.heightMm) {
            mutableStateOf(pin.heightMm.toInt().toString())
        }

        if (pin.shape == PinShape.RECTANGLE) {
            Text("Ukuran Kotak (mm)", style = MaterialTheme.typography.bodySmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = sizeField,
                    onValueChange = { txt ->
                        val filtered = txt.filter { it.isDigit() || it == '.' }.take(5)
                        sizeField = filtered
                        filtered.toFloatOrNull()?.let { mm ->
                            if (mm in 15f..195f) {
                                onUpdatePin { it.copy(diameterMm = mm) }
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Lebar") },
                    suffix = { Text("mm") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("selected_pin_size_input")
                )
                OutlinedTextField(
                    value = heightField,
                    onValueChange = { txt ->
                        val filtered = txt.filter { it.isDigit() || it == '.' }.take(5)
                        heightField = filtered
                        filtered.toFloatOrNull()?.let { mm ->
                            if (mm in 15f..275f) {
                                onUpdatePin { it.copy(heightMm = mm) }
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Tinggi") },
                    suffix = { Text("mm") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("selected_pin_height_input")
                )
            }
            OutlinedButton(
                onClick = onOpen3DPreview,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("editor_3d_preview_button")
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pratinjau Cetak Foto", maxLines = 1)
            }
        } else {
            Text("Ukuran / Diameter (mm)", style = MaterialTheme.typography.bodySmall)
            if (compactSidebar) {
                OutlinedTextField(
                    value = sizeField,
                    onValueChange = { txt ->
                        val filtered = txt.filter { it.isDigit() || it == '.' }.take(5)
                        sizeField = filtered
                        filtered.toFloatOrNull()?.let { mm ->
                            if (mm in 15f..195f) {
                                onUpdatePin { it.copy(diameterMm = mm, heightMm = mm) }
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = { Text("mm") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_pin_size_input")
                )
                OutlinedButton(
                    onClick = onOpen3DPreview,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("editor_3d_preview_button")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pratinjau 3D", maxLines = 1)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = sizeField,
                        onValueChange = { txt ->
                            val filtered = txt.filter { it.isDigit() || it == '.' }.take(5)
                            sizeField = filtered
                            filtered.toFloatOrNull()?.let { mm ->
                                if (mm in 15f..195f) {
                                    onUpdatePin { it.copy(diameterMm = mm, heightMm = mm) }
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        suffix = { Text("mm") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("selected_pin_size_input")
                    )
                    OutlinedButton(
                        onClick = onOpen3DPreview,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("editor_3d_preview_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("3D Pin")
                    }
                }
            }
        }

        // PILIH FOTO
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onPickPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = StudioSlate),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pick_photo_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (pin.imagePath == null) "PILIH FOTO" else "GANTI FOTO",
                    color = Color.White
                )
            }

            if (pin.imagePath != null) {
                IconButton(
                    onClick = onClearPhoto,
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .testTag("clear_photo_button")
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Hapus foto",
                        tint = ActionCoral
                    )
                }
            }
        }

        // UPLOAD MASSAL (BANYAK GAMBAR BERBEDA)
        OutlinedButton(
            onClick = onPickMultiplePhotos,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("bulk_upload_button")
        ) {
            Icon(Icons.Default.Collections, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (compactSidebar) "UPLOAD MASSAL" else "UPLOAD MASSAL (BANYAK FOTO)",
                maxLines = 1
            )
        }

        // Warna Background
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Warna Background", style = MaterialTheme.typography.bodySmall)
            ColorSwatchButton(
                colorArgb = pin.backgroundColorArgb,
                contentDescription = "Warna background pin",
                onClick = {
                    onRequestColorPick("Warna Background Pin", pin.backgroundColorArgb) { argb ->
                        onUpdatePin { it.copy(backgroundColorArgb = argb) }
                    }
                },
                modifier = Modifier.testTag("pin_bg_color_swatch")
            )
        }

        // Zoom
        LabeledSlider(
            label = "Zoom",
            valueText = String.format("%.2fx", pin.zoom),
            value = pin.zoom,
            range = 0.4f..3.0f,
            onValueChange = { z -> onUpdatePin { it.copy(zoom = z) } }
        )

        // Kecerahan
        LabeledSlider(
            label = "Kecerahan",
            valueText = String.format("%+.0f%%", pin.brightness * 100f),
            value = pin.brightness,
            range = -0.6f..0.6f,
            onValueChange = { b -> onUpdatePin { it.copy(brightness = b) } }
        )

        // Geser Foto (X / Y)
        Text("Geser Foto (X / Y)", style = MaterialTheme.typography.bodySmall)
        if (compactSidebar) {
            Text(
                text = "X: ${String.format("%+.0f%%", pin.offsetX * 100f)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = pin.offsetX,
                onValueChange = { x -> onUpdatePin { it.copy(offsetX = x) } },
                valueRange = -1.0f..1.0f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Y: ${String.format("%+.0f%%", pin.offsetY * 100f)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = pin.offsetY,
                onValueChange = { y -> onUpdatePin { it.copy(offsetY = y) } },
                valueRange = -1.0f..1.0f,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "X: ${String.format("%+.0f%%", pin.offsetX * 100f)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = pin.offsetX,
                        onValueChange = { x -> onUpdatePin { it.copy(offsetX = x) } },
                        valueRange = -1.0f..1.0f
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Y: ${String.format("%+.0f%%", pin.offsetY * 100f)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = pin.offsetY,
                        onValueChange = { y -> onUpdatePin { it.copy(offsetY = y) } },
                        valueRange = -1.0f..1.0f
                    )
                }
            }
        }
    }
}

@Composable
fun TextSettingsSectionCard(
    pin: PinItem?,
    onUpdateTopText: ((TextLayerConfig) -> TextLayerConfig) -> Unit,
    onUpdateCenterText: ((TextLayerConfig) -> TextLayerConfig) -> Unit,
    onUpdateBottomText: ((TextLayerConfig) -> TextLayerConfig) -> Unit,
    onCopyToAll: () -> Unit,
    onDeletePin: () -> Unit,
    onRequestColorPick: (title: String, initialArgb: Int, onPicked: (Int) -> Unit) -> Unit,
    compactSidebar: Boolean = false
) {
    StudioSectionCard(title = "4. PENGATURAN TEKS", compact = compactSidebar) {
        if (pin == null) {
            Text(
                text = "Pilih pin terlebih dahulu untuk mengatur teks melengkung & teks tengah.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@StudioSectionCard
        }

        val isRect = pin.shape == PinShape.RECTANGLE
        TextLayerEditorBlock(
            title = if (isRect) "Atas (Lurus)" else "Atas (Curve)",
            placeholder = "Teks Atas...",
            layer = pin.topText,
            tagPrefix = "top_text",
            onUpdate = onUpdateTopText,
            onRequestColorPick = onRequestColorPick
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        TextLayerEditorBlock(
            title = "Tengah (Straight)",
            placeholder = "Teks Tengah...",
            layer = pin.centerText,
            tagPrefix = "center_text",
            onUpdate = onUpdateCenterText,
            onRequestColorPick = onRequestColorPick
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        TextLayerEditorBlock(
            title = if (isRect) "Bawah (Lurus)" else "Bawah (Curve)",
            placeholder = "Teks Bawah...",
            layer = pin.bottomText,
            tagPrefix = "bottom_text",
            onUpdate = onUpdateBottomText,
            onRequestColorPick = onRequestColorPick
        )

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = onCopyToAll,
            colors = ButtonDefaults.buttonColors(containerColor = ActionOrange),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("copy_to_all_button")
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("COPY KE SEMUA")
        }

        Button(
            onClick = onDeletePin,
            colors = ButtonDefaults.buttonColors(containerColor = ActionCoral),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("delete_pin_button")
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isRect) "HAPUS KOTAK" else "HAPUS PIN")
        }
    }
}

@Composable
private fun TextLayerEditorBlock(
    title: String,
    placeholder: String,
    layer: TextLayerConfig,
    tagPrefix: String,
    onUpdate: ((TextLayerConfig) -> TextLayerConfig) -> Unit,
    onRequestColorPick: (title: String, initialArgb: Int, onPicked: (Int) -> Unit) -> Unit
) {
    var fontDropdownExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodySmall)

        OutlinedTextField(
            value = layer.text,
            onValueChange = { txt -> onUpdate { it.copy(text = txt) } },
            placeholder = { Text(placeholder) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_input")
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                        .clickable { fontDropdownExpanded = true }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = layer.font.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Pilih font")
                }
                DropdownMenu(
                    expanded = fontDropdownExpanded,
                    onDismissRequest = { fontDropdownExpanded = false }
                ) {
                    PinFontOption.entries.forEach { fontOpt ->
                        DropdownMenuItem(
                            text = { Text(fontOpt.displayName) },
                            onClick = {
                                fontDropdownExpanded = false
                                onUpdate { it.copy(font = fontOpt) }
                            }
                        )
                    }
                }
            }

            ColorSwatchButton(
                colorArgb = layer.colorArgb,
                contentDescription = "Warna $title",
                onClick = {
                    onRequestColorPick("Warna $title", layer.colorArgb) { argb ->
                        onUpdate { it.copy(colorArgb = argb) }
                    }
                }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(36.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("${layer.fontSizeSp.toInt()}pt", style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = layer.fontSizeSp,
                onValueChange = { sz -> onUpdate { it.copy(fontSizeSp = sz) } },
                valueRange = 6f..28f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ExportActionsCard(
    isBusy: Boolean,
    onPrint: () -> Unit,
    onExportPng: () -> Unit,
    onOpen3DPreview: () -> Unit,
    onResetPage: () -> Unit,
    compactSidebar: Boolean = false
) {
    StudioSectionCard(title = "5. EKSPOR & CETAK", compact = compactSidebar) {
        Button(
            onClick = onPrint,
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = ActionBlue),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("print_now_button")
        ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (compactSidebar) "CETAK A4" else "CETAK SEKARANG (A4 / PDF)",
                maxLines = 1
            )
        }

        Button(
            onClick = onExportPng,
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = ActionPurple),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("export_png_button")
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (compactSidebar) "SIMPAN PNG" else "SIMPAN GAMBAR (PNG)",
                maxLines = 1
            )
        }

        OutlinedButton(
            onClick = onOpen3DPreview,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (compactSidebar) "PIN 3D" else "PRATINJAU BENTUK PIN 3D",
                maxLines = 1
            )
        }

        OutlinedButton(
            onClick = onResetPage,
            enabled = !isBusy,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_page_button")
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (compactSidebar) "RESET" else "RESET HALAMAN",
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
