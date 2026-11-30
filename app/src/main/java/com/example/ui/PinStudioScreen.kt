package com.example.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PinMediaHelper
import com.example.model.EditorTab
import com.example.model.PinShape
import com.example.model.StudioLayoutMode
import com.example.render.PinRenderer
import com.example.ui.components.A4SheetPreviewPane
import com.example.ui.components.BorderSectionCard
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.ExportActionsCard
import com.example.ui.components.Pin3DMockupDialog
import com.example.ui.components.PinEditorSectionCard
import com.example.ui.components.PresetSectionCard
import com.example.ui.components.TextSettingsSectionCard
import com.example.ui.theme.ActionBlue
import com.example.ui.theme.StudioEmerald
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.min
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring

private data class ActiveColorRequest(
    val title: String,
    val initialArgb: Int,
    val onPicked: (Int) -> Unit
)

@Composable
fun PinStudioScreen(
    viewModel: PinStudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }

    var activeColorRequest by remember { mutableStateOf<ActiveColorRequest?>(null) }
    var previewExpandedOnPhone by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importPhotoForSelectedPin(uri)
        }
    }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMultiplePhotos(uris)
        }
    }

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val launchMultiPhotoPicker = {
        multiPhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(uiState.snackbarMessage, uiState.lastExportedShareUri) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        val shareUri = uiState.lastExportedShareUri
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (shareUri != null) "Bagikan" else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && shareUri != null) {
            PinMediaHelper.shareImageUri(context, shareUri)
        }
        viewModel.clearSnackbar()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                    when (event.key) {
                        Key.P -> {
                            activity?.let { viewModel.printDocument(it) }
                            true
                        }
                        Key.S -> {
                            viewModel.exportCurrentPagePng()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        val screenWidth = maxWidth
        val isDesktopLayout = when (uiState.layoutMode) {
            StudioLayoutMode.DESKTOP -> true
            StudioLayoutMode.MOBILE -> false
            StudioLayoutMode.AUTO -> screenWidth >= 720.dp
        }
        val showThreeColumnDesktop = isDesktopLayout && screenWidth >= 1060.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                PinStudioHeaderBar(
                    pageCount = uiState.pages.size,
                    currentPageIndex = uiState.currentPageIndex,
                    isDesktopLayout = isDesktopLayout,
                    isBusy = uiState.isBusy,
                    onToggleDesktopMode = { viewModel.toggleDesktopMode(isDesktopLayout) },
                    onSelectPage = viewModel::selectPage,
                    onAddPage = viewModel::addPage,
                    onDeletePage = viewModel::deleteCurrentPage,
                    onBulkUpload = launchMultiPhotoPicker,
                    onOpen3DPreview = { viewModel.openPin3DPreview(true) },
                    onPrint = { activity?.let { viewModel.printDocument(it) } },
                    onExportPng = viewModel::exportCurrentPagePng,
                    onResetPage = viewModel::resetCurrentPage,
                    onOpenAbout = { showAboutDialog = true }
                )
            }
        ) { innerPadding ->
            val currentPins = uiState.currentPage?.pins.orEmpty()

            if (isDesktopLayout) {
                val sidebarWidth = if (screenWidth >= 720.dp) {
                    344.dp
                } else {
                    (screenWidth * 0.46f).coerceIn(172.dp, 250.dp)
                }
                val compactSidebar = sidebarWidth < 250.dp

                // Desktop Workbench: Left scrollable inspector + Center A4 Sheet (+ Live 3D Pin Dock on wide desktop)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .width(sidebarWidth)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.background)
                            .verticalScroll(rememberScrollState())
                            .padding(if (compactSidebar) 8.dp else 12.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        verticalArrangement = Arrangement.spacedBy(if (compactSidebar) 8.dp else 12.dp)
                    ) {
                        PresetSectionCard(
                            selectedPreset = uiState.selectedPreset,
                            customPresets = uiState.customPresets,
                            selectedCustomPresetId = uiState.selectedCustomPresetId,
                            activePresetLabel = uiState.activePresetLabel,
                            onApplyPreset = viewModel::applyPreset,
                            onApplyCustomPreset = viewModel::applyCustomPreset,
                            onAddCustomPreset = viewModel::addCustomPreset,
                            onDeleteCustomPreset = viewModel::deleteCustomPreset,
                            onAddManualPin = viewModel::addManualPin,
                            compactSidebar = compactSidebar
                        )
                        BorderSectionCard(
                            borderConfig = uiState.borderConfig,
                            onUpdate = viewModel::updateBorderConfig,
                            onRequestColorPick = { title, initial, cb ->
                                activeColorRequest = ActiveColorRequest(title, initial, cb)
                            },
                            compactSidebar = compactSidebar
                        )
                        PinEditorSectionCard(
                            pin = uiState.selectedPin,
                            pinIndex = uiState.selectedPinIndex,
                            onPickPhoto = launchPhotoPicker,
                            onPickMultiplePhotos = launchMultiPhotoPicker,
                            onClearPhoto = { viewModel.updateSelectedPin { it.copy(imagePath = null) } },
                            onOpen3DPreview = { viewModel.openPin3DPreview(true) },
                            onUpdatePin = viewModel::updateSelectedPin,
                            onRequestColorPick = { title, initial, cb ->
                                activeColorRequest = ActiveColorRequest(title, initial, cb)
                            },
                            compactSidebar = compactSidebar
                        )
                        TextSettingsSectionCard(
                            pin = uiState.selectedPin,
                            onUpdateTopText = viewModel::updateTopText,
                            onUpdateCenterText = viewModel::updateCenterText,
                            onUpdateBottomText = viewModel::updateBottomText,
                            onCopyToAll = viewModel::copySelectedToAllPinsOnPage,
                            onDeletePin = viewModel::deleteSelectedPin,
                            onRequestColorPick = { title, initial, cb ->
                                activeColorRequest = ActiveColorRequest(title, initial, cb)
                            },
                            compactSidebar = compactSidebar
                        )
                        ExportActionsCard(
                            isBusy = uiState.isBusy,
                            onPrint = { activity?.let { viewModel.printDocument(it) } },
                            onExportPng = viewModel::exportCurrentPagePng,
                            onOpen3DPreview = { viewModel.openPin3DPreview(true) },
                            onResetPage = viewModel::resetCurrentPage,
                            compactSidebar = compactSidebar
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    A4SheetPreviewPane(
                        pins = currentPins,
                        borderConfig = uiState.borderConfig,
                        selectedPinId = uiState.selectedPinId,
                        zoomMode = uiState.zoomMode,
                        bitmapCache = viewModel.bitmapCache,
                        onZoomModeChange = viewModel::setZoomMode,
                        onSelectPin = viewModel::selectPin,
                        onOpen3DPreview = { viewModel.openPin3DPreview(true) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    if (showThreeColumnDesktop && uiState.selectedPin != null) {
                        VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        DesktopRightPin3DPane(
                            pin = uiState.selectedPin!!,
                            pinNumber = (uiState.selectedPinIndex + 1).coerceAtLeast(1),
                            borderConfig = uiState.borderConfig,
                            bitmapCache = viewModel.bitmapCache,
                            onPanPhoto = { dx, dy ->
                                viewModel.updateSelectedPin { p ->
                                    p.copy(
                                        offsetX = (p.offsetX + dx).coerceIn(-1f, 1f),
                                        offsetY = (p.offsetY + dy).coerceIn(-1f, 1f)
                                    )
                                }
                            },
                            onExpandModal = { viewModel.openPin3DPreview(true) },
                            modifier = Modifier
                                .width(284.dp)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                // Compact Mobile Layout: Live A4 Preview on top + Tabbed Inspector below
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val previewWeight = if (previewExpandedOnPhone) 0.68f else 0.44f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(previewWeight)
                    ) {
                        A4SheetPreviewPane(
                            pins = currentPins,
                            borderConfig = uiState.borderConfig,
                            selectedPinId = uiState.selectedPinId,
                            zoomMode = uiState.zoomMode,
                            bitmapCache = viewModel.bitmapCache,
                            onZoomModeChange = viewModel::setZoomMode,
                            onSelectPin = viewModel::selectPin,
                            onOpen3DPreview = { viewModel.openPin3DPreview(true) },
                            modifier = Modifier.fillMaxSize()
                        )

                        Surface(
                            shape = RoundedCornerShape(topStart = 10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            tonalElevation = 3.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .clickable { previewExpandedOnPhone = !previewExpandedOnPhone }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (previewExpandedOnPhone) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Ubah tinggi pratinjau",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = if (previewExpandedOnPhone) "Kecilkan" else "Perbesar",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    // Active inspector tab content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f - previewWeight)
                            .background(MaterialTheme.colorScheme.background)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (uiState.activeTab) {
                            EditorTab.PRESET -> PresetSectionCard(
                                selectedPreset = uiState.selectedPreset,
                                customPresets = uiState.customPresets,
                                selectedCustomPresetId = uiState.selectedCustomPresetId,
                                activePresetLabel = uiState.activePresetLabel,
                                onApplyPreset = viewModel::applyPreset,
                                onApplyCustomPreset = viewModel::applyCustomPreset,
                                onAddCustomPreset = viewModel::addCustomPreset,
                                onDeleteCustomPreset = viewModel::deleteCustomPreset,
                                onAddManualPin = viewModel::addManualPin
                            )
                            EditorTab.BORDER -> BorderSectionCard(
                                borderConfig = uiState.borderConfig,
                                onUpdate = viewModel::updateBorderConfig,
                                onRequestColorPick = { title, initial, cb ->
                                    activeColorRequest = ActiveColorRequest(title, initial, cb)
                                }
                            )
                            EditorTab.EDITOR -> PinEditorSectionCard(
                                pin = uiState.selectedPin,
                                pinIndex = uiState.selectedPinIndex,
                                onPickPhoto = launchPhotoPicker,
                                onPickMultiplePhotos = launchMultiPhotoPicker,
                                onClearPhoto = { viewModel.updateSelectedPin { it.copy(imagePath = null) } },
                                onOpen3DPreview = { viewModel.openPin3DPreview(true) },
                                onUpdatePin = viewModel::updateSelectedPin,
                                onRequestColorPick = { title, initial, cb ->
                                    activeColorRequest = ActiveColorRequest(title, initial, cb)
                                }
                            )
                            EditorTab.TEKS -> TextSettingsSectionCard(
                                pin = uiState.selectedPin,
                                onUpdateTopText = viewModel::updateTopText,
                                onUpdateCenterText = viewModel::updateCenterText,
                                onUpdateBottomText = viewModel::updateBottomText,
                                onCopyToAll = viewModel::copySelectedToAllPinsOnPage,
                                onDeletePin = viewModel::deleteSelectedPin,
                                onRequestColorPick = { title, initial, cb ->
                                    activeColorRequest = ActiveColorRequest(title, initial, cb)
                                }
                            )
                            EditorTab.EKSPOR -> ExportActionsCard(
                                isBusy = uiState.isBusy,
                                onPrint = { activity?.let { viewModel.printDocument(it) } },
                                onExportPng = viewModel::exportCurrentPagePng,
                                onOpen3DPreview = { viewModel.openPin3DPreview(true) },
                                onResetPage = viewModel::resetCurrentPage
                            )
                        }
                    }

                    // Bottom M3 NavigationBar respecting navigationBars insets
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        EditorTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                EditorTab.PRESET -> Icons.Default.GridView
                                EditorTab.BORDER -> Icons.Default.BorderOuter
                                EditorTab.EDITOR -> Icons.Default.Edit
                                EditorTab.TEKS -> Icons.Default.TextFields
                                EditorTab.EKSPOR -> Icons.Default.Print
                            }
                            NavigationBarItem(
                                selected = uiState.activeTab == tab,
                                onClick = { viewModel.setActiveTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.title) },
                                label = { Text(tab.title, maxLines = 1) },
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }

    // Color picker modal
    activeColorRequest?.let { req ->
        ColorPickerDialog(
            title = req.title,
            initialColorArgb = req.initialArgb,
            onDismiss = { activeColorRequest = null },
            onColorSelected = { argb ->
                req.onPicked(argb)
                activeColorRequest = null
            }
        )
    }

    // 3D Physical Pin Peniti Preview Modal
    val selectedPin = uiState.selectedPin
    if (uiState.showPin3DPreview && selectedPin != null) {
        val totalPins = uiState.currentPage?.pins?.size ?: 1
        Pin3DMockupDialog(
            pin = selectedPin,
            pinNumber = (uiState.selectedPinIndex + 1).coerceAtLeast(1),
            totalPins = totalPins,
            borderConfig = uiState.borderConfig,
            bitmapCache = viewModel.bitmapCache,
            onDismiss = { viewModel.openPin3DPreview(false) },
            onPickPhoto = launchPhotoPicker,
            onPrevPin = { viewModel.selectAdjacentPin(-1) },
            onNextPin = { viewModel.selectAdjacentPin(1) },
            onPanPhoto = { dx, dy ->
                viewModel.updateSelectedPin { p ->
                    p.copy(
                        offsetX = (p.offsetX + dx).coerceIn(-1f, 1f),
                        offsetY = (p.offsetY + dy).coerceIn(-1f, 1f)
                    )
                }
            },
            onZoomChange = { zoom ->
                viewModel.updateSelectedPin { it.copy(zoom = zoom) }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Pin Studio", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Editor desain & tata letak cetak pin peniti (A4) dengan upload massal, teks melengkung, pratinjau 3D, serta ekspor PNG/PDF.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    Text(
                        text = "Design by @Arif_Raider",
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioEmerald
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun DesktopRightPin3DPane(
    pin: com.example.model.PinItem,
    pinNumber: Int,
    borderConfig: com.example.model.GlobalBorderConfig,
    bitmapCache: com.example.data.PinBitmapCache,
    onPanPhoto: (Float, Float) -> Unit,
    onExpandModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember(context) { PinRenderer(context) }
    var showBack by remember { mutableStateOf(false) }
    var showSafeGuide by remember { mutableStateOf(false) }
    val isRect = pin.shape == PinShape.RECTANGLE
    val rotationY by animateFloatAsState(
        targetValue = if (showBack) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "desktop3dFlip"
    )

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp)
            .windowInsetsPadding(WindowInsets.navigationBars),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isRect) "PRATINJAU CETAK FOTO" else "PRATINJAU BENTUK PIN",
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = "${if (isRect) "Kotak" else "Pin"} #$pinNumber • ${pin.dimensionLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(
                    brush = Brush.radialGradient(listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1))),
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            val showingFront = rotationY <= 90f
            Canvas(
                modifier = Modifier
                    .size(200.dp)
                    .graphicsLayer {
                        this.rotationY = rotationY
                        cameraDistance = 14f * density
                    }
                    .pointerInput(pin.id, showingFront) {
                        if (!showingFront) return@pointerInput
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val r = (min(size.width, size.height) * 0.44f).coerceAtLeast(1f)
                            onPanPhoto(dragAmount.x / r, dragAmount.y / r)
                        }
                    }
            ) {
                val r = min(size.width, size.height) * 0.44f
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
                                faceRadiusPx = r,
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
                                faceRadiusPx = r,
                                diameterMm = pin.diameterMm
                            )
                        }
                        canvas.nativeCanvas.restore()
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = { showBack = !showBack },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.FlipCameraAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                when {
                    showBack -> "Lihat Depan"
                    isRect -> "Balik Kertas"
                    else -> "Putar Peniti"
                }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = showSafeGuide,
                onClick = { showSafeGuide = !showSafeGuide },
                label = { Text("Garis Aman") },
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(onClick = onExpandModal) {
                Text("Perbesar")
            }
        }
    }
}

@Composable
private fun PinStudioHeaderBar(
    pageCount: Int,
    currentPageIndex: Int,
    isDesktopLayout: Boolean,
    isBusy: Boolean,
    onToggleDesktopMode: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: () -> Unit,
    onBulkUpload: () -> Unit,
    onOpen3DPreview: () -> Unit,
    onPrint: () -> Unit,
    onExportPng: () -> Unit,
    onResetPage: () -> Unit,
    onOpenAbout: () -> Unit
) {
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Column {
        Surface(
            color = StudioEmerald,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Pin Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    // Desktop / Mobile Layout Mode Toggle
                    Surface(
                        color = if (isDesktopLayout) Color.White else Color.White.copy(alpha = 0.22f),
                        contentColor = if (isDesktopLayout) StudioEmerald else Color.White,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleDesktopMode)
                            .testTag("toggle_desktop_mode_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (isDesktopLayout) Icons.Default.Smartphone else Icons.Default.DesktopWindows,
                                contentDescription = if (isDesktopLayout) "Beralih ke Mode Mobile" else "Beralih ke Mode Desktop",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isDesktopLayout) "Mobile" else "Desktop",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = "Hal:",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    for (idx in 0 until pageCount) {
                        val selected = idx == currentPageIndex
                        Surface(
                            color = if (selected) ActionBlue else Color.White.copy(alpha = 0.22f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { onSelectPage(idx) }
                                .testTag("page_tab_${idx + 1}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAddPage)
                            .testTag("add_page_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Tambah halaman",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    if (pageCount > 1) {
                        IconButton(
                            onClick = onDeletePage,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "Hapus halaman",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Menu Lainnya
                    Box {
                        IconButton(
                            onClick = { moreMenuExpanded = true },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("more_menu_button")
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Menu lainnya",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Upload Massal Gambar") },
                                leadingIcon = {
                                    Icon(Icons.Default.Collections, contentDescription = null)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onBulkUpload()
                                },
                                modifier = Modifier.testTag("menu_bulk_upload")
                            )
                            DropdownMenuItem(
                                text = { Text("Pratinjau Bentuk Pin 3D") },
                                leadingIcon = {
                                    Icon(Icons.Default.Visibility, contentDescription = null)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpen3DPreview()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Cetak Sekarang (A4 / PDF)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Print, contentDescription = null)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onPrint()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Simpan Gambar (PNG)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onExportPng()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reset Halaman") },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onResetPage()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = "Pembuat",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Design by @Arif_Raider",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = StudioEmerald
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = StudioEmerald
                                    )
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpenAbout()
                                },
                                modifier = Modifier.testTag("menu_creator_credit")
                            )
                        }
                    }
                }
            }
        }
        if (isBusy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = StudioEmerald
            )
        }
    }
}
