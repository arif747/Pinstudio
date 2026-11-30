package com.example.data

import android.content.Context
import com.example.model.CustomPinPreset
import com.example.model.GlobalBorderConfig
import com.example.model.PinFontOption
import com.example.model.PinItem
import com.example.model.PinPage
import com.example.model.PinPreset
import com.example.model.PinShape
import com.example.model.TextLayerConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedWorkspace(
    val pages: List<PinPage>,
    val currentPageIndex: Int,
    val borderConfig: GlobalBorderConfig,
    val selectedPreset: PinPreset,
    val customPresets: List<CustomPinPreset> = emptyList(),
    val selectedCustomPresetId: String? = null
)

object PinProjectStore {
    private const val FILE_NAME = "workspace_v1.json"

    fun save(context: Context, workspace: SavedWorkspace) {
        try {
            val root = JSONObject().apply {
                put("currentPageIndex", workspace.currentPageIndex)
                put("selectedPreset", workspace.selectedPreset.id)
                put("selectedCustomPresetId", workspace.selectedCustomPresetId ?: JSONObject.NULL)
                put("borderConfig", JSONObject().apply {
                    put("borderless", workspace.borderConfig.borderless)
                    put("cutLineColorArgb", workspace.borderConfig.cutLineColorArgb)
                    put("cutLineWidthMm", workspace.borderConfig.cutLineWidthMm.toDouble())
                    put("safeLineColorArgb", workspace.borderConfig.safeLineColorArgb)
                    put("safeLineWidthMm", workspace.borderConfig.safeLineWidthMm.toDouble())
                    put("gapMm", workspace.borderConfig.gapMm.toDouble())
                })
                put("customPresets", JSONArray().apply {
                    workspace.customPresets.forEach { preset ->
                        put(customPresetToJson(preset))
                    }
                })
                put("pages", JSONArray().apply {
                    workspace.pages.forEach { page ->
                        put(JSONObject().apply {
                            put("id", page.id)
                            put("pins", JSONArray().apply {
                                page.pins.forEach { pin ->
                                    put(pinToJson(pin))
                                }
                            })
                        })
                    }
                })
            }
            File(context.filesDir, FILE_NAME).writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    fun load(context: Context): SavedWorkspace? {
        return try {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return null
            val root = JSONObject(file.readText())
            val borderObj = root.getJSONObject("borderConfig")
            val borderConfig = GlobalBorderConfig(
                borderless = borderObj.optBoolean("borderless", false),
                cutLineColorArgb = borderObj.optInt("cutLineColorArgb", 0xFF111827.toInt()),
                cutLineWidthMm = borderObj.optDouble("cutLineWidthMm", 0.35).toFloat(),
                safeLineColorArgb = borderObj.optInt("safeLineColorArgb", 0xFF16A34A.toInt()),
                safeLineWidthMm = borderObj.optDouble("safeLineWidthMm", 0.25).toFloat(),
                gapMm = borderObj.optDouble("gapMm", 6.0).toFloat()
            )
            val customPresetsArray = root.optJSONArray("customPresets")
            val customPresets = buildList {
                if (customPresetsArray != null) {
                    for (i in 0 until customPresetsArray.length()) {
                        add(jsonToCustomPreset(customPresetsArray.getJSONObject(i)))
                    }
                }
            }
            val rawCustomPresetId = if (root.isNull("selectedCustomPresetId")) {
                null
            } else {
                root.optString("selectedCustomPresetId", "").takeIf { id ->
                    id.isNotBlank() && customPresets.any { it.id == id }
                }
            }
            val pagesArray = root.getJSONArray("pages")
            val pages = buildList {
                for (i in 0 until pagesArray.length()) {
                    val pObj = pagesArray.getJSONObject(i)
                    val pinsArray = pObj.getJSONArray("pins")
                    val pins = buildList {
                        for (j in 0 until pinsArray.length()) {
                            add(jsonToPin(pinsArray.getJSONObject(j)))
                        }
                    }
                    add(PinPage(id = pObj.getString("id"), pins = pins))
                }
            }
            if (pages.isEmpty()) return null
            SavedWorkspace(
                pages = pages,
                currentPageIndex = root.optInt("currentPageIndex", 0).coerceIn(0, pages.lastIndex),
                borderConfig = borderConfig,
                selectedPreset = PinPreset.fromId(root.optString("selectedPreset")),
                customPresets = customPresets,
                selectedCustomPresetId = rawCustomPresetId
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun customPresetToJson(preset: CustomPinPreset): JSONObject = JSONObject().apply {
        put("id", preset.id)
        put("name", preset.name)
        put("shape", preset.shape.id)
        put("widthMm", preset.widthMm.toDouble())
        put("heightMm", preset.heightMm.toDouble())
        put("count", preset.count)
        put("gapMm", preset.gapMm.toDouble())
    }

    private fun jsonToCustomPreset(obj: JSONObject): CustomPinPreset {
        val w = obj.optDouble("widthMm", 44.0).toFloat().coerceIn(15f, 195f)
        val shape = PinShape.fromId(obj.optString("shape"))
        val h = obj.optDouble("heightMm", w.toDouble()).toFloat().coerceIn(15f, 275f)
        return CustomPinPreset(
            id = obj.getString("id"),
            name = obj.optString("name", "Preset Custom"),
            shape = shape,
            widthMm = w,
            heightMm = if (shape == PinShape.CIRCLE) w else h,
            count = obj.optInt("count", 15).coerceIn(1, 80),
            gapMm = obj.optDouble("gapMm", 6.0).toFloat().coerceIn(1f, 20f)
        )
    }

    private fun pinToJson(pin: PinItem): JSONObject = JSONObject().apply {
        put("id", pin.id)
        put("shape", pin.shape.id)
        put("diameterMm", pin.diameterMm.toDouble())
        put("heightMm", pin.heightMm.toDouble())
        put("imagePath", pin.imagePath ?: JSONObject.NULL)
        put("backgroundColorArgb", pin.backgroundColorArgb)
        put("zoom", pin.zoom.toDouble())
        put("brightness", pin.brightness.toDouble())
        put("offsetX", pin.offsetX.toDouble())
        put("offsetY", pin.offsetY.toDouble())
        put("topText", textLayerToJson(pin.topText))
        put("centerText", textLayerToJson(pin.centerText))
        put("bottomText", textLayerToJson(pin.bottomText))
    }

    private fun textLayerToJson(layer: TextLayerConfig): JSONObject = JSONObject().apply {
        put("text", layer.text)
        put("font", layer.font.id)
        put("colorArgb", layer.colorArgb)
        put("fontSizeSp", layer.fontSizeSp.toDouble())
    }

    private fun jsonToPin(obj: JSONObject): PinItem {
        val rawPath = if (obj.isNull("imagePath")) null else obj.optString("imagePath", "")
        val validPath = rawPath?.takeIf { it.isNotBlank() && File(it).exists() }
        val widthMm = obj.optDouble("diameterMm", 44.0).toFloat()
        val shape = PinShape.fromId(obj.optString("shape"))
        val heightMm = obj.optDouble("heightMm", widthMm.toDouble()).toFloat()
        return PinItem(
            id = obj.getString("id"),
            shape = shape,
            diameterMm = widthMm,
            heightMm = if (shape == PinShape.CIRCLE) widthMm else heightMm,
            imagePath = validPath,
            backgroundColorArgb = obj.optInt("backgroundColorArgb", 0xFFFFFFFF.toInt()),
            zoom = obj.optDouble("zoom", 1.0).toFloat(),
            brightness = obj.optDouble("brightness", 0.0).toFloat(),
            offsetX = obj.optDouble("offsetX", 0.0).toFloat(),
            offsetY = obj.optDouble("offsetY", 0.0).toFloat(),
            topText = jsonToTextLayer(obj.optJSONObject("topText")),
            centerText = jsonToTextLayer(obj.optJSONObject("centerText")),
            bottomText = jsonToTextLayer(obj.optJSONObject("bottomText"))
        )
    }

    private fun jsonToTextLayer(obj: JSONObject?): TextLayerConfig {
        if (obj == null) return TextLayerConfig()
        return TextLayerConfig(
            text = obj.optString("text", ""),
            font = PinFontOption.fromId(obj.optString("font")),
            colorArgb = obj.optInt("colorArgb", 0xFF111827.toInt()),
            fontSizeSp = obj.optDouble("fontSizeSp", 12.0).toFloat()
        )
    }
}
