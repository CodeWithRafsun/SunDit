package com.example.engine

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lossless serializer for the native SunDit Studio (.sundit) project format.
 * Preserves all layers, editable text, shapes, strokes, masks, blend modes,
 * adjustments, filters, transforms, and optionally embeds bitmaps for portable sharing.
 */
object DocumentSerializer {

    fun toJson(doc: StudioDocument, embedBitmaps: Boolean = false): String {
        val root = JSONObject()
        root.put("format", "sundit-studio")
        root.put("version", 1)
        root.put("id", doc.id)
        root.put("name", doc.name)
        root.put("width", doc.width)
        root.put("height", doc.height)
        root.put("backgroundArgb", doc.backgroundArgb)
        root.put("isTransparent", doc.isTransparent)
        root.put("selectedLayerId", doc.selectedLayerId ?: JSONObject.NULL)
        root.put("updatedAt", doc.updatedAt)

        val layersArr = JSONArray()
        doc.layers.forEach { layer ->
            val obj = JSONObject()
            obj.put("id", layer.id)
            obj.put("name", layer.name)
            obj.put("type", layer.type.name)
            obj.put("visible", layer.visible)
            obj.put("locked", layer.locked)
            obj.put("opacity", layer.opacity.toDouble())
            obj.put("fillOpacity", layer.fillOpacity.toDouble())
            obj.put("blendMode", layer.blendMode.name)
            obj.put("x", layer.x.toDouble())
            obj.put("y", layer.y.toDouble())
            obj.put("width", layer.width.toDouble())
            obj.put("height", layer.height.toDouble())
            obj.put("rotation", layer.rotation.toDouble())
            obj.put("scaleX", layer.scaleX.toDouble())
            obj.put("scaleY", layer.scaleY.toDouble())
            obj.put("flipH", layer.flipH)
            obj.put("flipV", layer.flipV)
            obj.put("skewX", layer.skewX.toDouble())
            obj.put("skewY", layer.skewY.toDouble())
            obj.put("parentGroupId", layer.parentGroupId ?: JSONObject.NULL)
            obj.put("clippingMask", layer.clippingMask)
            obj.put("hasMask", layer.hasMask)
            obj.put("maskInverted", layer.maskInverted)
            obj.put("maskFeather", layer.maskFeather.toDouble())
            obj.put("backgroundArgb", layer.backgroundArgb)
            obj.put("shadowEnabled", layer.shadowEnabled)
            obj.put("shadowColorArgb", layer.shadowColorArgb)
            obj.put("shadowRadius", layer.shadowRadius.toDouble())
            obj.put("shadowOffsetY", layer.shadowOffsetY.toDouble())

            if (layer.imagePath != null) {
                obj.put("imagePath", layer.imagePath)
                if (embedBitmaps && !layer.imagePath.startsWith("res://")) {
                    val f = File(layer.imagePath)
                    if (f.exists() && f.length() < 6_000_000L) {
                        obj.put("imageBase64", Base64.encodeToString(f.readBytes(), Base64.NO_WRAP))
                    }
                }
            }

            obj.put("strokes", strokesToJson(layer.strokes))
            obj.put("maskStrokes", strokesToJson(layer.maskStrokes))

            layer.text?.let { t ->
                obj.put(
                    "text",
                    JSONObject().apply {
                        put("text", t.text)
                        put("fontKey", t.fontKey)
                        put("fontSize", t.fontSize.toDouble())
                        put("isBold", t.isBold)
                        put("isItalic", t.isItalic)
                        put("letterSpacing", t.letterSpacing.toDouble())
                        put("lineHeightMultiplier", t.lineHeightMultiplier.toDouble())
                        put("align", t.align.name)
                        put("colorArgb", t.colorArgb)
                        put("useGradient", t.useGradient)
                        put("gradientEndArgb", t.gradientEndArgb)
                        put("strokeColorArgb", t.strokeColorArgb)
                        put("strokeWidth", t.strokeWidth.toDouble())
                        put("shadowColorArgb", t.shadowColorArgb)
                        put("shadowRadius", t.shadowRadius.toDouble())
                        put("backgroundArgb", t.backgroundArgb)
                        put("isVertical", t.isVertical)
                        put("curveAngle", t.curveAngle.toDouble())
                    }
                )
            }

            layer.shape?.let { s ->
                obj.put(
                    "shape",
                    JSONObject().apply {
                        put("kind", s.kind.name)
                        put("fillArgb", s.fillArgb)
                        put("useGradient", s.useGradient)
                        put("gradientEndArgb", s.gradientEndArgb)
                        put("strokeArgb", s.strokeArgb)
                        put("strokeWidth", s.strokeWidth.toDouble())
                        put("cornerRadius", s.cornerRadius.toDouble())
                        put("polygonSides", s.polygonSides)
                    }
                )
            }

            layer.gradient?.let { g ->
                obj.put(
                    "gradient",
                    JSONObject().apply {
                        put("startArgb", g.startArgb)
                        put("endArgb", g.endArgb)
                        put("isRadial", g.isRadial)
                        put("angleDegrees", g.angleDegrees.toDouble())
                    }
                )
            }

            layer.adjustments.let { a ->
                obj.put(
                    "adjustments",
                    JSONObject().apply {
                        put("brightness", a.brightness.toDouble())
                        put("contrast", a.contrast.toDouble())
                        put("exposure", a.exposure.toDouble())
                        put("saturation", a.saturation.toDouble())
                        put("vibrance", a.vibrance.toDouble())
                        put("temperature", a.temperature.toDouble())
                        put("tint", a.tint.toDouble())
                        put("hue", a.hue.toDouble())
                        put("gamma", a.gamma.toDouble())
                        put("highlights", a.highlights.toDouble())
                        put("shadows", a.shadows.toDouble())
                        put("blackAndWhite", a.blackAndWhite)
                        put("grayscale", a.grayscale)
                        put("invert", a.invert)
                        put("posterizeLevels", a.posterizeLevels)
                        put("thresholdLevel", a.thresholdLevel)
                    }
                )
            }

            layer.filters.let { f ->
                obj.put(
                    "filters",
                    JSONObject().apply {
                        put("gaussianBlur", f.gaussianBlur.toDouble())
                        put("motionBlur", f.motionBlur.toDouble())
                        put("sharpen", f.sharpen.toDouble())
                        put("noise", f.noise.toDouble())
                        put("grain", f.grain.toDouble())
                        put("vignette", f.vignette.toDouble())
                        put("glow", f.glow.toDouble())
                        put("emboss", f.emboss.toDouble())
                        put("pixelate", f.pixelate.toDouble())
                        put("vintage", f.vintage.toDouble())
                        put("cinematic", f.cinematic.toDouble())
                    }
                )
            }
            layersArr.put(obj)
        }
        root.put("layers", layersArr)
        return root.toString()
    }

    fun fromJson(json: String, bitmapDir: File): StudioDocument {
        val root = JSONObject(json)
        val layersArr = root.optJSONArray("layers") ?: JSONArray()
        val layers = mutableListOf<EditorLayer>()
        for (i in 0 until layersArr.length()) {
            val obj = layersArr.getJSONObject(i)
            var imagePath: String? = if (obj.has("imagePath") && !obj.isNull("imagePath")) obj.getString("imagePath") else null
            if (obj.has("imageBase64")) {
                bitmapDir.mkdirs()
                val bytes = Base64.decode(obj.getString("imageBase64"), Base64.DEFAULT)
                val dest = File(bitmapDir, "imported_${obj.getString("id")}.png")
                dest.writeBytes(bytes)
                imagePath = dest.absolutePath
            }
            val textObj = obj.optJSONObject("text")
            val textPayload = textObj?.let { t ->
                TextPayload(
                    text = t.optString("text", "Text"),
                    fontKey = t.optString("fontKey", "manrope"),
                    fontSize = t.optDouble("fontSize", 72.0).toFloat(),
                    isBold = t.optBoolean("isBold", true),
                    isItalic = t.optBoolean("isItalic", false),
                    letterSpacing = t.optDouble("letterSpacing", 0.0).toFloat(),
                    lineHeightMultiplier = t.optDouble("lineHeightMultiplier", 1.15).toFloat(),
                    align = runCatching { StudioTextAlign.valueOf(t.optString("align", "CENTER")) }.getOrDefault(StudioTextAlign.CENTER),
                    colorArgb = t.optLong("colorArgb", 0xFFFFFFFF),
                    useGradient = t.optBoolean("useGradient", false),
                    gradientEndArgb = t.optLong("gradientEndArgb", 0xFFEE3FB3),
                    strokeColorArgb = t.optLong("strokeColorArgb", 0xFF0A0B12),
                    strokeWidth = t.optDouble("strokeWidth", 0.0).toFloat(),
                    shadowColorArgb = t.optLong("shadowColorArgb", 0x99000000),
                    shadowRadius = t.optDouble("shadowRadius", 0.0).toFloat(),
                    backgroundArgb = t.optLong("backgroundArgb", 0x00000000),
                    isVertical = t.optBoolean("isVertical", false),
                    curveAngle = t.optDouble("curveAngle", 0.0).toFloat(),
                )
            }
            val shapeObj = obj.optJSONObject("shape")
            val shapePayload = shapeObj?.let { s ->
                ShapePayload(
                    kind = runCatching { ShapeKind.valueOf(s.optString("kind", "ROUNDED_RECT")) }.getOrDefault(ShapeKind.ROUNDED_RECT),
                    fillArgb = s.optLong("fillArgb", 0xFF3D7BFA),
                    useGradient = s.optBoolean("useGradient", false),
                    gradientEndArgb = s.optLong("gradientEndArgb", 0xFF8B5CF6),
                    strokeArgb = s.optLong("strokeArgb", 0xFFFFFFFF),
                    strokeWidth = s.optDouble("strokeWidth", 0.0).toFloat(),
                    cornerRadius = s.optDouble("cornerRadius", 32.0).toFloat(),
                    polygonSides = s.optInt("polygonSides", 6),
                )
            }
            val gradObj = obj.optJSONObject("gradient")
            val gradPayload = gradObj?.let { g ->
                GradientFillPayload(
                    startArgb = g.optLong("startArgb", 0xFF3D7BFA),
                    endArgb = g.optLong("endArgb", 0xFFEE3FB3),
                    isRadial = g.optBoolean("isRadial", false),
                    angleDegrees = g.optDouble("angleDegrees", 135.0).toFloat(),
                )
            }
            val adjObj = obj.optJSONObject("adjustments")
            val adj = adjObj?.let { a ->
                AdjustmentParams(
                    brightness = a.optDouble("brightness", 0.0).toFloat(),
                    contrast = a.optDouble("contrast", 0.0).toFloat(),
                    exposure = a.optDouble("exposure", 0.0).toFloat(),
                    saturation = a.optDouble("saturation", 0.0).toFloat(),
                    vibrance = a.optDouble("vibrance", 0.0).toFloat(),
                    temperature = a.optDouble("temperature", 0.0).toFloat(),
                    tint = a.optDouble("tint", 0.0).toFloat(),
                    hue = a.optDouble("hue", 0.0).toFloat(),
                    gamma = a.optDouble("gamma", 0.0).toFloat(),
                    highlights = a.optDouble("highlights", 0.0).toFloat(),
                    shadows = a.optDouble("shadows", 0.0).toFloat(),
                    blackAndWhite = a.optBoolean("blackAndWhite", false),
                    grayscale = a.optBoolean("grayscale", false),
                    invert = a.optBoolean("invert", false),
                    posterizeLevels = a.optInt("posterizeLevels", 0),
                    thresholdLevel = a.optInt("thresholdLevel", 0),
                )
            } ?: AdjustmentParams()

            val filtObj = obj.optJSONObject("filters")
            val filt = filtObj?.let { f ->
                FilterParams(
                    gaussianBlur = f.optDouble("gaussianBlur", 0.0).toFloat(),
                    motionBlur = f.optDouble("motionBlur", 0.0).toFloat(),
                    sharpen = f.optDouble("sharpen", 0.0).toFloat(),
                    noise = f.optDouble("noise", 0.0).toFloat(),
                    grain = f.optDouble("grain", 0.0).toFloat(),
                    vignette = f.optDouble("vignette", 0.0).toFloat(),
                    glow = f.optDouble("glow", 0.0).toFloat(),
                    emboss = f.optDouble("emboss", 0.0).toFloat(),
                    pixelate = f.optDouble("pixelate", 0.0).toFloat(),
                    vintage = f.optDouble("vintage", 0.0).toFloat(),
                    cinematic = f.optDouble("cinematic", 0.0).toFloat(),
                )
            } ?: FilterParams()

            layers.add(
                EditorLayer(
                    id = obj.optString("id"),
                    name = obj.optString("name", "Layer"),
                    type = runCatching { LayerType.valueOf(obj.optString("type", "SHAPE")) }.getOrDefault(LayerType.SHAPE),
                    visible = obj.optBoolean("visible", true),
                    locked = obj.optBoolean("locked", false),
                    opacity = obj.optDouble("opacity", 1.0).toFloat(),
                    fillOpacity = obj.optDouble("fillOpacity", 1.0).toFloat(),
                    blendMode = runCatching { LayerBlendMode.valueOf(obj.optString("blendMode", "NORMAL")) }.getOrDefault(LayerBlendMode.NORMAL),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    width = obj.optDouble("width", 400.0).toFloat(),
                    height = obj.optDouble("height", 400.0).toFloat(),
                    rotation = obj.optDouble("rotation", 0.0).toFloat(),
                    scaleX = obj.optDouble("scaleX", 1.0).toFloat(),
                    scaleY = obj.optDouble("scaleY", 1.0).toFloat(),
                    flipH = obj.optBoolean("flipH", false),
                    flipV = obj.optBoolean("flipV", false),
                    skewX = obj.optDouble("skewX", 0.0).toFloat(),
                    skewY = obj.optDouble("skewY", 0.0).toFloat(),
                    parentGroupId = if (obj.has("parentGroupId") && !obj.isNull("parentGroupId")) obj.getString("parentGroupId") else null,
                    clippingMask = obj.optBoolean("clippingMask", false),
                    hasMask = obj.optBoolean("hasMask", false),
                    maskInverted = obj.optBoolean("maskInverted", false),
                    maskFeather = obj.optDouble("maskFeather", 0.0).toFloat(),
                    imagePath = imagePath,
                    strokes = strokesFromJson(obj.optJSONArray("strokes")),
                    maskStrokes = strokesFromJson(obj.optJSONArray("maskStrokes")),
                    text = textPayload,
                    shape = shapePayload,
                    backgroundArgb = obj.optLong("backgroundArgb", 0xFF101220),
                    gradient = gradPayload,
                    adjustments = adj,
                    filters = filt,
                    shadowEnabled = obj.optBoolean("shadowEnabled", false),
                    shadowColorArgb = obj.optLong("shadowColorArgb", 0xAA000000),
                    shadowRadius = obj.optDouble("shadowRadius", 20.0).toFloat(),
                    shadowOffsetY = obj.optDouble("shadowOffsetY", 10.0).toFloat(),
                )
            )
        }
        return StudioDocument(
            id = root.optString("id"),
            name = root.optString("name", "Untitled Project"),
            width = root.optInt("width", 1080),
            height = root.optInt("height", 1080),
            backgroundArgb = root.optLong("backgroundArgb", 0xFF101220),
            isTransparent = root.optBoolean("isTransparent", false),
            layers = layers,
            selectedLayerId = if (root.has("selectedLayerId") && !root.isNull("selectedLayerId")) root.getString("selectedLayerId") else layers.lastOrNull()?.id,
            updatedAt = root.optLong("updatedAt", System.currentTimeMillis()),
        )
    }

    private fun strokesToJson(strokes: List<DrawStroke>): JSONArray {
        val arr = JSONArray()
        strokes.forEach { st ->
            val obj = JSONObject()
            obj.put("id", st.id)
            obj.put("colorArgb", st.colorArgb)
            obj.put("width", st.width.toDouble())
            obj.put("opacity", st.opacity.toDouble())
            obj.put("hardness", st.hardness.toDouble())
            obj.put("isEraser", st.isEraser)
            obj.put("isMaskStroke", st.isMaskStroke)
            obj.put("maskReveal", st.maskReveal)
            val pts = JSONArray()
            st.points.forEach { p ->
                pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
            }
            obj.put("points", pts)
            arr.put(obj)
        }
        return arr
    }

    private fun strokesFromJson(arr: JSONArray?): List<DrawStroke> {
        if (arr == null) return emptyList()
        val result = mutableListOf<DrawStroke>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val ptsArr = obj.optJSONArray("points") ?: JSONArray()
            val pts = mutableListOf<StrokePoint>()
            for (j in 0 until ptsArr.length()) {
                val p = ptsArr.getJSONArray(j)
                pts.add(StrokePoint(p.getDouble(0).toFloat(), p.getDouble(1).toFloat()))
            }
            result.add(
                DrawStroke(
                    id = obj.optString("id"),
                    points = pts,
                    colorArgb = obj.optLong("colorArgb", 0xFF3D7BFA),
                    width = obj.optDouble("width", 16.0).toFloat(),
                    opacity = obj.optDouble("opacity", 1.0).toFloat(),
                    hardness = obj.optDouble("hardness", 0.8).toFloat(),
                    isEraser = obj.optBoolean("isEraser", false),
                    isMaskStroke = obj.optBoolean("isMaskStroke", false),
                    maskReveal = obj.optBoolean("maskReveal", false),
                )
            )
        }
        return result
    }
}
