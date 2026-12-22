package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object ImageEffects {

    fun buildColorMatrix(adj: AdjustmentParams, filters: FilterParams = FilterParams()): ColorMatrix {
        val result = ColorMatrix()

        // Exposure (-100..100 -> scale 0.35..2.4)
        if (adj.exposure != 0f) {
            val scale = 2.0.pow((adj.exposure / 65f).toDouble()).toFloat()
            val m = ColorMatrix(
                floatArrayOf(
                    scale, 0f, 0f, 0f, 0f,
                    0f, scale, 0f, 0f, 0f,
                    0f, 0f, scale, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            result.postConcat(m)
        }

        // Brightness + Highlights + Shadows approximation
        val brightOffset = adj.brightness * 1.6f + adj.shadows * 0.55f + adj.highlights * 0.35f
        val contrastFactor = ((adj.contrast + 100f) / 100f).coerceIn(0.1f, 2.5f)
        val gammaFactor = (1f + adj.gamma / 220f).coerceIn(0.4f, 1.8f)
        val effContrast = contrastFactor * gammaFactor
        if (brightOffset != 0f || effContrast != 1f) {
            val translate = (-0.5f * effContrast + 0.5f) * 255f + brightOffset
            val m = ColorMatrix(
                floatArrayOf(
                    effContrast, 0f, 0f, 0f, translate,
                    0f, effContrast, 0f, 0f, translate,
                    0f, 0f, effContrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            result.postConcat(m)
        }

        // Saturation + Vibrance
        if (adj.saturation != 0f || adj.vibrance != 0f) {
            val sat = (1f + adj.saturation / 100f + adj.vibrance / 160f).coerceIn(0f, 3f)
            val m = ColorMatrix()
            m.setSaturation(sat)
            result.postConcat(m)
        }

        // Temperature & Tint
        if (adj.temperature != 0f || adj.tint != 0f) {
            val temp = adj.temperature * 0.55f
            val tint = adj.tint * 0.45f
            val m = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, temp,
                    0f, 1f, 0f, 0f, tint,
                    0f, 0f, 1f, 0f, -temp,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            result.postConcat(m)
        }

        // Hue Rotation
        if (adj.hue != 0f) {
            val rad = adj.hue * Math.PI.toFloat() / 180f
            val cosV = cos(rad)
            val sinV = sin(rad)
            val lumR = 0.213f
            val lumG = 0.715f
            val lumB = 0.072f
            val m = ColorMatrix(
                floatArrayOf(
                    lumR + cosV * (1 - lumR) + sinV * (-lumR), lumG + cosV * (-lumG) + sinV * (-lumG), lumB + cosV * (-lumB) + sinV * (1 - lumB), 0f, 0f,
                    lumR + cosV * (-lumR) + sinV * 0.143f, lumG + cosV * (1 - lumG) + sinV * 0.140f, lumB + cosV * (-lumB) + sinV * (-0.283f), 0f, 0f,
                    lumR + cosV * (-lumR) + sinV * (-(1 - lumR)), lumG + cosV * (-lumG) + sinV * lumG, lumB + cosV * (1 - lumB) + sinV * lumB, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            result.postConcat(m)
        }

        // Vintage preset grading
        if (filters.vintage > 0f) {
            val a = (filters.vintage / 100f).coerceIn(0f, 1f)
            val sepia = ColorMatrix(
                floatArrayOf(
                    1f - 0.607f * a, 0.769f * a, 0.189f * a, 0f, 8f * a,
                    0.349f * a, 1f - 0.314f * a, 0.168f * a, 0f, 4f * a,
                    0.272f * a, 0.534f * a, 1f - 0.869f * a, 0f, -10f * a,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            result.postConcat(sepia)
        }

        // Cinematic teal-and-warm contrast grading
        if (filters.cinematic > 0f) {
            val a = (filters.cinematic / 100f).coerceIn(0f, 1f)
            val cine = ColorMatrix(
                floatArrayOf(
                    1f + 0.12f * a, 0f, 0f, 0f, -10f * a,
                    0f, 1f + 0.04f * a, 0f, 0f, 2f * a,
                    0f, 0f, 1f + 0.18f * a, 0f, 14f * a,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            result.postConcat(cine)
        }

        // Grayscale / Black & White
        if (adj.grayscale || adj.blackAndWhite) {
            val m = ColorMatrix()
            m.setSaturation(0f)
            result.postConcat(m)
            if (adj.blackAndWhite) {
                val c = 1.38f
                val t = (-0.5f * c + 0.5f) * 255f
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                )
            }
        }

        // Invert
        if (adj.invert) {
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        return result
    }

    fun applyAdjustmentsAndFilters(src: Bitmap, adj: AdjustmentParams, filters: FilterParams): Bitmap {
        val needsMatrix = !adj.isNeutral() || filters.vintage > 0f || filters.cinematic > 0f
        val needsPixelWork = adj.posterizeLevels > 0 || adj.thresholdLevel > 0 ||
            filters.gaussianBlur > 0f || filters.motionBlur > 0f || filters.sharpen > 0f ||
            filters.noise > 0f || filters.grain > 0f || filters.vignette > 0f ||
            filters.glow > 0f || filters.emboss > 0f || filters.pixelate > 0f

        if (!needsMatrix && !needsPixelWork) return src

        var working = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(working)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (needsMatrix) {
            p.colorFilter = ColorMatrixColorFilter(buildColorMatrix(adj, filters))
        }
        c.drawBitmap(src, 0f, 0f, p)

        if (filters.pixelate >= 1f) {
            working = pixelate(working, filters.pixelate.roundToInt().coerceAtLeast(2))
        }
        if (filters.gaussianBlur >= 0.5f) {
            working = fastBoxBlur(working, filters.gaussianBlur.roundToInt().coerceIn(1, 20))
        }
        if (filters.motionBlur >= 0.5f) {
            working = motionBlurHorizontal(working, filters.motionBlur.roundToInt().coerceIn(1, 20))
        }
        if (filters.sharpen >= 1f) {
            working = convolve3x3(
                working,
                strength = (filters.sharpen / 100f).coerceIn(0f, 1f),
                kernel = floatArrayOf(0f, -1f, 0f, -1f, 5f, -1f, 0f, -1f, 0f),
            )
        }
        if (filters.emboss >= 1f) {
            working = convolve3x3(
                working,
                strength = (filters.emboss / 100f).coerceIn(0f, 1f),
                kernel = floatArrayOf(-2f, -1f, 0f, -1f, 1f, 1f, 0f, 1f, 2f),
                bias = 128f,
            )
        }
        if (adj.posterizeLevels in 2..16) {
            working = posterize(working, adj.posterizeLevels)
        }
        if (adj.thresholdLevel in 1..255) {
            working = threshold(working, adj.thresholdLevel)
        }
        if (filters.glow >= 1f) {
            working = applyGlow(working, filters.glow / 100f)
        }
        if (filters.noise >= 1f || filters.grain >= 1f) {
            working = applyNoise(working, (filters.noise + filters.grain * 0.7f).coerceIn(0f, 100f))
        }
        if (filters.vignette >= 1f) {
            applyVignetteInPlace(working, filters.vignette / 100f)
        }
        return working
    }

    private fun pixelate(src: Bitmap, blockSize: Int): Bitmap {
        val w = src.width
        val h = src.height
        val sw = max(1, w / blockSize)
        val sh = max(1, h / blockSize)
        val small = Bitmap.createScaledBitmap(src, sw, sh, false)
        val out = Bitmap.createScaledBitmap(small, w, h, false)
        if (small != src) small.recycle()
        return out
    }

    fun fastBoxBlur(src: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 20)
        // Downsample slightly for fast real-time mobile preview
        val scale = if (src.width > 640 || src.height > 640) 2 else 1
        val w = max(1, src.width / scale)
        val h = max(1, src.height / scale)
        val base = if (scale > 1) Bitmap.createScaledBitmap(src, w, h, true) else src
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        base.getPixels(pixels, 0, w, 0, 0, w, h)
        val effR = max(1, r / scale)

        // Two-pass separable box blur approximates Gaussian smoothly
        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
                val row = y * w
                val count = effR * 2 + 1
                for (dx in -effR..effR) {
                    val px = pixels[row + dx.coerceIn(0, w - 1)]
                    aSum += (px ushr 24) and 0xFF
                    rSum += (px ushr 16) and 0xFF
                    gSum += (px ushr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (x in 0 until w) {
                    temp[row + x] = ((aSum / count) shl 24) or ((rSum / count) shl 16) or
                        ((gSum / count) shl 8) or (bSum / count)
                    val outIdx = (x - effR).coerceIn(0, w - 1)
                    val inIdx = (x + effR + 1).coerceIn(0, w - 1)
                    val pOut = pixels[row + outIdx]
                    val pIn = pixels[row + inIdx]
                    aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                    rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                    gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                    bSum += (pIn and 0xFF) - (pOut and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
                val count = effR * 2 + 1
                for (dy in -effR..effR) {
                    val px = temp[dy.coerceIn(0, h - 1) * w + x]
                    aSum += (px ushr 24) and 0xFF
                    rSum += (px ushr 16) and 0xFF
                    gSum += (px ushr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = ((aSum / count) shl 24) or ((rSum / count) shl 16) or
                        ((gSum / count) shl 8) or (bSum / count)
                    val outY = (y - effR).coerceIn(0, h - 1)
                    val inY = (y + effR + 1).coerceIn(0, h - 1)
                    val pOut = temp[outY * w + x]
                    val pIn = temp[inY * w + x]
                    aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                    rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                    gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                    bSum += (pIn and 0xFF) - (pOut and 0xFF)
                }
            }
        }
        val blurred = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        return if (scale > 1) {
            val up = Bitmap.createScaledBitmap(blurred, src.width, src.height, true)
            blurred.recycle()
            if (base != src) base.recycle()
            up
        } else {
            blurred
        }
    }

    private fun motionBlurHorizontal(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val count = radius * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
            for (dx in -radius..radius) {
                val px = pixels[row + dx.coerceIn(0, w - 1)]
                aSum += (px ushr 24) and 0xFF
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                out[row + x] = ((aSum / count) shl 24) or ((rSum / count) shl 16) or
                    ((gSum / count) shl 8) or (bSum / count)
                val pOut = pixels[row + (x - radius).coerceIn(0, w - 1)]
                val pIn = pixels[row + (x + radius + 1).coerceIn(0, w - 1)]
                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun convolve3x3(src: Bitmap, strength: Float, kernel: FloatArray, bias: Float = 0f): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var rAcc = bias; var gAcc = bias; var bAcc = bias
                var kIdx = 0
                for (ky in -1..1) {
                    val sy = (y + ky).coerceIn(0, h - 1) * w
                    for (kx in -1..1) {
                        val sx = (x + kx).coerceIn(0, w - 1)
                        val px = pixels[sy + sx]
                        val kv = kernel[kIdx++]
                        rAcc += ((px ushr 16) and 0xFF) * kv
                        gAcc += ((px ushr 8) and 0xFF) * kv
                        bAcc += (px and 0xFF) * kv
                    }
                }
                val orig = pixels[y * w + x]
                val a = (orig ushr 24) and 0xFF
                val r = (((orig ushr 16) and 0xFF) * (1 - strength) + rAcc.coerceIn(0f, 255f) * strength).roundToInt()
                val g = (((orig ushr 8) and 0xFF) * (1 - strength) + gAcc.coerceIn(0f, 255f) * strength).roundToInt()
                val b = ((orig and 0xFF) * (1 - strength) + bAcc.coerceIn(0f, 255f) * strength).roundToInt()
                out[y * w + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun posterize(src: Bitmap, levels: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val step = 255f / (levels - 1)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            val r = ((((px ushr 16) and 0xFF) / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
            val g = ((((px ushr 8) and 0xFF) / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
            val b = (((px and 0xFF) / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun threshold(src: Bitmap, level: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            val luma = (((px ushr 16) and 0xFF) * 299 + ((px ushr 8) and 0xFF) * 587 + (px and 0xFF) * 114) / 1000
            val v = if (luma >= level) 255 else 0
            pixels[i] = (a shl 24) or (v shl 16) or (v shl 8) or v
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyGlow(src: Bitmap, intensity: Float): Bitmap {
        val blurred = fastBoxBlur(src, (4 + intensity * 12).roundToInt())
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawBitmap(src, 0f, 0f, null)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (intensity * 180).roundToInt().coerceIn(0, 255)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                blendMode = android.graphics.BlendMode.SCREEN
            }
        }
        c.drawBitmap(blurred, 0f, 0f, p)
        blurred.recycle()
        return out
    }

    private fun applyNoise(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val amp = (amount * 0.9f).roundToInt().coerceAtLeast(1)
        val rng = Random(42)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) continue
            val delta = rng.nextInt(-amp, amp + 1)
            val r = (((px ushr 16) and 0xFF) + delta).coerceIn(0, 255)
            val g = (((px ushr 8) and 0xFF) + delta).coerceIn(0, 255)
            val b = ((px and 0xFF) + delta).coerceIn(0, 255)
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyVignetteInPlace(bitmap: Bitmap, intensity: Float) {
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val radius = max(w, h) * 0.72f
        val c = Canvas(bitmap)
        val alpha = (intensity * 215).roundToInt().coerceIn(0, 255)
        val shader = RadialGradient(
            w / 2f, h / 2f, radius,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 5, 6, 12)),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        c.drawRect(0f, 0f, w, h, p)
    }

    /**
     * Real edge-connected background removal using color-distance BFS from image borders.
     */
    fun removeBackground(src: Bitmap, tolerance: Int = 36): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()
        val tolSq = tolerance * tolerance * 3

        // Sample average border color from 4 corners
        val corners = listOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[h * w - 1],
        )
        val refR = corners.map { Color.red(it) }.average().toInt()
        val refG = corners.map { Color.green(it) }.average().toInt()
        val refB = corners.map { Color.blue(it) }.average().toInt()

        fun matches(idx: Int): Boolean {
            val px = pixels[idx]
            val dr = ((px ushr 16) and 0xFF) - refR
            val dg = ((px ushr 8) and 0xFF) - refG
            val db = (px and 0xFF) - refB
            return (dr * dr + dg * dg + db * db) <= tolSq
        }

        // Seed border pixels
        for (x in 0 until w) {
            val top = x
            val bot = (h - 1) * w + x
            if (matches(top)) { visited[top] = true; queue.add(top) }
            if (matches(bot)) { visited[bot] = true; queue.add(bot) }
        }
        for (y in 0 until h) {
            val left = y * w
            val right = y * w + (w - 1)
            if (!visited[left] && matches(left)) { visited[left] = true; queue.add(left) }
            if (!visited[right] && matches(right)) { visited[right] = true; queue.add(right) }
        }

        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            pixels[idx] = 0x00000000
            val x = idx % w
            val y = idx / w
            if (x > 0 && !visited[idx - 1] && matches(idx - 1)) { visited[idx - 1] = true; queue.add(idx - 1) }
            if (x < w - 1 && !visited[idx + 1] && matches(idx + 1)) { visited[idx + 1] = true; queue.add(idx + 1) }
            if (y > 0 && !visited[idx - w] && matches(idx - w)) { visited[idx - w] = true; queue.add(idx - w) }
            if (y < h - 1 && !visited[idx + w] && matches(idx + w)) { visited[idx + w] = true; queue.add(idx + w) }
        }

        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Real Paint Bucket flood fill with tolerance.
     */
    fun floodFill(src: Bitmap, startX: Int, startY: Int, replacementArgb: Int, tolerance: Int = 28): Bitmap {
        val w = src.width
        val h = src.height
        val sx = startX.coerceIn(0, w - 1)
        val sy = startY.coerceIn(0, h - 1)
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val target = pixels[sy * w + sx]
        if (target == replacementArgb) return src

        val tA = (target ushr 24) and 0xFF
        val tR = (target ushr 16) and 0xFF
        val tG = (target ushr 8) and 0xFF
        val tB = target and 0xFF
        val tolSq = tolerance * tolerance * 4

        fun matches(idx: Int): Boolean {
            val px = pixels[idx]
            val da = ((px ushr 24) and 0xFF) - tA
            val dr = ((px ushr 16) and 0xFF) - tR
            val dg = ((px ushr 8) and 0xFF) - tG
            val db = (px and 0xFF) - tB
            return (da * da + dr * dr + dg * dg + db * db) <= tolSq
        }

        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()
        val seed = sy * w + sx
        visited[seed] = true
        queue.add(seed)
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            pixels[idx] = replacementArgb
            val x = idx % w
            val y = idx / w
            if (x > 0 && !visited[idx - 1] && matches(idx - 1)) { visited[idx - 1] = true; queue.add(idx - 1) }
            if (x < w - 1 && !visited[idx + 1] && matches(idx + 1)) { visited[idx + 1] = true; queue.add(idx + 1) }
            if (y > 0 && !visited[idx - w] && matches(idx - w)) { visited[idx - w] = true; queue.add(idx - w) }
            if (y < h - 1 && !visited[idx + w] && matches(idx + w)) { visited[idx + w] = true; queue.add(idx + w) }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Real Magic Wand bounding box detection around similar-color region.
     */
    fun magicWandBounds(src: Bitmap, startX: Int, startY: Int, tolerance: Int = 32): android.graphics.RectF {
        val w = src.width
        val h = src.height
        val sx = startX.coerceIn(0, w - 1)
        val sy = startY.coerceIn(0, h - 1)
        val target = src.getPixel(sx, sy)
        val tR = Color.red(target)
        val tG = Color.green(target)
        val tB = Color.blue(target)
        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()
        val seed = sy * w + sx
        visited[seed] = true
        queue.add(seed)
        var minX = sx; var maxX = sx; var minY = sy; var maxY = sy
        var steps = 0
        val maxSteps = min(w * h, 180_000)

        while (queue.isNotEmpty() && steps++ < maxSteps) {
            val idx = queue.removeFirst()
            val x = idx % w
            val y = idx / w
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y

            fun check(nx: Int, ny: Int) {
                if (nx !in 0 until w || ny !in 0 until h) return
                val ni = ny * w + nx
                if (visited[ni]) return
                val c = src.getPixel(nx, ny)
                val diff = maxOf(
                    abs(Color.red(c) - tR),
                    abs(Color.green(c) - tG),
                    abs(Color.blue(c) - tB),
                )
                if (diff <= tolerance) {
                    visited[ni] = true
                    queue.add(ni)
                }
            }
            check(x - 1, y); check(x + 1, y); check(x, y - 1); check(x, y + 1)
        }
        return android.graphics.RectF(minX.toFloat(), minY.toFloat(), maxX.toFloat(), maxY.toFloat())
    }
}
