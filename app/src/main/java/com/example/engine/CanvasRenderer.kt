package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import com.example.R
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object CanvasRenderer {
    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    fun clearCache() {
        bitmapCache.clear()
    }

    fun invalidateImage(path: String) {
        bitmapCache.remove(path)
    }

    fun loadLayerBitmap(context: Context, imagePath: String): Bitmap? {
        bitmapCache[imagePath]?.let { if (!it.isRecycled) return it }
        val bmp = try {
            if (imagePath.startsWith("res://")) {
                val resId = when (imagePath.removePrefix("res://")) {
                    "img_hero_studio" -> R.drawable.img_hero_studio_1797958416275
                    "img_template_editorial" -> R.drawable.img_template_editorial_1797958411179
                    "img_template_minimal" -> R.drawable.img_template_minimal_1797958412537
                    "img_template_poster" -> R.drawable.img_template_poster_1797958412869
                    else -> 0
                }
                if (resId != 0) BitmapFactory.decodeResource(context.resources, resId) else null
            } else {
                val f = File(imagePath)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }
        } catch (_: Exception) {
            null
        }
        if (bmp != null) {
            if (bitmapCache.size > 24) {
                bitmapCache.keys.firstOrNull()?.let { bitmapCache.remove(it) }
            }
            bitmapCache[imagePath] = bmp
        }
        return bmp
    }

    fun renderDocument(
        context: Context,
        document: StudioDocument,
        maxDimension: Int = 1440,
        drawCheckerboard: Boolean = false,
        singleLayerId: String? = null,
        selection: SelectionState? = null,
        checkerAlpha: Float = 1f,
    ): Bitmap {
        val docW = document.width.coerceAtLeast(64)
        val docH = document.height.coerceAtLeast(64)
        val scale = if (max(docW, docH) > maxDimension) {
            maxDimension.toFloat() / max(docW, docH).toFloat()
        } else 1f
        val outW = (docW * scale).roundToInt().coerceAtLeast(1)
        val outH = (docH * scale).roundToInt().coerceAtLeast(1)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        if (drawCheckerboard && document.isTransparent) {
            drawChecker(canvas, outW, outH, max(10f, 16f * scale), checkerAlpha)
        } else if (!document.isTransparent && singleLayerId == null) {
            canvas.drawColor(document.backgroundArgb.toInt())
        }

        canvas.save()
        canvas.scale(scale, scale)

        // Render bottom-to-top
        val visibleLayers = if (singleLayerId != null) {
            document.layers.filter { it.id == singleLayerId }
        } else {
            document.layers.filter { it.visible && it.type != LayerType.GROUP }
        }

        var workingSnapshot: Bitmap? = null
        visibleLayers.forEach { layer ->
            if (layer.type == LayerType.ADJUSTMENT && singleLayerId == null) {
                // Non-destructive adjustment layer applies across canvas below it!
                if (!layer.adjustments.isNeutral() || !layer.filters.isNeutral()) {
                    val temp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    val tc = Canvas(temp)
                    tc.drawBitmap(output, 0f, 0f, null)
                    val processed = ImageEffects.applyAdjustmentsAndFilters(temp, layer.adjustments, layer.filters)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        alpha = (layer.opacity * layer.fillOpacity * 255f).roundToInt().coerceIn(0, 255)
                        applyBlend(this, layer.blendMode)
                    }
                    canvas.save()
                    canvas.setMatrix(Matrix())
                    canvas.drawBitmap(processed, 0f, 0f, p)
                    canvas.restore()
                    temp.recycle()
                    if (processed != temp) processed.recycle()
                }
            } else {
                drawLayer(context, canvas, document, layer)
            }
        }
        workingSnapshot?.recycle()

        if (selection != null && selection.isActive) {
            drawSelectionOverlay(canvas, document, selection, 1f / scale)
        }

        canvas.restore()
        return output
    }

    private fun drawLayer(
        context: Context,
        canvas: Canvas,
        doc: StudioDocument,
        layer: EditorLayer,
    ) {
        val alphaInt = (layer.opacity * layer.fillOpacity * 255f).roundToInt().coerceIn(0, 255)
        if (alphaInt == 0) return

        val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = alphaInt
            applyBlend(this, layer.blendMode)
        }

        val cx = layer.x + layer.width / 2f
        val cy = layer.y + layer.height / 2f

        val needsOffscreen = layer.hasMask || layer.maskStrokes.isNotEmpty() ||
            layer.blendMode != LayerBlendMode.NORMAL || alphaInt < 255 ||
            !layer.adjustments.isNeutral() || !layer.filters.isNeutral()

        val saveCount = if (needsOffscreen) {
            canvas.saveLayer(0f, 0f, doc.width.toFloat(), doc.height.toFloat(), layerPaint)
        } else {
            canvas.save()
        }

        canvas.save()
        canvas.translate(cx, cy)
        if (layer.rotation != 0f) canvas.rotate(layer.rotation)
        val sx = layer.scaleX * if (layer.flipH) -1f else 1f
        val sy = layer.scaleY * if (layer.flipV) -1f else 1f
        if (sx != 1f || sy != 1f) canvas.scale(sx, sy)
        if (layer.skewX != 0f || layer.skewY != 0f) canvas.skew(layer.skewX, layer.skewY)
        canvas.translate(-layer.width / 2f, -layer.height / 2f)

        val rect = RectF(0f, 0f, layer.width, layer.height)

        when (layer.type) {
            LayerType.BACKGROUND -> {
                val g = layer.gradient
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                if (g != null) {
                    paint.shader = buildGradientShader(g, layer.width, layer.height)
                } else {
                    paint.color = layer.backgroundArgb.toInt()
                }
                canvas.drawRect(rect, paint)
            }

            LayerType.IMAGE -> {
                val path = layer.imagePath
                if (path != null) {
                    val raw = loadLayerBitmap(context, path)
                    if (raw != null && !raw.isRecycled) {
                        val processed = if (!layer.adjustments.isNeutral() || !layer.filters.isNeutral()) {
                            ImageEffects.applyAdjustmentsAndFilters(raw, layer.adjustments, layer.filters)
                        } else raw
                        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                        if (layer.shadowEnabled) {
                            imgPaint.setShadowLayer(
                                layer.shadowRadius, 0f, layer.shadowOffsetY, layer.shadowColorArgb.toInt(),
                            )
                        }
                        canvas.drawBitmap(processed, null, rect, imgPaint)
                        if (processed !== raw) processed.recycle()
                    }
                }
            }

            LayerType.SHAPE -> {
                layer.shape?.let { drawShape(canvas, layer, it, rect) }
            }

            LayerType.TEXT -> {
                layer.text?.let { drawTextLayer(context, canvas, layer, it) }
            }

            LayerType.DRAWING -> {
                // Draw gradient fill underneath strokes if present
                layer.gradient?.let { g ->
                    val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = buildGradientShader(g, layer.width, layer.height)
                    }
                    canvas.drawRect(rect, gp)
                }
                // Optional rasterized fill bitmap (e.g. paint bucket)
                layer.imagePath?.let { path ->
                    loadLayerBitmap(context, path)?.let { bmp ->
                        val processed = if (!layer.adjustments.isNeutral() || !layer.filters.isNeutral()) {
                            ImageEffects.applyAdjustmentsAndFilters(bmp, layer.adjustments, layer.filters)
                        } else bmp
                        canvas.drawBitmap(processed, null, rect, null)
                        if (processed !== bmp) processed.recycle()
                    }
                }
                drawStrokes(canvas, layer.strokes, layer.width, layer.height)
            }

            else -> Unit
        }

        // Apply clipping mask effect inside transformed space if enabled
        canvas.restore()

        // Apply Layer Mask (hide/reveal with brush strokes, invert, feather)
        if (layer.hasMask || layer.maskStrokes.isNotEmpty()) {
            drawLayerMask(canvas, doc, layer)
        }

        canvas.restoreToCount(saveCount)
    }

    private fun drawLayerMask(canvas: Canvas, doc: StudioDocument, layer: EditorLayer) {
        val w = doc.width.coerceAtLeast(1)
        val h = doc.height.coerceAtLeast(1)
        val maskBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val mc = Canvas(maskBmp)
        // Base mask: white (opaque = reveal all) or transparent (inverted = hide all until painted)
        if (!layer.maskInverted) {
            mc.drawColor(Color.WHITE)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        layer.maskStrokes.forEach { st ->
            if (st.points.isEmpty()) return@forEach
            paint.strokeWidth = st.width
            val feather = max(layer.maskFeather, (1f - st.hardness) * st.width * 0.6f)
            paint.maskFilter = if (feather > 0.8f) BlurMaskFilter(feather, BlurMaskFilter.Blur.NORMAL) else null
            if (st.maskReveal) {
                paint.xfermode = null
                paint.color = Color.WHITE
            } else {
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                paint.color = Color.BLACK
            }
            val path = buildStrokePath(st.points)
            mc.drawPath(path, paint)
        }
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
        maskBmp.recycle()
    }

    private fun drawStrokes(canvas: Canvas, strokes: List<DrawStroke>, w: Float, h: Float) {
        if (strokes.isEmpty()) return
        val save = canvas.saveLayer(0f, 0f, w, h, null)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { st ->
            if (st.points.isEmpty()) return@forEach
            paint.strokeWidth = st.width.coerceAtLeast(1f)
            paint.color = st.colorArgb.toInt()
            paint.alpha = (st.opacity * 255f).roundToInt().coerceIn(0, 255)
            val blur = ((1f - st.hardness) * st.width * 0.48f)
            paint.maskFilter = if (blur > 0.8f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null
            paint.xfermode = if (st.isEraser) PorterDuffXfermode(PorterDuff.Mode.DST_OUT) else null
            if (st.points.size == 1) {
                val pt = st.points.first()
                paint.style = Paint.Style.FILL
                canvas.drawCircle(pt.x, pt.y, st.width / 2f, paint)
                paint.style = Paint.Style.STROKE
            } else {
                canvas.drawPath(buildStrokePath(st.points), paint)
            }
        }
        canvas.restoreToCount(save)
    }

    private fun buildStrokePath(points: List<StrokePoint>): Path {
        val path = Path()
        path.moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            path.quadTo(prev.x, prev.y, midX, midY)
        }
        val last = points.last()
        path.lineTo(last.x, last.y)
        return path
    }

    private fun drawShape(canvas: Canvas, layer: EditorLayer, shape: ShapePayload, rect: RectF) {
        val path = buildShapePath(shape, rect)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            if (shape.useGradient) {
                shader = LinearGradient(
                    0f, 0f, rect.width(), rect.height(),
                    shape.fillArgb.toInt(), shape.gradientEndArgb.toInt(),
                    Shader.TileMode.CLAMP,
                )
            } else {
                color = shape.fillArgb.toInt()
            }
            if (layer.shadowEnabled) {
                setShadowLayer(layer.shadowRadius, 0f, layer.shadowOffsetY, layer.shadowColorArgb.toInt())
            }
        }
        if (shape.kind != ShapeKind.LINE && shape.kind != ShapeKind.ARROW) {
            canvas.drawPath(path, fillPaint)
        } else {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = max(shape.strokeWidth, 10f)
                color = shape.fillArgb.toInt()
            }
            canvas.drawPath(path, linePaint)
        }

        if (shape.strokeWidth > 0f && shape.kind != ShapeKind.LINE && shape.kind != ShapeKind.ARROW) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = shape.strokeWidth
                color = shape.strokeArgb.toInt()
            }
            canvas.drawPath(path, strokePaint)
        }
    }

    fun buildShapePath(shape: ShapePayload, rect: RectF): Path {
        val p = Path()
        val w = rect.width()
        val h = rect.height()
        val cx = w / 2f
        val cy = h / 2f
        when (shape.kind) {
            ShapeKind.RECTANGLE -> p.addRect(rect, Path.Direction.CW)
            ShapeKind.ROUNDED_RECT -> p.addRoundRect(rect, shape.cornerRadius, shape.cornerRadius, Path.Direction.CW)
            ShapeKind.CIRCLE -> {
                val r = min(w, h) / 2f
                p.addCircle(cx, cy, r, Path.Direction.CW)
            }
            ShapeKind.ELLIPSE -> p.addOval(rect, Path.Direction.CW)
            ShapeKind.LINE -> {
                p.moveTo(0f, cy)
                p.lineTo(w, cy)
            }
            ShapeKind.ARROW -> {
                val head = min(w * 0.28f, h * 0.45f)
                p.moveTo(0f, cy)
                p.lineTo(w - head * 0.2f, cy)
                p.moveTo(w - head, cy - head * 0.7f)
                p.lineTo(w, cy)
                p.lineTo(w - head, cy + head * 0.7f)
            }
            ShapeKind.POLYGON -> {
                val sides = shape.polygonSides.coerceIn(3, 12)
                val r = min(w, h) / 2f
                for (i in 0 until sides) {
                    val angle = (2 * PI * i / sides) - PI / 2
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
            ShapeKind.STAR -> {
                val points = 5
                val outerR = min(w, h) / 2f
                val innerR = outerR * 0.44f
                for (i in 0 until points * 2) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val angle = (PI * i / points) - PI / 2
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
        }
        return p
    }

    private fun drawTextLayer(context: Context, canvas: Canvas, layer: EditorLayer, tp: TextPayload) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textSize = tp.fontSize.coerceAtLeast(10f)
            typeface = FontManager.getTypeface(context, tp.fontKey, tp.isBold, tp.isItalic)
            letterSpacing = tp.letterSpacing / 20f
            textAlign = when (tp.align) {
                StudioTextAlign.LEFT -> Paint.Align.LEFT
                StudioTextAlign.CENTER -> Paint.Align.CENTER
                StudioTextAlign.RIGHT -> Paint.Align.RIGHT
            }
        }

        // Background pill behind text
        if ((tp.backgroundArgb ushr 24) > 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tp.backgroundArgb.toInt()
            }
            canvas.drawRoundRect(RectF(0f, 0f, layer.width, layer.height), 20f, 20f, bgPaint)
        }

        val lines = if (tp.isVertical) {
            tp.text.map { it.toString() }
        } else {
            tp.text.split('\n')
        }
        val lineStep = tp.fontSize * tp.lineHeightMultiplier.coerceIn(0.8f, 2.5f)
        val totalHeight = lineStep * lines.size
        val startY = (layer.height - totalHeight) / 2f + tp.fontSize * 0.85f
        val xPos = when (tp.align) {
            StudioTextAlign.LEFT -> 24f
            StudioTextAlign.CENTER -> layer.width / 2f
            StudioTextAlign.RIGHT -> layer.width - 24f
        }

        if (tp.shadowRadius > 0f) {
            paint.setShadowLayer(tp.shadowRadius, 0f, tp.shadowRadius * 0.35f, tp.shadowColorArgb.toInt())
        }

        // Curved text on path
        if (kotlin.math.abs(tp.curveAngle) > 2f && !tp.isVertical) {
            val path = Path()
            val radius = (layer.width * 1.15f) * (90f / kotlin.math.abs(tp.curveAngle).coerceAtLeast(10f))
            val cy = if (tp.curveAngle > 0) layer.height / 2f + radius * 0.72f else layer.height / 2f - radius * 0.72f
            val oval = RectF(layer.width / 2f - radius, cy - radius, layer.width / 2f + radius, cy + radius)
            val sweep = if (tp.curveAngle > 0) tp.curveAngle else -tp.curveAngle
            val startAngle = if (tp.curveAngle > 0) -90f - sweep / 2f else 90f + sweep / 2f
            path.addArc(oval, startAngle, if (tp.curveAngle > 0) sweep else -sweep)
            paint.textAlign = Paint.Align.CENTER
            if (tp.strokeWidth > 0f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = tp.strokeWidth
                paint.color = tp.strokeColorArgb.toInt()
                paint.shader = null
                canvas.drawTextOnPath(tp.text, path, 0f, 0f, paint)
            }
            paint.style = Paint.Style.FILL
            applyTextFill(paint, tp, layer.width, layer.height)
            canvas.drawTextOnPath(tp.text, path, 0f, 0f, paint)
            return
        }

        lines.forEachIndexed { idx, line ->
            val y = startY + idx * lineStep
            if (tp.strokeWidth > 0f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = tp.strokeWidth
                paint.strokeJoin = Paint.Join.ROUND
                paint.color = tp.strokeColorArgb.toInt()
                paint.shader = null
                canvas.drawText(line, xPos, y, paint)
            }
            paint.style = Paint.Style.FILL
            applyTextFill(paint, tp, layer.width, layer.height)
            canvas.drawText(line, xPos, y, paint)
        }
    }

    private fun applyTextFill(paint: Paint, tp: TextPayload, w: Float, h: Float) {
        if (tp.useGradient) {
            paint.shader = LinearGradient(
                0f, 0f, w, h,
                tp.colorArgb.toInt(), tp.gradientEndArgb.toInt(),
                Shader.TileMode.CLAMP,
            )
        } else {
            paint.shader = null
            paint.color = tp.colorArgb.toInt()
        }
    }

    private fun buildGradientShader(g: GradientFillPayload, w: Float, h: Float): Shader {
        return if (g.isRadial) {
            RadialGradient(
                w / 2f, h / 2f, max(w, h) * 0.65f,
                g.startArgb.toInt(), g.endArgb.toInt(),
                Shader.TileMode.CLAMP,
            )
        } else {
            val rad = g.angleDegrees * PI / 180.0
            val dx = (cos(rad) * w / 2f).toFloat()
            val dy = (sin(rad) * h / 2f).toFloat()
            LinearGradient(
                w / 2f - dx, h / 2f - dy,
                w / 2f + dx, h / 2f + dy,
                g.startArgb.toInt(), g.endArgb.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
    }

    private fun applyBlend(paint: Paint, mode: LayerBlendMode) {
        if (mode == LayerBlendMode.NORMAL) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            paint.blendMode = mode.toAndroidBlendMode()
        } else {
            paint.xfermode = PorterDuffXfermode(mode.toPorterDuffMode())
        }
    }

    private fun drawChecker(canvas: Canvas, w: Int, h: Int, tile: Float, alpha: Float) {
        val a = (alpha * 255f).roundToInt().coerceIn(40, 255)
        val p1 = Paint().apply { color = Color.argb(a, 0x1D, 0x20, 0x30) }
        val p2 = Paint().apply { color = Color.argb(a, 0x2A, 0x2F, 0x42) }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p1)
        var y = 0f
        var row = 0
        while (y < h) {
            var x = if (row % 2 == 0) 0f else tile
            while (x < w) {
                canvas.drawRect(x, y, x + tile, y + tile, p2)
                x += tile * 2
            }
            y += tile
            row++
        }
    }

    private fun drawSelectionOverlay(canvas: Canvas, doc: StudioDocument, sel: SelectionState, invScale: Float) {
        val strokeW = (2.5f * invScale).coerceAtLeast(1.5f)
        val path = Path().apply {
            when (sel.kind) {
                SelectionKind.RECT -> addRect(sel.left, sel.top, sel.right, sel.bottom, Path.Direction.CW)
                SelectionKind.ELLIPSE -> addOval(sel.left, sel.top, sel.right, sel.bottom, Path.Direction.CW)
                SelectionKind.LASSO -> {
                    if (sel.lassoPoints.isNotEmpty()) {
                        moveTo(sel.lassoPoints.first().x, sel.lassoPoints.first().y)
                        sel.lassoPoints.drop(1).forEach { lineTo(it.x, it.y) }
                        close()
                    }
                }
                SelectionKind.NONE -> Unit
            }
        }
        if (sel.inverted) {
            val dim = Paint().apply { color = Color.argb(110, 10, 11, 18) }
            val outer = Path().apply {
                addRect(0f, 0f, doc.width.toFloat(), doc.height.toFloat(), Path.Direction.CW)
                op(path, Path.Op.DIFFERENCE)
            }
            canvas.drawPath(outer, dim)
        }
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeW
            color = Color.WHITE
        }
        val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeW
            color = Color.parseColor("#3D7BFA")
            pathEffect = DashPathEffect(floatArrayOf(12f * invScale, 10f * invScale), 0f)
        }
        canvas.drawPath(path, base)
        canvas.drawPath(path, dash)
    }

    fun buildMaskColorFilterPreview(adj: AdjustmentParams): ColorMatrixColorFilter =
        ColorMatrixColorFilter(ImageEffects.buildColorMatrix(adj))
}
