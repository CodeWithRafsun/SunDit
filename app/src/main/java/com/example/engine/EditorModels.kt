package com.example.engine

import android.graphics.BlendMode
import android.graphics.PorterDuff
import android.os.Build
import java.util.UUID

enum class CanvasPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val width: Int,
    val height: Int,
) {
    INSTAGRAM_POST("ig_post", "Instagram Post", "Square 1:1", 1080, 1080),
    INSTAGRAM_STORY("ig_story", "Instagram Story", "Vertical 9:16", 1080, 1920),
    YOUTUBE_THUMB("yt_thumb", "YouTube Thumbnail", "Landscape 16:9", 1280, 720),
    FACEBOOK_COVER("fb_cover", "Facebook Cover", "Banner", 820, 312),
    A4_DOCUMENT("a4_doc", "A4 Document", "Print Portrait", 1240, 1754),
    CUSTOM("custom", "Custom", "Any Dimensions", 1080, 1080),
}

enum class LayerType(val label: String) {
    BACKGROUND("Background"),
    IMAGE("Image"),
    DRAWING("Drawing"),
    SHAPE("Shape"),
    TEXT("Text"),
    ADJUSTMENT("Adjustment"),
    GROUP("Group"),
}

enum class LayerBlendMode(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    SOFT_LIGHT("Soft Light"),
    HARD_LIGHT("Hard Light"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    DIFFERENCE("Difference"),
    COLOR_DODGE("Color Dodge"),
    COLOR_BURN("Color Burn");

    fun toAndroidBlendMode(): BlendMode? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return when (this) {
            NORMAL -> BlendMode.SRC_OVER
            MULTIPLY -> BlendMode.MULTIPLY
            SCREEN -> BlendMode.SCREEN
            OVERLAY -> BlendMode.OVERLAY
            SOFT_LIGHT -> BlendMode.SOFT_LIGHT
            HARD_LIGHT -> BlendMode.HARD_LIGHT
            DARKEN -> BlendMode.DARKEN
            LIGHTEN -> BlendMode.LIGHTEN
            DIFFERENCE -> BlendMode.DIFFERENCE
            COLOR_DODGE -> BlendMode.COLOR_DODGE
            COLOR_BURN -> BlendMode.COLOR_BURN
        }
    }

    fun toPorterDuffMode(): PorterDuff.Mode = when (this) {
        NORMAL -> PorterDuff.Mode.SRC_OVER
        MULTIPLY -> PorterDuff.Mode.MULTIPLY
        SCREEN -> PorterDuff.Mode.SCREEN
        OVERLAY -> PorterDuff.Mode.OVERLAY
        DARKEN -> PorterDuff.Mode.DARKEN
        LIGHTEN -> PorterDuff.Mode.LIGHTEN
        else -> PorterDuff.Mode.SRC_OVER
    }
}

enum class EditorTool(val label: String, val group: ToolGroup) {
    MOVE("Move", ToolGroup.SELECT),
    RECT_SELECT("Rect Select", ToolGroup.SELECT),
    ELLIPSE_SELECT("Ellipse", ToolGroup.SELECT),
    LASSO("Lasso", ToolGroup.SELECT),
    MAGIC_WAND("Magic Wand", ToolGroup.SELECT),
    CROP("Crop", ToolGroup.SELECT),

    BRUSH("Brush", ToolGroup.DRAW),
    PENCIL("Pencil", ToolGroup.DRAW),
    ERASER("Eraser", ToolGroup.DRAW),
    SOFT_BRUSH("Soft Brush", ToolGroup.DRAW),
    GRADIENT("Gradient", ToolGroup.DRAW),
    BUCKET("Paint Bucket", ToolGroup.DRAW),
    MASK_BRUSH("Mask Brush", ToolGroup.DRAW),

    SHAPE("Shapes", ToolGroup.SHAPE),
    TEXT("Text", ToolGroup.TEXT),
    EYEDROPPER("Eyedropper", ToolGroup.DRAW),
}

enum class ToolGroup(val label: String) {
    SELECT("Select"),
    DRAW("Draw"),
    SHAPE("Shape"),
    TEXT("Text"),
}

enum class ShapeKind(val label: String) {
    RECTANGLE("Rectangle"),
    ROUNDED_RECT("Rounded"),
    CIRCLE("Circle"),
    ELLIPSE("Ellipse"),
    LINE("Line"),
    POLYGON("Polygon"),
    STAR("Star"),
    ARROW("Arrow"),
}

enum class StudioTextAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

enum class SelectionKind {
    NONE,
    RECT,
    ELLIPSE,
    LASSO,
}

enum class ExportFormat(val label: String, val ext: String, val mime: String) {
    PNG("PNG", "png", "image/png"),
    JPG("JPG", "jpg", "image/jpeg"),
    WEBP("WEBP", "webp", "image/webp"),
    PDF("PDF", "pdf", "application/pdf"),
    SVG("SVG", "svg", "image/svg+xml"),
    SUNDIT("SunDit (.sundit)", "sundit", "application/octet-stream"),
}

data class StrokePoint(val x: Float, val y: Float)

data class DrawStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<StrokePoint>,
    val colorArgb: Long = 0xFF3D7BFA,
    val width: Float = 16f,
    val opacity: Float = 1f,
    val hardness: Float = 0.8f,
    val isEraser: Boolean = false,
    val isMaskStroke: Boolean = false,
    val maskReveal: Boolean = false, // false = hide (black), true = reveal (white)
)

data class TextPayload(
    val text: String = "Create Without Limits",
    val fontKey: String = "manrope",
    val fontSize: Float = 72f,
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val letterSpacing: Float = 0f,
    val lineHeightMultiplier: Float = 1.15f,
    val align: StudioTextAlign = StudioTextAlign.CENTER,
    val colorArgb: Long = 0xFFFFFFFF,
    val useGradient: Boolean = false,
    val gradientEndArgb: Long = 0xFFEE3FB3,
    val strokeColorArgb: Long = 0xFF0A0B12,
    val strokeWidth: Float = 0f,
    val shadowColorArgb: Long = 0x99000000,
    val shadowRadius: Float = 0f,
    val backgroundArgb: Long = 0x00000000,
    val isVertical: Boolean = false,
    val curveAngle: Float = 0f, // -180..180 deg arc bend
)

data class ShapePayload(
    val kind: ShapeKind = ShapeKind.ROUNDED_RECT,
    val fillArgb: Long = 0xFF3D7BFA,
    val useGradient: Boolean = false,
    val gradientEndArgb: Long = 0xFF8B5CF6,
    val strokeArgb: Long = 0xFFFFFFFF,
    val strokeWidth: Float = 0f,
    val cornerRadius: Float = 32f,
    val polygonSides: Int = 6,
)

data class AdjustmentParams(
    val brightness: Float = 0f,     // -100..100
    val contrast: Float = 0f,       // -100..100
    val exposure: Float = 0f,       // -100..100
    val saturation: Float = 0f,     // -100..100
    val vibrance: Float = 0f,       // -100..100
    val temperature: Float = 0f,    // -100..100
    val tint: Float = 0f,           // -100..100
    val hue: Float = 0f,            // -180..180
    val gamma: Float = 0f,          // -100..100
    val highlights: Float = 0f,     // -100..100
    val shadows: Float = 0f,        // -100..100
    val blackAndWhite: Boolean = false,
    val grayscale: Boolean = false,
    val invert: Boolean = false,
    val posterizeLevels: Int = 0,   // 0 = off, 2..16
    val thresholdLevel: Int = 0,    // 0 = off, 1..255
) {
    fun isNeutral(): Boolean =
        brightness == 0f && contrast == 0f && exposure == 0f &&
            saturation == 0f && vibrance == 0f && temperature == 0f &&
            tint == 0f && hue == 0f && gamma == 0f &&
            highlights == 0f && shadows == 0f &&
            !blackAndWhite && !grayscale && !invert &&
            posterizeLevels == 0 && thresholdLevel == 0
}

data class FilterParams(
    val gaussianBlur: Float = 0f,   // 0..25
    val motionBlur: Float = 0f,     // 0..25
    val sharpen: Float = 0f,        // 0..100
    val noise: Float = 0f,          // 0..100
    val grain: Float = 0f,          // 0..100
    val vignette: Float = 0f,       // 0..100
    val glow: Float = 0f,           // 0..100
    val emboss: Float = 0f,         // 0..100
    val pixelate: Float = 0f,       // 0..32
    val vintage: Float = 0f,        // 0..100
    val cinematic: Float = 0f,      // 0..100
) {
    fun isNeutral(): Boolean =
        gaussianBlur == 0f && motionBlur == 0f && sharpen == 0f &&
            noise == 0f && grain == 0f && vignette == 0f &&
            glow == 0f && emboss == 0f && pixelate == 0f &&
            vintage == 0f && cinematic == 0f
}

data class GradientFillPayload(
    val startArgb: Long = 0xFF3D7BFA,
    val endArgb: Long = 0xFFEE3FB3,
    val isRadial: Boolean = false,
    val angleDegrees: Float = 135f,
)

data class EditorLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: LayerType,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1f,
    val fillOpacity: Float = 1f,
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 400f,
    val height: Float = 400f,
    val rotation: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val skewX: Float = 0f,
    val skewY: Float = 0f,
    val parentGroupId: String? = null,
    val clippingMask: Boolean = false,
    val hasMask: Boolean = false,
    val maskInverted: Boolean = false,
    val maskFeather: Float = 0f,
    val imagePath: String? = null,       // absolute path inside filesDir/bitmaps/ or res://<name>
    val maskStrokes: List<DrawStroke> = emptyList(),
    val strokes: List<DrawStroke> = emptyList(),
    val text: TextPayload? = null,
    val shape: ShapePayload? = null,
    val backgroundArgb: Long = 0xFF101220,
    val gradient: GradientFillPayload? = null,
    val adjustments: AdjustmentParams = AdjustmentParams(),
    val filters: FilterParams = FilterParams(),
    val shadowEnabled: Boolean = false,
    val shadowColorArgb: Long = 0xAA000000,
    val shadowRadius: Float = 20f,
    val shadowOffsetY: Float = 10f,
)

data class SelectionState(
    val kind: SelectionKind = SelectionKind.NONE,
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
    val lassoPoints: List<StrokePoint> = emptyList(),
    val feather: Float = 0f,
    val inverted: Boolean = false,
) {
    val isActive: Boolean
        get() = when (kind) {
            SelectionKind.NONE -> false
            SelectionKind.RECT, SelectionKind.ELLIPSE -> right > left + 4f && bottom > top + 4f
            SelectionKind.LASSO -> lassoPoints.size >= 3
        }
}

data class StudioDocument(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Project",
    val width: Int = 1080,
    val height: Int = 1080,
    val backgroundArgb: Long = 0xFF101220,
    val isTransparent: Boolean = false,
    val layers: List<EditorLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val selectedLayer: EditorLayer?
        get() = layers.firstOrNull { it.id == selectedLayerId }
}

data class CustomFontEntry(
    val key: String,
    val displayName: String,
    val isImported: Boolean = false,
    val filePath: String? = null,
)
