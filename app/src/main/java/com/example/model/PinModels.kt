package com.example.model

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.util.UUID

enum class PinFontOption(
    val id: String,
    val displayName: String,
    @FontRes val fontRes: Int
) {
    PLUS_JAKARTA("jakarta", "Modern Sans", R.font.plus_jakarta_sans),
    PLAYFAIR("playfair", "Playfair Serif", R.font.playfair_display),
    PACIFICO("pacifico", "Pacifico Script", R.font.pacifico),
    OSWALD("oswald", "Oswald Bold", R.font.oswald),
    FREDOKA("fredoka", "Fredoka Round", R.font.fredoka),
    JETBRAINS_MONO("mono", "Studio Mono", R.font.jetbrains_mono);

    fun loadTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT
    }

    companion object {
        fun fromId(id: String?): PinFontOption {
            return entries.firstOrNull { it.id == id } ?: PLUS_JAKARTA
        }
    }
}

enum class PinShape(val id: String, val label: String) {
    CIRCLE("circle", "Bulat (Pin)"),
    RECTANGLE("rectangle", "Kotak (Foto)");

    companion object {
        fun fromId(id: String?): PinShape {
            return entries.firstOrNull { it.id == id } ?: CIRCLE
        }
    }
}

data class TextLayerConfig(
    val text: String = "",
    val font: PinFontOption = PinFontOption.PLUS_JAKARTA,
    val colorArgb: Int = 0xFF111827.toInt(),
    val fontSizeSp: Float = 12f
)

data class PinItem(
    val id: String = UUID.randomUUID().toString(),
    val shape: PinShape = PinShape.CIRCLE,
    val diameterMm: Float = 44f,
    val heightMm: Float = 44f,
    val imagePath: String? = null,
    val backgroundColorArgb: Int = 0xFFFFFFFF.toInt(),
    val zoom: Float = 1.0f,
    val brightness: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val topText: TextLayerConfig = TextLayerConfig(),
    val centerText: TextLayerConfig = TextLayerConfig(),
    val bottomText: TextLayerConfig = TextLayerConfig()
) {
    val effectiveWidthMm: Float
        get() = diameterMm.coerceIn(15f, 195f)

    val effectiveHeightMm: Float
        get() = if (shape == PinShape.CIRCLE) {
            diameterMm.coerceIn(15f, 195f)
        } else {
            heightMm.coerceIn(15f, 275f)
        }

    val dimensionLabel: String
        get() = if (shape == PinShape.CIRCLE) {
            "${diameterMm.toInt()}mm"
        } else {
            "${diameterMm.toInt()}x${heightMm.toInt()}mm"
        }
}

data class GlobalBorderConfig(
    val borderless: Boolean = false,
    val cutLineColorArgb: Int = 0xFF111827.toInt(),
    val cutLineWidthMm: Float = 0.35f,
    val safeLineColorArgb: Int = 0xFF16A34A.toInt(),
    val safeLineWidthMm: Float = 0.25f,
    val gapMm: Float = 6f
)

enum class PinPreset(
    val id: String,
    val label: String,
    val shape: PinShape,
    val diameterMm: Float,
    val heightMm: Float,
    val count: Int,
    val recommendedGapMm: Float
) {
    PIN_44_3X5("44_3x5", "Pin 44mm (3x5)", PinShape.CIRCLE, 44f, 44f, 15, 6f),
    PIN_58_3X4("58_3x4", "Pin 58mm (3x4)", PinShape.CIRCLE, 58f, 58f, 12, 4f),
    PIN_32_5X7("32_5x7", "Pin 32mm (5x7)", PinShape.CIRCLE, 32f, 32f, 35, 5f),
    PIN_25_6X9("25_6x9", "Pin 25mm (6x9)", PinShape.CIRCLE, 25f, 25f, 54, 4f),
    PIN_75_2X3("75_2x3", "Pin 75mm (2x3)", PinShape.CIRCLE, 75f, 75f, 6, 10f),
    FOTO_3X4("foto_3x4", "Kotak Foto 3x4 cm (5x6)", PinShape.RECTANGLE, 30f, 40f, 30, 5f),
    FOTO_4X6("foto_4x6", "Kotak Foto 4x6 cm (4x4)", PinShape.RECTANGLE, 40f, 60f, 16, 5f),
    FOTO_2R("foto_2r", "Kotak Foto 2R 60x90mm (2x2)", PinShape.RECTANGLE, 60f, 90f, 4, 8f),
    FOTO_4R("foto_4r", "Kotak Foto 4R 102x152mm", PinShape.RECTANGLE, 102f, 152f, 1, 8f);

    companion object {
        fun fromId(id: String?): PinPreset {
            return entries.firstOrNull { it.id == id } ?: PIN_44_3X5
        }
    }
}

data class CustomPinPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val shape: PinShape = PinShape.CIRCLE,
    val widthMm: Float,
    val heightMm: Float,
    val count: Int,
    val gapMm: Float = 6f
) {
    val displayLabel: String
        get() {
            val dim = if (shape == PinShape.CIRCLE) {
                "${widthMm.toInt()}mm"
            } else {
                "${widthMm.toInt()}x${heightMm.toInt()}mm"
            }
            return "$name ($dim • ${count}x)"
        }
}

data class PinPage(
    val id: String = UUID.randomUUID().toString(),
    val pins: List<PinItem> = emptyList()
)

enum class PreviewZoomMode {
    FIT_SCREEN,
    FULL_100
}

enum class EditorTab(val title: String) {
    PRESET("Preset"),
    BORDER("Border"),
    EDITOR("Editor"),
    TEKS("Teks"),
    EKSPOR("Ekspor")
}

enum class StudioLayoutMode {
    AUTO,
    DESKTOP,
    MOBILE
}

object SheetConstants {
    const val A4_WIDTH_MM = 210f
    const val A4_HEIGHT_MM = 297f
    const val SHEET_MARGIN_MM = 12f
    const val SAFE_FACE_RATIO = 0.80f
}
