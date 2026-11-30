package com.example.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PinBitmapCache
import com.example.data.PinMediaHelper
import com.example.data.PinProjectStore
import com.example.data.SavedWorkspace
import com.example.model.CustomPinPreset
import com.example.model.EditorTab
import com.example.model.GlobalBorderConfig
import com.example.model.PinItem
import com.example.model.PinPage
import com.example.model.PinPreset
import com.example.model.PinShape
import com.example.model.PreviewZoomMode
import com.example.model.StudioLayoutMode
import com.example.model.TextLayerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PinStudioUiState(
    val pages: List<PinPage> = emptyList(),
    val currentPageIndex: Int = 0,
    val selectedPinId: String? = null,
    val borderConfig: GlobalBorderConfig = GlobalBorderConfig(),
    val selectedPreset: PinPreset = PinPreset.PIN_44_3X5,
    val customPresets: List<CustomPinPreset> = emptyList(),
    val selectedCustomPresetId: String? = null,
    val zoomMode: PreviewZoomMode = PreviewZoomMode.FIT_SCREEN,
    val activeTab: EditorTab = EditorTab.EDITOR,
    val layoutMode: StudioLayoutMode = StudioLayoutMode.AUTO,
    val showPin3DPreview: Boolean = false,
    val isBusy: Boolean = false,
    val snackbarMessage: String? = null,
    val lastExportedShareUri: Uri? = null
) {
    val currentPage: PinPage?
        get() = pages.getOrNull(currentPageIndex)

    val selectedPin: PinItem?
        get() = currentPage?.pins?.firstOrNull { it.id == selectedPinId }

    val selectedPinIndex: Int
        get() = currentPage?.pins?.indexOfFirst { it.id == selectedPinId } ?: -1

    val activeCustomPreset: CustomPinPreset?
        get() = customPresets.firstOrNull { it.id == selectedCustomPresetId }

    val activePresetLabel: String
        get() = activeCustomPreset?.displayLabel ?: selectedPreset.label
}

class PinStudioViewModel(application: Application) : AndroidViewModel(application) {

    val bitmapCache = PinBitmapCache()
    private val _uiState = MutableStateFlow(PinStudioUiState())
    val uiState: StateFlow<PinStudioUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null

    init {
        val loaded = PinProjectStore.load(application)
        if (loaded != null) {
            val firstPinId = loaded.pages.getOrNull(loaded.currentPageIndex)?.pins?.firstOrNull()?.id
            _uiState.value = PinStudioUiState(
                pages = loaded.pages,
                currentPageIndex = loaded.currentPageIndex,
                selectedPinId = firstPinId,
                borderConfig = loaded.borderConfig,
                selectedPreset = loaded.selectedPreset,
                customPresets = loaded.customPresets,
                selectedCustomPresetId = loaded.selectedCustomPresetId
            )
        } else {
            val defaultPins = buildPresetPins(PinPreset.PIN_44_3X5)
            val firstPage = PinPage(pins = defaultPins)
            _uiState.value = PinStudioUiState(
                pages = listOf(firstPage),
                currentPageIndex = 0,
                selectedPinId = defaultPins.firstOrNull()?.id,
                borderConfig = GlobalBorderConfig(gapMm = PinPreset.PIN_44_3X5.recommendedGapMm),
                selectedPreset = PinPreset.PIN_44_3X5
            )
        }
    }

    private fun buildPresetPins(preset: PinPreset): List<PinItem> {
        return List(preset.count) {
            PinItem(
                shape = preset.shape,
                diameterMm = preset.diameterMm,
                heightMm = preset.heightMm
            )
        }
    }

    private fun buildCustomPresetPins(preset: CustomPinPreset): List<PinItem> {
        return List(preset.count) {
            PinItem(
                shape = preset.shape,
                diameterMm = preset.widthMm,
                heightMm = preset.heightMm
            )
        }
    }

    private fun buildActivePresetPins(state: PinStudioUiState): List<PinItem> {
        val custom = state.activeCustomPreset
        return if (custom != null) buildCustomPresetPins(custom) else buildPresetPins(state.selectedPreset)
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(350)
            val s = _uiState.value
            PinProjectStore.save(
                getApplication(),
                SavedWorkspace(
                    pages = s.pages,
                    currentPageIndex = s.currentPageIndex,
                    borderConfig = s.borderConfig,
                    selectedPreset = s.selectedPreset,
                    customPresets = s.customPresets,
                    selectedCustomPresetId = s.selectedCustomPresetId
                )
            )
        }
    }

    fun setZoomMode(mode: PreviewZoomMode) {
        _uiState.update { it.copy(zoomMode = mode) }
    }

    fun setActiveTab(tab: EditorTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleDesktopMode(currentlyDesktop: Boolean) {
        val next = if (currentlyDesktop) StudioLayoutMode.MOBILE else StudioLayoutMode.DESKTOP
        _uiState.update {
            it.copy(
                layoutMode = next,
                snackbarMessage = if (next == StudioLayoutMode.DESKTOP) {
                    "Mode Desktop aktif (Panel Kiri + Kanvas A4)"
                } else {
                    "Mode Mobile aktif"
                }
            )
        }
    }

    fun openPin3DPreview(open: Boolean) {
        _uiState.update { state ->
            val ensuredPinId = state.selectedPinId ?: state.currentPage?.pins?.firstOrNull()?.id
            state.copy(showPin3DPreview = open, selectedPinId = ensuredPinId)
        }
    }

    fun selectPage(index: Int) {
        _uiState.update { state ->
            val clamped = index.coerceIn(0, state.pages.lastIndex.coerceAtLeast(0))
            val newSelected = state.pages.getOrNull(clamped)?.pins?.firstOrNull()?.id
            state.copy(currentPageIndex = clamped, selectedPinId = newSelected)
        }
        scheduleSave()
    }

    fun addPage() {
        _uiState.update { state ->
            val newPins = buildActivePresetPins(state)
            val newPage = PinPage(pins = newPins)
            val updatedPages = state.pages + newPage
            state.copy(
                pages = updatedPages,
                currentPageIndex = updatedPages.lastIndex,
                selectedPinId = newPins.firstOrNull()?.id
            )
        }
        scheduleSave()
    }

    fun deleteCurrentPage() {
        _uiState.update { state ->
            if (state.pages.size <= 1) {
                return@update state.copy(snackbarMessage = "Minimal harus ada 1 halaman")
            }
            val updated = state.pages.toMutableList().apply { removeAt(state.currentPageIndex) }
            val nextIdx = state.currentPageIndex.coerceIn(0, updated.lastIndex)
            state.copy(
                pages = updated,
                currentPageIndex = nextIdx,
                selectedPinId = updated[nextIdx].pins.firstOrNull()?.id
            )
        }
        scheduleSave()
    }

    fun applyPreset(preset: PinPreset) {
        _uiState.update { state ->
            val newPins = buildPresetPins(preset)
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex)
            if (cur != null) {
                updatedPages[state.currentPageIndex] = cur.copy(pins = newPins)
            }
            state.copy(
                pages = updatedPages,
                selectedPreset = preset,
                selectedCustomPresetId = null,
                selectedPinId = newPins.firstOrNull()?.id,
                borderConfig = state.borderConfig.copy(gapMm = preset.recommendedGapMm),
                snackbarMessage = "Formasi ${preset.label} diterapkan"
            )
        }
        scheduleSave()
    }

    fun applyCustomPreset(preset: CustomPinPreset) {
        _uiState.update { state ->
            val newPins = buildCustomPresetPins(preset)
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex)
            if (cur != null) {
                updatedPages[state.currentPageIndex] = cur.copy(pins = newPins)
            }
            state.copy(
                pages = updatedPages,
                selectedCustomPresetId = preset.id,
                selectedPinId = newPins.firstOrNull()?.id,
                borderConfig = state.borderConfig.copy(gapMm = preset.gapMm),
                snackbarMessage = "Preset ${preset.name} diterapkan"
            )
        }
        scheduleSave()
    }

    fun addCustomPreset(
        name: String,
        shape: PinShape,
        widthMm: Float,
        heightMm: Float,
        count: Int,
        gapMm: Float
    ) {
        val validW = widthMm.coerceIn(15f, 195f)
        val validH = if (shape == PinShape.CIRCLE) validW else heightMm.coerceIn(15f, 275f)
        val validCount = count.coerceIn(1, 80)
        val validGap = gapMm.coerceIn(1f, 20f)
        val cleanName = name.trim().ifBlank {
            if (shape == PinShape.CIRCLE) "Pin ${validW.toInt()}mm"
            else "Kotak ${validW.toInt()}x${validH.toInt()}mm"
        }
        val preset = CustomPinPreset(
            name = cleanName,
            shape = shape,
            widthMm = validW,
            heightMm = validH,
            count = validCount,
            gapMm = validGap
        )
        _uiState.update { state ->
            val newPins = buildCustomPresetPins(preset)
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex)
            if (cur != null) {
                updatedPages[state.currentPageIndex] = cur.copy(pins = newPins)
            }
            state.copy(
                pages = updatedPages,
                customPresets = state.customPresets + preset,
                selectedCustomPresetId = preset.id,
                selectedPinId = newPins.firstOrNull()?.id,
                borderConfig = state.borderConfig.copy(gapMm = validGap),
                snackbarMessage = "Preset '${preset.name}' disimpan & diterapkan"
            )
        }
        scheduleSave()
    }

    fun deleteCustomPreset(presetId: String) {
        _uiState.update { state ->
            val remaining = state.customPresets.filterNot { it.id == presetId }
            val nextSelectedCustomId = if (state.selectedCustomPresetId == presetId) null else state.selectedCustomPresetId
            state.copy(
                customPresets = remaining,
                selectedCustomPresetId = nextSelectedCustomId,
                snackbarMessage = "Preset custom dihapus"
            )
        }
        scheduleSave()
    }

    fun addManualPin(
        shape: PinShape = PinShape.CIRCLE,
        widthMm: Float,
        heightMm: Float = widthMm
    ) {
        val validW = widthMm.coerceIn(15f, 195f)
        val validH = if (shape == PinShape.CIRCLE) validW else heightMm.coerceIn(15f, 275f)
        val newPin = PinItem(
            shape = shape,
            diameterMm = validW,
            heightMm = validH
        )
        _uiState.update { state ->
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex) ?: return@update state
            updatedPages[state.currentPageIndex] = cur.copy(pins = cur.pins + newPin)
            val label = if (shape == PinShape.CIRCLE) "Pin ${validW.toInt()}mm" else "Kotak Foto ${validW.toInt()}x${validH.toInt()}mm"
            state.copy(
                pages = updatedPages,
                selectedPinId = newPin.id,
                snackbarMessage = "$label ditambahkan"
            )
        }
        scheduleSave()
    }

    fun selectPin(pinId: String) {
        _uiState.update { it.copy(selectedPinId = pinId) }
    }

    fun selectAdjacentPin(delta: Int) {
        _uiState.update { state ->
            val pins = state.currentPage?.pins ?: return@update state
            if (pins.isEmpty()) return@update state
            val idx = pins.indexOfFirst { it.id == state.selectedPinId }.let { if (it < 0) 0 else it }
            val nextIdx = (idx + delta + pins.size) % pins.size
            state.copy(selectedPinId = pins[nextIdx].id)
        }
    }

    fun updateBorderConfig(transform: (GlobalBorderConfig) -> GlobalBorderConfig) {
        _uiState.update { it.copy(borderConfig = transform(it.borderConfig)) }
        scheduleSave()
    }

    fun updateSelectedPin(transform: (PinItem) -> PinItem) {
        _uiState.update { state ->
            val pinId = state.selectedPinId ?: return@update state
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex) ?: return@update state
            val updatedPins = cur.pins.map { pin ->
                if (pin.id == pinId) transform(pin) else pin
            }
            updatedPages[state.currentPageIndex] = cur.copy(pins = updatedPins)
            state.copy(pages = updatedPages)
        }
        scheduleSave()
    }

    fun importPhotoForSelectedPin(uri: Uri) {
        val targetPinId = _uiState.value.selectedPinId ?: _uiState.value.currentPage?.pins?.firstOrNull()?.id
            ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, selectedPinId = targetPinId) }
            val savedPath = PinMediaHelper.copyPickedImageToInternal(getApplication(), uri, bitmapCache)
            if (savedPath != null) {
                _uiState.update { state ->
                    val updatedPages = state.pages.toMutableList()
                    val cur = updatedPages.getOrNull(state.currentPageIndex)
                    if (cur != null) {
                        val updatedPins = cur.pins.map { pin ->
                            if (pin.id == targetPinId) {
                                pin.copy(
                                    imagePath = savedPath,
                                    zoom = 1.0f,
                                    offsetX = 0f,
                                    offsetY = 0f,
                                    brightness = 0f
                                )
                            } else pin
                        }
                        updatedPages[state.currentPageIndex] = cur.copy(pins = updatedPins)
                    }
                    state.copy(
                        pages = updatedPages,
                        isBusy = false,
                        snackbarMessage = "Desain berhasil diunggah"
                    )
                }
                scheduleSave()
            } else {
                _uiState.update {
                    it.copy(isBusy = false, snackbarMessage = "Gagal membaca gambar yang dipilih")
                }
            }
        }
    }

    fun importMultiplePhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val savedPaths = uris.mapNotNull { uri ->
                PinMediaHelper.copyPickedImageToInternal(getApplication(), uri, bitmapCache)
            }
            if (savedPaths.isEmpty()) {
                _uiState.update {
                    it.copy(isBusy = false, snackbarMessage = "Gagal membaca gambar yang dipilih")
                }
                return@launch
            }

            _uiState.update { state ->
                val result = distributeImagesAcrossPages(
                    pages = state.pages,
                    currentPageIndex = state.currentPageIndex,
                    selectedPinId = state.selectedPinId,
                    imagePaths = savedPaths,
                    preset = state.selectedPreset,
                    customPreset = state.activeCustomPreset
                )
                val addedPages = result.pages.size - state.pages.size
                val msg = if (addedPages > 0) {
                    "${savedPaths.size} gambar berbeda diunggah (+${addedPages} halaman baru)"
                } else {
                    "${savedPaths.size} gambar berbeda berhasil diunggah"
                }
                state.copy(
                    pages = result.pages,
                    currentPageIndex = result.focusPageIndex,
                    selectedPinId = result.firstFilledPinId ?: state.selectedPinId,
                    isBusy = false,
                    snackbarMessage = msg
                )
            }
            scheduleSave()
        }
    }

    companion object {
        data class BulkDistributionResult(
            val pages: List<PinPage>,
            val focusPageIndex: Int,
            val firstFilledPinId: String?
        )

        fun distributeImagesAcrossPages(
            pages: List<PinPage>,
            currentPageIndex: Int,
            selectedPinId: String?,
            imagePaths: List<String>,
            preset: PinPreset,
            customPreset: CustomPinPreset? = null
        ): BulkDistributionResult {
            if (imagePaths.isEmpty()) {
                return BulkDistributionResult(pages, currentPageIndex, selectedPinId)
            }

            val mutablePages = pages.map { page ->
                page.copy(pins = page.pins.toMutableList())
            }.toMutableList()

            var pathIdx = 0
            var firstFilledPinId: String? = null
            var focusPageIdx = currentPageIndex.coerceIn(0, mutablePages.lastIndex.coerceAtLeast(0))

            // 1. Fill empty slots on currentPage first (starting from selected pin if it is empty)
            val curPage = mutablePages.getOrNull(focusPageIdx)
            if (curPage != null) {
                val pins = curPage.pins.toMutableList()
                val startIdx = pins.indexOfFirst { it.id == selectedPinId }.let { if (it >= 0) it else 0 }
                val orderedIndices = (startIdx until pins.size) + (0 until startIdx)
                for (i in orderedIndices) {
                    if (pathIdx >= imagePaths.size) break
                    if (pins[i].imagePath == null) {
                        val filled = pins[i].copy(
                            imagePath = imagePaths[pathIdx++],
                            zoom = 1.0f,
                            offsetX = 0f,
                            offsetY = 0f,
                            brightness = 0f
                        )
                        pins[i] = filled
                        if (firstFilledPinId == null) firstFilledPinId = filled.id
                    }
                }
                mutablePages[focusPageIdx] = curPage.copy(pins = pins)
            }

            // 2. Fill empty slots on subsequent existing pages if any
            for (pIdx in (focusPageIdx + 1) until mutablePages.size) {
                if (pathIdx >= imagePaths.size) break
                val page = mutablePages[pIdx]
                val pins = page.pins.toMutableList()
                for (i in pins.indices) {
                    if (pathIdx >= imagePaths.size) break
                    if (pins[i].imagePath == null) {
                        val filled = pins[i].copy(
                            imagePath = imagePaths[pathIdx++],
                            zoom = 1.0f,
                            offsetX = 0f,
                            offsetY = 0f,
                            brightness = 0f
                        )
                        pins[i] = filled
                        if (firstFilledPinId == null) {
                            firstFilledPinId = filled.id
                            focusPageIdx = pIdx
                        }
                    }
                }
                mutablePages[pIdx] = page.copy(pins = pins)
            }

            // 3. Create new page(s) with active preset for any remaining images
            val slotCount = customPreset?.count ?: preset.count
            val slotShape = customPreset?.shape ?: preset.shape
            val slotWidth = customPreset?.widthMm ?: preset.diameterMm
            val slotHeight = customPreset?.heightMm ?: preset.heightMm

            while (pathIdx < imagePaths.size) {
                val newPins = List(slotCount) {
                    if (pathIdx < imagePaths.size) {
                        PinItem(
                            shape = slotShape,
                            diameterMm = slotWidth,
                            heightMm = slotHeight,
                            imagePath = imagePaths[pathIdx++]
                        )
                    } else {
                        PinItem(
                            shape = slotShape,
                            diameterMm = slotWidth,
                            heightMm = slotHeight
                        )
                    }
                }
                val newPageIdx = mutablePages.size
                mutablePages.add(PinPage(pins = newPins))
                if (firstFilledPinId == null) {
                    firstFilledPinId = newPins.firstOrNull()?.id
                    focusPageIdx = newPageIdx
                }
            }

            return BulkDistributionResult(
                pages = mutablePages,
                focusPageIndex = focusPageIdx,
                firstFilledPinId = firstFilledPinId
            )
        }
    }

    fun updateTopText(transform: (TextLayerConfig) -> TextLayerConfig) {
        updateSelectedPin { it.copy(topText = transform(it.topText)) }
    }

    fun updateCenterText(transform: (TextLayerConfig) -> TextLayerConfig) {
        updateSelectedPin { it.copy(centerText = transform(it.centerText)) }
    }

    fun updateBottomText(transform: (TextLayerConfig) -> TextLayerConfig) {
        updateSelectedPin { it.copy(bottomText = transform(it.bottomText)) }
    }

    fun copySelectedToAllPinsOnPage() {
        _uiState.update { state ->
            val src = state.selectedPin ?: return@update state
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex) ?: return@update state
            val updatedPins = cur.pins.map { pin ->
                if (pin.id == src.id) pin
                else pin.copy(
                    imagePath = src.imagePath,
                    backgroundColorArgb = src.backgroundColorArgb,
                    zoom = src.zoom,
                    brightness = src.brightness,
                    offsetX = src.offsetX,
                    offsetY = src.offsetY,
                    topText = src.topText,
                    centerText = src.centerText,
                    bottomText = src.bottomText
                )
            }
            updatedPages[state.currentPageIndex] = cur.copy(pins = updatedPins)
            state.copy(
                pages = updatedPages,
                snackbarMessage = "Desain disalin ke ${updatedPins.size} item di halaman ini"
            )
        }
        scheduleSave()
    }

    fun deleteSelectedPin() {
        _uiState.update { state ->
            val pinId = state.selectedPinId ?: return@update state
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex) ?: return@update state
            val oldIndex = cur.pins.indexOfFirst { it.id == pinId }
            val updatedPins = cur.pins.filterNot { it.id == pinId }
            updatedPages[state.currentPageIndex] = cur.copy(pins = updatedPins)
            val nextPinId = updatedPins.getOrNull(oldIndex.coerceAtMost(updatedPins.lastIndex))?.id
            state.copy(
                pages = updatedPages,
                selectedPinId = nextPinId,
                snackbarMessage = "Item dihapus"
            )
        }
        scheduleSave()
    }

    fun resetCurrentPage() {
        _uiState.update { state ->
            val newPins = buildActivePresetPins(state)
            val updatedPages = state.pages.toMutableList()
            val cur = updatedPages.getOrNull(state.currentPageIndex) ?: return@update state
            updatedPages[state.currentPageIndex] = cur.copy(pins = newPins)
            state.copy(
                pages = updatedPages,
                selectedPinId = newPins.firstOrNull()?.id,
                snackbarMessage = "Halaman direset ke ${state.activePresetLabel}"
            )
        }
        scheduleSave()
    }

    fun exportCurrentPagePng() {
        val state = _uiState.value
        val page = state.currentPage ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = PinMediaHelper.exportPageToPng(
                context = getApplication(),
                page = page,
                pageNumber = state.currentPageIndex + 1,
                borderConfig = state.borderConfig,
                bitmapCache = bitmapCache
            )
            result.fold(
                onSuccess = { shareUri ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            lastExportedShareUri = shareUri,
                            snackbarMessage = "Gambar PNG A4 disimpan ke Pictures/PinStudio"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            snackbarMessage = "Gagal menyimpan PNG: ${err.localizedMessage ?: "error"}"
                        )
                    }
                }
            )
        }
    }

    fun printDocument(activity: Activity) {
        val state = _uiState.value
        if (state.pages.isEmpty()) return
        PinMediaHelper.printPages(
            activity = activity,
            pages = state.pages,
            borderConfig = state.borderConfig,
            bitmapCache = bitmapCache
        )
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, lastExportedShareUri = null) }
    }
}
