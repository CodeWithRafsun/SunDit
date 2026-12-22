package com.example.engine

import java.util.UUID

data class StudioTemplate(
    val id: String,
    val title: String,
    val category: String,
    val preset: CanvasPreset,
    val previewResName: String?,
    val accentHex: Long,
    val builder: () -> StudioDocument,
)

data class StudioAsset(
    val id: String,
    val title: String,
    val category: AssetCategory,
    val previewColorHex: Long,
    val secondaryColorHex: Long = 0xFF8B5CF6,
    val shapeKind: ShapeKind? = null,
    val gradient: GradientFillPayload? = null,
    val imageResKey: String? = null,
    val stickerText: String? = null,
)

enum class AssetCategory(val label: String) {
    ALL("All"),
    BACKGROUNDS("Backgrounds"),
    GRADIENTS("Gradients"),
    SHAPES("Shapes"),
    FRAMES("Frames"),
    BADGES("Stickers"),
}

object TemplateCatalog {

    val templates: List<StudioTemplate> = listOf(
        StudioTemplate(
            id = "tpl_neon_editorial",
            title = "Neon Editorial Post",
            category = "Social",
            preset = CanvasPreset.INSTAGRAM_POST,
            previewResName = "img_template_editorial",
            accentHex = 0xFFEE3FB3,
            builder = {
                StudioDocument(
                    id = UUID.randomUUID().toString(),
                    name = "Neon Editorial Post",
                    width = 1080,
                    height = 1080,
                    backgroundArgb = 0xFF0A0B12,
                    layers = listOf(
                        EditorLayer(
                            name = "Background",
                            type = LayerType.BACKGROUND,
                            width = 1080f, height = 1080f,
                            backgroundArgb = 0xFF0A0B12,
                            locked = true,
                        ),
                        EditorLayer(
                            name = "Sculpture Backdrop",
                            type = LayerType.IMAGE,
                            x = 0f, y = 0f, width = 1080f, height = 1080f,
                            imagePath = "res://img_template_editorial",
                            filters = FilterParams(vignette = 35f),
                        ),
                        EditorLayer(
                            name = "Accent Frame",
                            type = LayerType.SHAPE,
                            x = 64f, y = 64f, width = 952f, height = 952f,
                            opacity = 0.55f,
                            shape = ShapePayload(
                                kind = ShapeKind.ROUNDED_RECT,
                                fillArgb = 0x00000000,
                                strokeArgb = 0xFF3D7BFA,
                                strokeWidth = 5f,
                                cornerRadius = 36f,
                            ),
                        ),
                        EditorLayer(
                            name = "Headline",
                            type = LayerType.TEXT,
                            x = 70f, y = 760f, width = 940f, height = 190f,
                            text = TextPayload(
                                text = "FUTURE\nEDITORIAL",
                                fontKey = "manrope",
                                fontSize = 92f,
                                isBold = true,
                                lineHeightMultiplier = 0.96f,
                                colorArgb = 0xFFFFFFFF,
                                useGradient = true,
                                gradientEndArgb = 0xFFEE3FB3,
                                shadowRadius = 24f,
                            ),
                        ),
                        EditorLayer(
                            name = "Subtitle Tag",
                            type = LayerType.TEXT,
                            x = 120f, y = 102f, width = 840f, height = 74f,
                            text = TextPayload(
                                text = "SUNDIT STUDIO  ·  ISSUE 04",
                                fontKey = "jetbrains_mono",
                                fontSize = 28f,
                                isBold = false,
                                letterSpacing = 4f,
                                colorArgb = 0xFFD0D4E4,
                                backgroundArgb = 0xAA101220,
                            ),
                        ),
                    ),
                )
            },
        ),
        StudioTemplate(
            id = "tpl_yt_prism",
            title = "Creator Thumbnail",
            category = "YouTube",
            preset = CanvasPreset.YOUTUBE_THUMB,
            previewResName = "img_template_poster",
            accentHex = 0xFF3D7BFA,
            builder = {
                StudioDocument(
                    id = UUID.randomUUID().toString(),
                    name = "Creator Thumbnail",
                    width = 1280,
                    height = 720,
                    backgroundArgb = 0xFF0A0B12,
                    layers = listOf(
                        EditorLayer(
                            name = "Silk Waves",
                            type = LayerType.IMAGE,
                            x = 0f, y = 0f, width = 1280f, height = 720f,
                            imagePath = "res://img_template_poster",
                            adjustments = AdjustmentParams(contrast = 18f, saturation = 15f),
                        ),
                        EditorLayer(
                            name = "Badge Pill",
                            type = LayerType.SHAPE,
                            x = 80f, y = 96f, width = 260f, height = 72f,
                            shape = ShapePayload(
                                kind = ShapeKind.ROUNDED_RECT,
                                fillArgb = 0xFFEE3FB3,
                                useGradient = true,
                                gradientEndArgb = 0xFF8B5CF6,
                                cornerRadius = 36f,
                            ),
                        ),
                        EditorLayer(
                            name = "Badge Text",
                            type = LayerType.TEXT,
                            x = 80f, y = 96f, width = 260f, height = 72f,
                            text = TextPayload(
                                text = "PRO GUIDE",
                                fontKey = "space_grotesk",
                                fontSize = 30f,
                                isBold = true,
                                letterSpacing = 2f,
                            ),
                        ),
                        EditorLayer(
                            name = "Main Title",
                            type = LayerType.TEXT,
                            x = 70f, y = 210f, width = 920f, height = 300f,
                            text = TextPayload(
                                text = "MASTER\nCOLOR GRADING",
                                fontKey = "manrope",
                                fontSize = 98f,
                                isBold = true,
                                align = StudioTextAlign.LEFT,
                                lineHeightMultiplier = 1.0f,
                                strokeColorArgb = 0xFF0A0B12,
                                strokeWidth = 6f,
                                shadowRadius = 26f,
                            ),
                        ),
                    ),
                )
            },
        ),
        StudioTemplate(
            id = "tpl_story_podium",
            title = "Product Drop Story",
            category = "Stories",
            preset = CanvasPreset.INSTAGRAM_STORY,
            previewResName = "img_template_minimal",
            accentHex = 0xFF8B5CF6,
            builder = {
                StudioDocument(
                    id = UUID.randomUUID().toString(),
                    name = "Product Drop Story",
                    width = 1080,
                    height = 1920,
                    backgroundArgb = 0xFF0A0B12,
                    layers = listOf(
                        EditorLayer(
                            name = "Studio Podium",
                            type = LayerType.IMAGE,
                            x = 0f, y = 0f, width = 1080f, height = 1920f,
                            imagePath = "res://img_template_minimal",
                        ),
                        EditorLayer(
                            name = "Display Title",
                            type = LayerType.TEXT,
                            x = 90f, y = 230f, width = 900f, height = 260f,
                            text = TextPayload(
                                text = "MIDNIGHT\nEDITION",
                                fontKey = "playfair_display",
                                fontSize = 112f,
                                isBold = true,
                                lineHeightMultiplier = 1.02f,
                                shadowRadius = 18f,
                            ),
                        ),
                        EditorLayer(
                            name = "Glow Ring",
                            type = LayerType.SHAPE,
                            x = 240f, y = 660f, width = 600f, height = 600f,
                            opacity = 0.7f,
                            blendMode = LayerBlendMode.SCREEN,
                            shape = ShapePayload(
                                kind = ShapeKind.CIRCLE,
                                fillArgb = 0x00000000,
                                strokeArgb = 0xFF3D7BFA,
                                strokeWidth = 8f,
                            ),
                        ),
                        EditorLayer(
                            name = "CTA Button",
                            type = LayerType.SHAPE,
                            x = 240f, y = 1560f, width = 600f, height = 116f,
                            shape = ShapePayload(
                                kind = ShapeKind.ROUNDED_RECT,
                                fillArgb = 0xFF3D7BFA,
                                useGradient = true,
                                gradientEndArgb = 0xFF8B5CF6,
                                cornerRadius = 58f,
                            ),
                        ),
                        EditorLayer(
                            name = "CTA Text",
                            type = LayerType.TEXT,
                            x = 240f, y = 1560f, width = 600f, height = 116f,
                            text = TextPayload(
                                text = "EXPLORE NOW",
                                fontKey = "manrope",
                                fontSize = 40f,
                                letterSpacing = 3f,
                            ),
                        ),
                    ),
                )
            },
        ),
        StudioTemplate(
            id = "tpl_hero_banner",
            title = "Channel Banner",
            category = "Banners",
            preset = CanvasPreset.FACEBOOK_COVER,
            previewResName = "img_hero_studio",
            accentHex = 0xFF3D7BFA,
            builder = {
                StudioDocument(
                    id = UUID.randomUUID().toString(),
                    name = "Channel Banner",
                    width = 820,
                    height = 312,
                    backgroundArgb = 0xFF0A0B12,
                    layers = listOf(
                        EditorLayer(
                            name = "Glass Prism",
                            type = LayerType.IMAGE,
                            x = 0f, y = 0f, width = 820f, height = 312f,
                            imagePath = "res://img_hero_studio",
                        ),
                        EditorLayer(
                            name = "Title",
                            type = LayerType.TEXT,
                            x = 42f, y = 92f, width = 520f, height = 96f,
                            text = TextPayload(
                                text = "SUNDIT STUDIO",
                                fontKey = "manrope",
                                fontSize = 48f,
                                align = StudioTextAlign.LEFT,
                            ),
                        ),
                        EditorLayer(
                            name = "Tagline",
                            type = LayerType.TEXT,
                            x = 42f, y = 178f, width = 460f, height = 50f,
                            text = TextPayload(
                                text = "Create Without Limits.",
                                fontKey = "inter",
                                fontSize = 24f,
                                isBold = false,
                                align = StudioTextAlign.LEFT,
                                colorArgb = 0xFFD0D4E4,
                            ),
                        ),
                    ),
                )
            },
        ),
        StudioTemplate(
            id = "tpl_a4_poster",
            title = "Event Flyer (A4)",
            category = "Print",
            preset = CanvasPreset.A4_DOCUMENT,
            previewResName = "img_template_poster",
            accentHex = 0xFFEE3FB3,
            builder = {
                StudioDocument(
                    id = UUID.randomUUID().toString(),
                    name = "Event Flyer A4",
                    width = 1240,
                    height = 1754,
                    backgroundArgb = 0xFF0A0B12,
                    layers = listOf(
                        EditorLayer(
                            name = "Backdrop Gradient",
                            type = LayerType.BACKGROUND,
                            width = 1240f, height = 1754f,
                            gradient = GradientFillPayload(0xFF0A0B12, 0xFF211740, isRadial = false, angleDegrees = 125f),
                        ),
                        EditorLayer(
                            name = "Art Visual",
                            type = LayerType.IMAGE,
                            x = 90f, y = 260f, width = 1060f, height = 820f,
                            imagePath = "res://img_template_poster",
                        ),
                        EditorLayer(
                            name = "Curved Header",
                            type = LayerType.TEXT,
                            x = 120f, y = 70f, width = 1000f, height = 220f,
                            text = TextPayload(
                                text = "DESIGN SUMMIT",
                                fontKey = "space_grotesk",
                                fontSize = 78f,
                                curveAngle = 28f,
                            ),
                        ),
                        EditorLayer(
                            name = "Footer Info",
                            type = LayerType.TEXT,
                            x = 120f, y = 1200f, width = 1000f, height = 260f,
                            text = TextPayload(
                                text = "DECEMBER 2026\nTOKYO · LIVE STUDIO",
                                fontKey = "jetbrains_mono",
                                fontSize = 44f,
                                lineHeightMultiplier = 1.4f,
                                colorArgb = 0xFFD0D4E4,
                            ),
                        ),
                    ),
                )
            },
        ),
    )

    val assets: List<StudioAsset> = listOf(
        // Backgrounds
        StudioAsset("bg_hero", "Prism Glass", AssetCategory.BACKGROUNDS, 0xFF3D7BFA, imageResKey = "img_hero_studio"),
        StudioAsset("bg_editorial", "Neon Sculpture", AssetCategory.BACKGROUNDS, 0xFFEE3FB3, imageResKey = "img_template_editorial"),
        StudioAsset("bg_minimal", "Studio Podium", AssetCategory.BACKGROUNDS, 0xFF292D3A, imageResKey = "img_template_minimal"),
        StudioAsset("bg_silk", "Chromatic Silk", AssetCategory.BACKGROUNDS, 0xFF8B5CF6, imageResKey = "img_template_poster"),

        // Gradients
        StudioAsset("gr_cobalt", "Electric Cobalt", AssetCategory.GRADIENTS, 0xFF3D7BFA, 0xFF8B5CF6, gradient = GradientFillPayload(0xFF3D7BFA, 0xFF8B5CF6, false, 135f)),
        StudioAsset("gr_magenta", "Cyber Pulse", AssetCategory.GRADIENTS, 0xFF8B5CF6, 0xFFEE3FB3, gradient = GradientFillPayload(0xFF8B5CF6, 0xFFEE3FB3, false, 45f)),
        StudioAsset("gr_midnight", "Obsidian Glow", AssetCategory.GRADIENTS, 0xFF0A0B12, 0xFF1E2D5F, gradient = GradientFillPayload(0xFF0A0B12, 0xFF1E2D5F, true, 0f)),
        StudioAsset("gr_sunset", "Neon Horizon", AssetCategory.GRADIENTS, 0xFFEE3FB3, 0xFFFF9E3D, gradient = GradientFillPayload(0xFFEE3FB3, 0xFFFF9E3D, false, 120f)),
        StudioAsset("gr_aurora", "Aurora Cyan", AssetCategory.GRADIENTS, 0xFF2DD4BF, 0xFF3D7BFA, gradient = GradientFillPayload(0xFF2DD4BF, 0xFF3D7BFA, false, 160f)),

        // Shapes
        StudioAsset("sh_rect", "Rounded Card", AssetCategory.SHAPES, 0xFF3D7BFA, shapeKind = ShapeKind.ROUNDED_RECT),
        StudioAsset("sh_circle", "Orb Circle", AssetCategory.SHAPES, 0xFF8B5CF6, shapeKind = ShapeKind.CIRCLE),
        StudioAsset("sh_poly", "Hexagon", AssetCategory.SHAPES, 0xFFEE3FB3, shapeKind = ShapeKind.POLYGON),
        StudioAsset("sh_star", "Spark Star", AssetCategory.SHAPES, 0xFFFBBF24, shapeKind = ShapeKind.STAR),
        StudioAsset("sh_arrow", "Vector Arrow", AssetCategory.SHAPES, 0xFF2DD4BF, shapeKind = ShapeKind.ARROW),

        // Frames
        StudioAsset("fr_blue", "Cobalt Frame", AssetCategory.FRAMES, 0xFF3D7BFA, shapeKind = ShapeKind.ROUNDED_RECT),
        StudioAsset("fr_magenta", "Magenta Border", AssetCategory.FRAMES, 0xFFEE3FB3, shapeKind = ShapeKind.RECTANGLE),
        StudioAsset("fr_ring", "Halo Ring", AssetCategory.FRAMES, 0xFFFFFFFF, shapeKind = ShapeKind.CIRCLE),

        // Badges / Stickers
        StudioAsset("st_new", "NEW DROP", AssetCategory.BADGES, 0xFFEE3FB3, stickerText = "NEW DROP"),
        StudioAsset("st_pro", "PRO EDITION", AssetCategory.BADGES, 0xFF3D7BFA, stickerText = "PRO EDITION"),
        StudioAsset("st_live", "LIVE NOW", AssetCategory.BADGES, 0xFF2DD4BF, stickerText = "LIVE NOW"),
        StudioAsset("st_limited", "LIMITED", AssetCategory.BADGES, 0xFF8B5CF6, stickerText = "LIMITED"),
    )
}
