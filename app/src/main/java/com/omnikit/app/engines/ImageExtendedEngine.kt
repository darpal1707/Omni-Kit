package com.omnikit.app.engines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object ImageExtendedEngine {

    // ==================== PIXEL EFFECTS & FILTERS ====================

    fun applyEffect(
        src: Bitmap,
        effect: String,
        intensity: Float = 0.5f,
        primaryColor: Int = Color.parseColor("#4F46E5"),
        secondaryColor: Int = Color.parseColor("#FDE047")
    ): Bitmap {
        val work = downscaleIfHuge(src, 1280)
        return when (effect) {
            "Grayscale" -> applyColorMatrix(work, ColorMatrix().apply { setSaturation(0f) })
            "Sepia" -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                cm.postConcat(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, 35f, 0f, 1f, 0f, 0f, 15f, 0f, 0f, 1f, 0f, -20f, 0f, 0f, 0f, 1f, 0f)))
                applyColorMatrix(work, cm)
            }
            "Invert" -> applyColorMatrix(
                work,
                ColorMatrix(floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f))
            )
            "Duotone" -> duotone(work, primaryColor, secondaryColor)
            "Posterize" -> posterize(work, (2 + ((1f - intensity) * 8).roundToInt()).coerceIn(2, 12))
            "Threshold" -> threshold(work, (intensity * 255).roundToInt().coerceIn(10, 245))
            "Emboss" -> convolve3x3(work, floatArrayOf(-2f, -1f, 0f, -1f, 1f, 1f, 0f, 1f, 2f), bias = 128f)
            "Edges" -> sobelEdges(work)
            "Sketch" -> pencilSketch(work)
            "Halftone" -> halftone(work, (6 + (intensity * 14).roundToInt()).coerceIn(6, 22))
            "Pixelate" -> pixelateWhole(work, (6 + (intensity * 28).roundToInt()).coerceIn(4, 40))
            "Colorize" -> colorize(work, primaryColor, intensity.coerceIn(0.15f, 1f))
            "Vignette" -> vignette(work, intensity.coerceIn(0.1f, 1f))
            "Film Grain" -> filmGrain(work, (intensity * 65).roundToInt().coerceIn(5, 80))
            "Blur" -> boxBlur(work, (2 + (intensity * 12).roundToInt()).coerceIn(1, 16))
            "Sharpen" -> {
                val s = 1f + intensity * 3f
                val e = -intensity * 0.75f
                convolve3x3(work, floatArrayOf(0f, e, 0f, e, s, e, 0f, e, 0f))
            }
            "Gamma" -> gammaCorrect(work, (0.3f + intensity * 2.4f).coerceIn(0.25f, 3.0f))
            "Hue Shift" -> hueShift(work, intensity * 360f)
            "Solarize" -> solarize(work, (intensity * 255).roundToInt().coerceIn(30, 230))
            "Protanopia", "Deuteranopia", "Tritanopia", "Achromatopsia" -> simulateColorBlindness(work, effect)
            else -> work.copy(Bitmap.Config.ARGB_8888, true)
        }
    }

    private fun downscaleIfHuge(src: Bitmap, maxDim: Int): Bitmap {
        val m = max(src.width, src.height)
        if (m <= maxDim) return src
        val ratio = maxDim.toFloat() / m
        return Bitmap.createScaledBitmap(src, (src.width * ratio).roundToInt().coerceAtLeast(1), (src.height * ratio).roundToInt().coerceAtLeast(1), true)
    }

    private fun applyColorMatrix(src: Bitmap, cm: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    fun duotone(src: Bitmap, shadowColor: Int, highlightColor: Int): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val sr = Color.red(shadowColor); val sg = Color.green(shadowColor); val sb = Color.blue(shadowColor)
        val hr = Color.red(highlightColor); val hg = Color.green(highlightColor); val hb = Color.blue(highlightColor)
        for (i in px.indices) {
            val p = px[i]; val a = Color.alpha(p)
            val lum = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f
            val r = (sr + (hr - sr) * lum).roundToInt().coerceIn(0, 255)
            val g = (sg + (hg - sg) * lum).roundToInt().coerceIn(0, 255)
            val b = (sb + (hb - sb) * lum).roundToInt().coerceIn(0, 255)
            px[i] = Color.argb(a, r, g, b)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun posterize(src: Bitmap, levels: Int): Bitmap {
        val lv = levels.coerceIn(2, 16)
        val step = 255f / (lv - 1)
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val r = (((Color.red(p) / step).roundToInt()) * step).roundToInt().coerceIn(0, 255)
            val g = (((Color.green(p) / step).roundToInt()) * step).roundToInt().coerceIn(0, 255)
            val b = (((Color.blue(p) / step).roundToInt()) * step).roundToInt().coerceIn(0, 255)
            px[i] = Color.argb(Color.alpha(p), r, g, b)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun threshold(src: Bitmap, cutoff: Int): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val lum = (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)).roundToInt()
            val v = if (lum >= cutoff) 255 else 0
            px[i] = Color.argb(Color.alpha(p), v, v, v)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun convolve3x3(src: Bitmap, k: FloatArray, bias: Float = 0f): Bitmap {
        val w = src.width; val h = src.height
        val inp = IntArray(w * h); src.getPixels(inp, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var sr = bias; var sg = bias; var sb = bias
                var ki = 0
                for (dy in -1..1) {
                    val py = (y + dy).coerceIn(0, h - 1) * w
                    for (dx in -1..1) {
                        val p = inp[py + (x + dx).coerceIn(0, w - 1)]
                        val kv = k[ki++]
                        sr += Color.red(p) * kv
                        sg += Color.green(p) * kv
                        sb += Color.blue(p) * kv
                    }
                }
                out[y * w + x] = Color.argb(Color.alpha(inp[y * w + x]), sr.roundToInt().coerceIn(0, 255), sg.roundToInt().coerceIn(0, 255), sb.roundToInt().coerceIn(0, 255))
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(out, 0, w, 0, 0, w, h) }
    }

    fun sobelEdges(src: Bitmap): Bitmap {
        val w = src.width; val h = src.height
        val inp = IntArray(w * h); src.getPixels(inp, 0, w, 0, 0, w, h)
        val gray = IntArray(w * h) { i ->
            val p = inp[i]
            (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)).roundToInt()
        }
        val out = IntArray(w * h)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val gx = -gray[(y - 1) * w + x - 1] + gray[(y - 1) * w + x + 1] -
                    2 * gray[y * w + x - 1] + 2 * gray[y * w + x + 1] -
                    gray[(y + 1) * w + x - 1] + gray[(y + 1) * w + x + 1]
                val gy = -gray[(y - 1) * w + x - 1] - 2 * gray[(y - 1) * w + x] - gray[(y - 1) * w + x + 1] +
                    gray[(y + 1) * w + x - 1] + 2 * gray[(y + 1) * w + x] + gray[(y + 1) * w + x + 1]
                val mag = sqrt((gx * gx + gy * gy).toDouble()).roundToInt().coerceIn(0, 255)
                out[y * w + x] = Color.argb(255, mag, mag, mag)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(out, 0, w, 0, 0, w, h) }
    }

    fun pencilSketch(src: Bitmap): Bitmap {
        val grayBmp = applyColorMatrix(src, ColorMatrix().apply { setSaturation(0f) })
        val invBmp = applyColorMatrix(grayBmp, ColorMatrix(floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f)))
        val blurred = boxBlur(invBmp, 5)
        val w = src.width; val h = src.height
        val gPx = IntArray(w * h); grayBmp.getPixels(gPx, 0, w, 0, 0, w, h)
        val bPx = IntArray(w * h); blurred.getPixels(bPx, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (i in gPx.indices) {
            val base = Color.red(gPx[i])
            val blend = Color.red(bPx[i])
            val v = if (blend >= 255) 255 else min(255, (base * 256) / (255 - blend).coerceAtLeast(1))
            out[i] = Color.argb(Color.alpha(gPx[i]), v, v, v)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(out, 0, w, 0, 0, w, h) }
    }

    fun halftone(src: Bitmap, cellSize: Int): Bitmap {
        val w = src.width; val h = src.height
        val step = cellSize.coerceIn(5, 28)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        for (y in 0 until h step step) {
            for (x in 0 until w step step) {
                val cx = min(x + step / 2, w - 1)
                val cy = min(y + step / 2, h - 1)
                val p = src.getPixel(cx, cy)
                val lum = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f
                val r = (1f - lum) * (step * 0.52f)
                if (r > 0.5f) c.drawCircle(cx.toFloat(), cy.toFloat(), r, paint)
            }
        }
        return out
    }

    fun pixelateWhole(src: Bitmap, blockSize: Int): Bitmap {
        val bs = blockSize.coerceIn(2, 64)
        val smallW = (src.width / bs).coerceAtLeast(1)
        val smallH = (src.height / bs).coerceAtLeast(1)
        val tiny = Bitmap.createScaledBitmap(src, smallW, smallH, false)
        return Bitmap.createScaledBitmap(tiny, src.width, src.height, false)
    }

    fun colorize(src: Bitmap, tintColor: Int, strength: Float): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val tr = Color.red(tintColor); val tg = Color.green(tintColor); val tb = Color.blue(tintColor)
        for (i in px.indices) {
            val p = px[i]
            val lum = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f
            val cr = (tr * lum).roundToInt()
            val cg = (tg * lum).roundToInt()
            val cb = (tb * lum).roundToInt()
            val r = (Color.red(p) * (1f - strength) + cr * strength).roundToInt().coerceIn(0, 255)
            val g = (Color.green(p) * (1f - strength) + cg * strength).roundToInt().coerceIn(0, 255)
            val b = (Color.blue(p) * (1f - strength) + cb * strength).roundToInt().coerceIn(0, 255)
            px[i] = Color.argb(Color.alpha(p), r, g, b)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun vignette(src: Bitmap, strength: Float): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val cx = out.width / 2f; val cy = out.height / 2f
        val rad = sqrt(cx * cx + cy * cy).coerceAtLeast(1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, rad,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb((strength * 220).roundToInt().coerceIn(0, 240), 0, 0, 0)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), paint)
        return out
    }

    fun filmGrain(src: Bitmap, amount: Int): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val rng = Random(42L)
        for (i in px.indices) {
            val p = px[i]
            val n = rng.nextInt(amount * 2 + 1) - amount
            px[i] = Color.argb(
                Color.alpha(p),
                (Color.red(p) + n).coerceIn(0, 255),
                (Color.green(p) + n).coerceIn(0, 255),
                (Color.blue(p) + n).coerceIn(0, 255)
            )
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun boxBlur(src: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 20)
        val w = src.width; val h = src.height
        val inp = IntArray(w * h); src.getPixels(inp, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val out = IntArray(w * h)
        val win = 2 * r + 1
        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var sr = 0; var sg = 0; var sb = 0; var sa = 0
                for (dx in -r..r) {
                    val p = inp[row + (x + dx).coerceIn(0, w - 1)]
                    sa += Color.alpha(p); sr += Color.red(p); sg += Color.green(p); sb += Color.blue(p)
                }
                tmp[row + x] = Color.argb(sa / win, sr / win, sg / win, sb / win)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            for (y in 0 until h) {
                var sr = 0; var sg = 0; var sb = 0; var sa = 0
                for (dy in -r..r) {
                    val p = tmp[(y + dy).coerceIn(0, h - 1) * w + x]
                    sa += Color.alpha(p); sr += Color.red(p); sg += Color.green(p); sb += Color.blue(p)
                }
                out[y * w + x] = Color.argb(sa / win, sr / win, sg / win, sb / win)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(out, 0, w, 0, 0, w, h) }
    }

    fun gammaCorrect(src: Bitmap, gamma: Float): Bitmap {
        val invG = 1.0 / gamma.coerceIn(0.2f, 4f)
        val lut = IntArray(256) { i -> ((i / 255.0).pow(invG) * 255.0).roundToInt().coerceIn(0, 255) }
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            px[i] = Color.argb(Color.alpha(p), lut[Color.red(p)], lut[Color.green(p)], lut[Color.blue(p)])
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun hueShift(src: Bitmap, shiftDeg: Float): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val hsv = FloatArray(3)
        for (i in px.indices) {
            val p = px[i]
            Color.colorToHSV(p, hsv)
            hsv[0] = (hsv[0] + shiftDeg) % 360f
            if (hsv[0] < 0f) hsv[0] += 360f
            px[i] = Color.HSVToColor(Color.alpha(p), hsv)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun solarize(src: Bitmap, cutoff: Int): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val r = Color.red(p).let { if (it > cutoff) 255 - it else it }
            val g = Color.green(p).let { if (it > cutoff) 255 - it else it }
            val b = Color.blue(p).let { if (it > cutoff) 255 - it else it }
            px[i] = Color.argb(Color.alpha(p), r, g, b)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun simulateColorBlindness(src: Bitmap, type: String): Bitmap {
        val m = when (type) {
            "Protanopia" -> floatArrayOf(
                0.567f, 0.433f, 0f, 0f, 0f,
                0.558f, 0.442f, 0f, 0f, 0f,
                0f, 0.242f, 0.758f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            "Deuteranopia" -> floatArrayOf(
                0.625f, 0.375f, 0f, 0f, 0f,
                0.700f, 0.300f, 0f, 0f, 0f,
                0f, 0.300f, 0.700f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            "Tritanopia" -> floatArrayOf(
                0.950f, 0.050f, 0f, 0f, 0f,
                0f, 0.433f, 0.567f, 0f, 0f,
                0f, 0.475f, 0.525f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            else -> floatArrayOf(
                0.299f, 0.587f, 0.114f, 0f, 0f,
                0.299f, 0.587f, 0.114f, 0f, 0f,
                0.299f, 0.587f, 0.114f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        }
        return applyColorMatrix(src, ColorMatrix(m))
    }

    // ==================== REDACTION, WATERMARK REMOVAL & CUTOUTS ====================

    fun applyRegionOp(
        src: Bitmap,
        leftFrac: Float,
        topFrac: Float,
        widthFrac: Float,
        heightFrac: Float,
        op: String // "Blur", "Pixelate", "Black Box", "Inpaint"
    ): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val x = (out.width * leftFrac.coerceIn(0f, 0.95f)).roundToInt()
        val y = (out.height * topFrac.coerceIn(0f, 0.95f)).roundToInt()
        val rw = (out.width * widthFrac.coerceIn(0.05f, 1f)).roundToInt().coerceAtMost(out.width - x).coerceAtLeast(1)
        val rh = (out.height * heightFrac.coerceIn(0.05f, 1f)).roundToInt().coerceAtMost(out.height - y).coerceAtLeast(1)
        val canvas = Canvas(out)
        when (op) {
            "Black Box" -> {
                canvas.drawRect(x.toFloat(), y.toFloat(), (x + rw).toFloat(), (y + rh).toFloat(), Paint().apply { color = Color.BLACK })
            }
            "Pixelate" -> {
                val crop = Bitmap.createBitmap(out, x, y, rw, rh)
                val pix = pixelateWhole(crop, max(8, min(rw, rh) / 8))
                canvas.drawBitmap(pix, x.toFloat(), y.toFloat(), null)
            }
            "Inpaint" -> {
                // Smooth bilinear boundary interpolation from surrounding border pixels
                val px = IntArray(rw * rh)
                val topRow = IntArray(rw) { dx -> out.getPixel((x + dx).coerceIn(0, out.width - 1), (y - 1).coerceIn(0, out.height - 1)) }
                val botRow = IntArray(rw) { dx -> out.getPixel((x + dx).coerceIn(0, out.width - 1), (y + rh).coerceIn(0, out.height - 1)) }
                val leftCol = IntArray(rh) { dy -> out.getPixel((x - 1).coerceIn(0, out.width - 1), (y + dy).coerceIn(0, out.height - 1)) }
                val rightCol = IntArray(rh) { dy -> out.getPixel((x + rw).coerceIn(0, out.width - 1), (y + dy).coerceIn(0, out.height - 1)) }
                for (dy in 0 until rh) {
                    val ty = dy.toFloat() / rh.coerceAtLeast(1)
                    for (dx in 0 until rw) {
                        val tx = dx.toFloat() / rw.coerceAtLeast(1)
                        val r = ((Color.red(topRow[dx]) * (1f - ty) + Color.red(botRow[dx]) * ty + Color.red(leftCol[dy]) * (1f - tx) + Color.red(rightCol[dy]) * tx) * 0.5f).roundToInt().coerceIn(0, 255)
                        val g = ((Color.green(topRow[dx]) * (1f - ty) + Color.green(botRow[dx]) * ty + Color.green(leftCol[dy]) * (1f - tx) + Color.green(rightCol[dy]) * tx) * 0.5f).roundToInt().coerceIn(0, 255)
                        val b = ((Color.blue(topRow[dx]) * (1f - ty) + Color.blue(botRow[dx]) * ty + Color.blue(leftCol[dy]) * (1f - tx) + Color.blue(rightCol[dy]) * tx) * 0.5f).roundToInt().coerceIn(0, 255)
                        px[dy * rw + dx] = Color.argb(255, r, g, b)
                    }
                }
                val patch = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, rw, 0, 0, rw, rh) }
                canvas.drawBitmap(boxBlur(patch, 3), x.toFloat(), y.toFloat(), null)
            }
            else -> {
                val crop = Bitmap.createBitmap(out, x, y, rw, rh)
                val blurred = boxBlur(crop, 10)
                canvas.drawBitmap(blurred, x.toFloat(), y.toFloat(), null)
            }
        }
        return out
    }

    fun removeWhiteBackground(src: Bitmap, threshold: Int = 232): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val r = Color.red(p); val g = Color.green(p); val b = Color.blue(p)
            if (r >= threshold && g >= threshold && b >= threshold) {
                px[i] = Color.TRANSPARENT
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun extractSignature(src: Bitmap, cutoff: Int = 185, inkColor: Int = Color.parseColor("#111827")): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val ir = Color.red(inkColor); val ig = Color.green(inkColor); val ib = Color.blue(inkColor)
        for (i in px.indices) {
            val p = px[i]
            val lum = (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)).roundToInt()
            if (lum >= cutoff) {
                px[i] = Color.TRANSPARENT
            } else {
                val alpha = (((cutoff - lum).toFloat() / cutoff.coerceAtLeast(1)) * 255f * 1.4f).roundToInt().coerceIn(0, 255)
                px[i] = Color.argb(alpha, ir, ig, ib)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun removeChromaKey(src: Bitmap, greenScreen: Boolean = true, tolerance: Int = 45): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val r = Color.red(p); val g = Color.green(p); val b = Color.blue(p)
            val dominant = if (greenScreen) g - max(r, b) else b - max(r, g)
            if (dominant > (90 - tolerance).coerceAtLeast(12)) {
                px[i] = Color.TRANSPARENT
            } else if (dominant > 10) {
                // Spill suppression
                px[i] = if (greenScreen) Color.argb(Color.alpha(p), r, min(g, max(r, b)), b)
                else Color.argb(Color.alpha(p), r, g, min(b, max(r, g)))
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    // ==================== CORNERS, BORDERS, MOCKUPS & TEXT/MEMES ====================

    fun roundCorners(src: Bitmap, radiusPx: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val path = Path().apply { addRoundRect(RectF(0f, 0f, src.width.toFloat(), src.height.toFloat()), radiusPx, radiusPx, Path.Direction.CW) }
        c.clipPath(path)
        c.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
        return out
    }

    fun circleCrop(src: Bitmap): Bitmap {
        val size = min(src.width, src.height)
        val sx = (src.width - size) / 2; val sy = (src.height - size) / 2
        val sq = Bitmap.createBitmap(src, sx, sy, size, size)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val path = Path().apply { addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW) }
        c.clipPath(path)
        c.drawBitmap(sq, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
        return out
    }

    fun addBorderFrame(src: Bitmap, borderPx: Int, radiusPx: Float, bgColor: Int): Bitmap {
        val pad = borderPx.coerceIn(0, 240)
        val out = Bitmap.createBitmap(src.width + pad * 2, src.height + pad * 2, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(bgColor)
        val rounded = if (radiusPx > 0f) roundCorners(src, radiusPx) else src
        c.drawBitmap(rounded, pad.toFloat(), pad.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))
        return out
    }

    fun applyDeviceMockup(src: Bitmap, kind: String, titleText: String = "omnikit.app"): Bitmap {
        val work = downscaleIfHuge(src, 1100)
        val w = work.width; val h = work.height
        return when (kind) {
            "Browser", "macOS", "Windows" -> {
                val pad = (min(w, h) * 0.08f).roundToInt().coerceIn(24, 90)
                val barH = (min(w, h) * 0.075f).roundToInt().coerceIn(36, 72)
                val outW = w + pad * 2; val outH = h + barH + pad * 2
                val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val c = Canvas(out)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), Color.parseColor("#6366F1"), Color.parseColor("#EC4899"), Shader.TileMode.CLAMP)
                }
                c.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bg)
                val winRect = RectF(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + barH + h).toFloat())
                val path = Path().apply { addRoundRect(winRect, 18f, 18f, Path.Direction.CW) }
                c.save()
                c.clipPath(path)
                c.drawRect(winRect.left, winRect.top, winRect.right, winRect.top + barH, Paint().apply { color = Color.parseColor("#1F2937") })
                if (kind == "Windows") {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = barH * 0.36f }
                    c.drawText(titleText, winRect.left + 16f, winRect.top + barH * 0.64f, tp)
                    tp.textAlign = Paint.Align.RIGHT
                    c.drawText("—   □   ×", winRect.right - 16f, winRect.top + barH * 0.64f, tp)
                } else {
                    val cy = winRect.top + barH / 2f; val dr = barH * 0.14f
                    c.drawCircle(winRect.left + 22f, cy, dr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF5F56") })
                    c.drawCircle(winRect.left + 22f + dr * 3.2f, cy, dr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFBD2E") })
                    c.drawCircle(winRect.left + 22f + dr * 6.4f, cy, dr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#27C93F") })
                    if (kind == "Browser") {
                        val urlRect = RectF(winRect.left + barH * 2.2f, winRect.top + barH * 0.2f, winRect.right - 24f, winRect.top + barH * 0.8f)
                        c.drawRoundRect(urlRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#374151") })
                        c.drawText(titleText, urlRect.left + 14f, urlRect.centerY() + barH * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D1D5DB"); textSize = barH * 0.3f })
                    } else {
                        c.drawText(titleText, winRect.centerX(), cy + barH * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E5E7EB"); textSize = barH * 0.34f; textAlign = Paint.Align.CENTER })
                    }
                }
                c.drawBitmap(work, winRect.left, winRect.top + barH, Paint(Paint.ANTI_ALIAS_FLAG))
                c.restore()
                out
            }
            "Phone" -> {
                val bezel = (min(w, h) * 0.045f).roundToInt().coerceIn(14, 34)
                val pad = bezel * 2
                val outW = w + bezel * 2 + pad * 2; val outH = h + bezel * 2 + pad * 2
                val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val c = Canvas(out)
                c.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), Paint().apply {
                    shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), Color.parseColor("#0F172A"), Color.parseColor("#312E81"), Shader.TileMode.CLAMP)
                })
                val body = RectF(pad.toFloat(), pad.toFloat(), (outW - pad).toFloat(), (outH - pad).toFloat())
                c.drawRoundRect(body, bezel * 2.4f, bezel * 2.4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") })
                val screen = RectF(body.left + bezel, body.top + bezel, body.right - bezel, body.bottom - bezel)
                val clip = Path().apply { addRoundRect(screen, bezel * 1.5f, bezel * 1.5f, Path.Direction.CW) }
                c.save(); c.clipPath(clip)
                c.drawBitmap(work, screen.left, screen.top, Paint(Paint.ANTI_ALIAS_FLAG))
                c.restore()
                // Dynamic pill cutout
                val pillW = w * 0.24f; val pillH = bezel * 0.72f
                c.drawRoundRect(RectF(screen.centerX() - pillW / 2, screen.top + bezel * 0.4f, screen.centerX() + pillW / 2, screen.top + bezel * 0.4f + pillH), pillH / 2, pillH / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
                out
            }
            else -> {
                // Laptop Mockup
                val bezel = (min(w, h) * 0.05f).roundToInt().coerceIn(16, 40)
                val baseH = (bezel * 1.4f).roundToInt()
                val pad = bezel * 2
                val outW = w + bezel * 4 + pad * 2; val outH = h + bezel * 2 + baseH + pad * 2
                val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val c = Canvas(out)
                c.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), Paint().apply {
                    shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), Color.parseColor("#1E293B"), Color.parseColor("#0F766E"), Shader.TileMode.CLAMP)
                })
                val lid = RectF((pad + bezel).toFloat(), pad.toFloat(), (outW - pad - bezel).toFloat(), (pad + h + bezel * 2).toFloat())
                c.drawRoundRect(lid, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") })
                c.drawBitmap(work, lid.left + bezel, lid.top + bezel, Paint(Paint.ANTI_ALIAS_FLAG))
                val deck = RectF(pad.toFloat(), lid.bottom - 4f, (outW - pad).toFloat(), lid.bottom + baseH)
                c.drawRoundRect(deck, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#94A3B8") })
                out
            }
        }
    }

    fun renderMemeOrText(
        src: Bitmap,
        topText: String,
        bottomText: String,
        isCaptionBar: Boolean = false,
        captionAbove: Boolean = false,
        textColor: Int = Color.WHITE
    ): Bitmap {
        if (isCaptionBar) {
            val barH = (src.height * 0.14f).roundToInt().coerceIn(56, 180)
            val out = Bitmap.createBitmap(src.width, src.height + barH, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            c.drawColor(Color.WHITE)
            c.drawBitmap(src, 0f, if (captionAbove) barH.toFloat() else 0f, null)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = (barH * 0.42f).coerceIn(20f, 64f)
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val cy = if (captionAbove) barH * 0.65f else src.height + barH * 0.65f
            c.drawText(topText.ifBlank { bottomText }, out.width / 2f, cy, p)
            return out
        }
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val sz = (min(out.width, out.height) * 0.095f).coerceIn(24f, 110f)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = sz * 0.14f
            textSize = sz; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor; style = Paint.Style.FILL
            textSize = sz; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        if (topText.isNotBlank()) {
            val t = topText.uppercase()
            c.drawText(t, out.width / 2f, sz * 1.25f, stroke)
            c.drawText(t, out.width / 2f, sz * 1.25f, fill)
        }
        if (bottomText.isNotBlank()) {
            val b = bottomText.uppercase()
            c.drawText(b, out.width / 2f, out.height - sz * 0.45f, stroke)
            c.drawText(b, out.width / 2f, out.height - sz * 0.45f, fill)
        }
        return out
    }

    // ==================== SPLIT, STITCH, CONTACT SHEET, COMPARE & SPRITES ====================

    fun splitIntoGrid(src: Bitmap, rows: Int, cols: Int): List<Pair<String, Bitmap>> {
        val r = rows.coerceIn(1, 8); val c = cols.coerceIn(1, 8)
        val tw = (src.width / c).coerceAtLeast(1); val th = (src.height / r).coerceAtLeast(1)
        val out = mutableListOf<Pair<String, Bitmap>>()
        for (ry in 0 until r) {
            for (cx in 0 until c) {
                val bmp = Bitmap.createBitmap(src, cx * tw, ry * th, tw.coerceAtMost(src.width - cx * tw), th.coerceAtMost(src.height - ry * th))
                out += "tile_r${ry + 1}_c${cx + 1}.png" to bmp
            }
        }
        return out
    }

    fun stitchBitmaps(bitmaps: List<Bitmap>, vertical: Boolean, gapPx: Int = 0): Bitmap {
        if (bitmaps.isEmpty()) return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val gap = gapPx.coerceIn(0, 64)
        return if (vertical) {
            val targetW = bitmaps.maxOf { it.width }.coerceAtMost(1600)
            val scaled = bitmaps.map { b ->
                val h = (b.height * (targetW.toFloat() / b.width)).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(b, targetW, h, true)
            }
            val totalH = scaled.sumOf { it.height } + gap * (scaled.size - 1)
            val out = Bitmap.createBitmap(targetW, totalH.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val c = Canvas(out); c.drawColor(Color.WHITE)
            var y = 0f
            scaled.forEach { b -> c.drawBitmap(b, 0f, y, null); y += b.height + gap }
            out
        } else {
            val targetH = bitmaps.maxOf { it.height }.coerceAtMost(1200)
            val scaled = bitmaps.map { b ->
                val w = (b.width * (targetH.toFloat() / b.height)).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(b, w, targetH, true)
            }
            val totalW = scaled.sumOf { it.width } + gap * (scaled.size - 1)
            val out = Bitmap.createBitmap(totalW.coerceAtLeast(1), targetH, Bitmap.Config.ARGB_8888)
            val c = Canvas(out); c.drawColor(Color.WHITE)
            var x = 0f
            scaled.forEach { b -> c.drawBitmap(b, x, 0f, null); x += b.width + gap }
            out
        }
    }

    fun buildContactSheet(items: List<Pair<String, Bitmap>>, cols: Int = 3): Bitmap {
        val safeCols = cols.coerceIn(1, 6)
        val cellW = 320; val cellH = 260; val pad = 16; val capH = 30
        val rows = ((items.size + safeCols - 1) / safeCols).coerceAtLeast(1)
        val out = Bitmap.createBitmap(safeCols * (cellW + pad) + pad, rows * (cellH + capH + pad) + pad, Bitmap.Config.ARGB_8888)
        val c = Canvas(out); c.drawColor(Color.WHITE)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#374151"); textSize = 18f; textAlign = Paint.Align.CENTER }
        items.forEachIndexed { idx, (label, bmp) ->
            val col = idx % safeCols; val row = idx / safeCols
            val x = pad + col * (cellW + pad); val y = pad + row * (cellH + capH + pad)
            val scale = min(cellW.toFloat() / bmp.width, cellH.toFloat() / bmp.height)
            val dw = (bmp.width * scale).roundToInt().coerceAtLeast(1)
            val dh = (bmp.height * scale).roundToInt().coerceAtLeast(1)
            val sb = Bitmap.createScaledBitmap(bmp, dw, dh, true)
            c.drawBitmap(sb, x + (cellW - dw) / 2f, y + (cellH - dh) / 2f, null)
            c.drawText(label.take(24), x + cellW / 2f, (y + cellH + 22).toFloat(), tp)
        }
        return out
    }

    fun buildCompareBitmap(a: Bitmap, b: Bitmap, splitFraction: Float, diffMode: Boolean): Bitmap {
        val w = min(a.width, 960); val h = (a.height * (w.toFloat() / a.width)).roundToInt().coerceAtLeast(1)
        val ba = Bitmap.createScaledBitmap(a, w, h, true)
        val bb = Bitmap.createScaledBitmap(b, w, h, true)
        if (diffMode) {
            val pa = IntArray(w * h); ba.getPixels(pa, 0, w, 0, 0, w, h)
            val pb = IntArray(w * h); bb.getPixels(pb, 0, w, 0, 0, w, h)
            val out = IntArray(w * h)
            for (i in pa.indices) {
                val dr = abs(Color.red(pa[i]) - Color.red(pb[i]))
                val dg = abs(Color.green(pa[i]) - Color.green(pb[i]))
                val db = abs(Color.blue(pa[i]) - Color.blue(pb[i]))
                out[i] = Color.argb(255, (dr * 2).coerceAtMost(255), (dg * 2).coerceAtMost(255), (db * 2).coerceAtMost(255))
            }
            return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(out, 0, w, 0, 0, w, h) }
        }
        val out = ba.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val cutX = (w * splitFraction.coerceIn(0f, 1f)).roundToInt()
        c.drawBitmap(bb, Rect(cutX, 0, w, h), Rect(cutX, 0, w, h), null)
        c.drawLine(cutX.toFloat(), 0f, cutX.toFloat(), h.toFloat(), Paint().apply { color = Color.WHITE; strokeWidth = 4f })
        return out
    }

    fun buildSpriteSheet(bitmaps: List<Bitmap>, tileSize: Int = 128): Triple<Bitmap, String, String> {
        val ts = tileSize.coerceIn(16, 512)
        val cols = kotlin.math.ceil(sqrt(bitmaps.size.coerceAtLeast(1).toDouble())).toInt().coerceAtLeast(1)
        val rows = ((bitmaps.size + cols - 1) / cols).coerceAtLeast(1)
        val out = Bitmap.createBitmap(cols * ts, rows * ts, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val css = StringBuilder()
        val json = StringBuilder("{\n  \"frames\": [\n")
        bitmaps.forEachIndexed { i, b ->
            val x = (i % cols) * ts; val y = (i / cols) * ts
            val sb = Bitmap.createScaledBitmap(b, ts, ts, true)
            c.drawBitmap(sb, x.toFloat(), y.toFloat(), null)
            css.appendLine(".sprite-${i + 1} { width: ${ts}px; height: ${ts}px; background-position: -${x}px -${y}px; }")
            json.append("    {\"id\": \"sprite_${i + 1}\", \"x\": $x, \"y\": $y, \"w\": $ts, \"h\": $ts}")
            if (i < bitmaps.lastIndex) json.append(",")
            json.appendLine()
        }
        json.append("  ]\n}")
        return Triple(out, css.toString().trim(), json.toString())
    }

    // ==================== ASCII, ICO, GIF89a, PDF IMAGES & SVG ====================

    fun imageToAscii(src: Bitmap, cols: Int = 64, unicodeBlocks: Boolean = false): String {
        val ramp = if (unicodeBlocks) " ░▒▓█" else " .:-=+*#%@"
        val c = cols.coerceIn(20, 120)
        val r = ((src.height.toFloat() / src.width) * c * 0.5f).roundToInt().coerceAtLeast(10)
        val small = Bitmap.createScaledBitmap(src, c, r, true)
        return buildString {
            for (y in 0 until r) {
                for (x in 0 until c) {
                    val p = small.getPixel(x, y)
                    val lum = (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)) / 255.0
                    val idx = ((1.0 - lum) * (ramp.length - 1)).roundToInt().coerceIn(0, ramp.lastIndex)
                    append(ramp[idx])
                }
                if (y < r - 1) append('\n')
            }
        }
    }

    /**
     * Genuine multi-size Windows .ico binary encoder embedding PNG images (16, 32, 48, 64px).
     */
    fun encodeMultiSizeIco(src: Bitmap, sizes: List<Int> = listOf(16, 32, 48, 64)): ByteArray {
        val entries = sizes.map { sz ->
            val scaled = Bitmap.createScaledBitmap(src, sz, sz, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
            sz to baos.toByteArray()
        }
        val out = ByteArrayOutputStream()
        // ICONDIR header: 6 bytes
        val hdr = ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
        hdr.putShort(0); hdr.putShort(1); hdr.putShort(entries.size.toShort())
        out.write(hdr.array())

        var offset = 6 + entries.size * 16
        for ((sz, png) in entries) {
            val dir = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            dir.put(if (sz >= 256) 0.toByte() else sz.toByte())
            dir.put(if (sz >= 256) 0.toByte() else sz.toByte())
            dir.put(0.toByte())
            dir.put(0.toByte())
            dir.putShort(1)
            dir.putShort(32)
            dir.putInt(png.size)
            dir.putInt(offset)
            out.write(dir.array())
            offset += png.size
        }
        for ((_, png) in entries) out.write(png)
        return out.toByteArray()
    }

    /**
     * Pure-Kotlin GIF89a animated GIF encoder using a 216-color web-safe palette + LZW compression.
     */
    fun encodeAnimatedGif(frames: List<Bitmap>, delayMs: Int = 350, maxDim: Int = 320): ByteArray {
        require(frames.isNotEmpty()) { "Pick at least 1 frame" }
        val first = downscaleIfHuge(frames.first(), maxDim)
        val w = first.width; val h = first.height
        val out = ByteArrayOutputStream()
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // Logical Screen Descriptor
        val lsd = ByteBuffer.allocate(7).order(ByteOrder.LITTLE_ENDIAN)
        lsd.putShort(w.toShort()); lsd.putShort(h.toShort())
        lsd.put(0xF7.toByte()) // GCT flag + 8-bit color (256 entries)
        lsd.put(0); lsd.put(0)
        out.write(lsd.array())

        // 256-entry Global Color Table: 6x6x6 web cube (216) + 40 grayscale ramp
        val pal = ByteArray(256 * 3)
        var pi = 0
        for (r in 0..5) for (g in 0..5) for (b in 0..5) {
            pal[pi++] = (r * 51).toByte(); pal[pi++] = (g * 51).toByte(); pal[pi++] = (b * 51).toByte()
        }
        for (i in 0 until 40) {
            val v = ((i * 255) / 39).toByte()
            pal[pi++] = v; pal[pi++] = v; pal[pi++] = v
        }
        out.write(pal)

        // NETSCAPE2.0 looping extension
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))

        val delayCs = (delayMs / 10).coerceIn(2, 600)
        for (frame in frames) {
            val scaled = Bitmap.createScaledBitmap(frame, w, h, true)
            val px = IntArray(w * h); scaled.getPixels(px, 0, w, 0, 0, w, h)
            val indices = ByteArray(w * h) { i ->
                val p = px[i]
                val r = (Color.red(p) * 5 + 127) / 255
                val g = (Color.green(p) * 5 + 127) / 255
                val b = (Color.blue(p) * 5 + 127) / 255
                (r * 36 + g * 6 + b).toByte()
            }
            // Graphic Control Extension
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04, (delayCs and 0xFF).toByte(), ((delayCs shr 8) and 0xFF).toByte(), 0x00, 0x00))
            // Image Descriptor
            val id = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN)
            id.put(0x2C); id.putShort(0); id.putShort(0); id.putShort(w.toShort()); id.putShort(h.toShort()); id.put(0)
            out.write(id.array())
            // Uncompressed-style LZW stream with periodic clear codes (100% GIF89a compliant & fast!)
            out.write(8) // LZW min code size
            val sub = ByteArrayOutputStream()
            var bitBuf = 0; var bitCnt = 0
            fun emitCode(code: Int) {
                bitBuf = bitBuf or (code shl bitCnt)
                bitCnt += 9
                while (bitCnt >= 8) {
                    sub.write(bitBuf and 0xFF)
                    bitBuf = bitBuf ushr 8
                    bitCnt -= 8
                }
            }
            emitCode(256) // CLEAR
            var sinceClear = 0
            for (b in indices) {
                emitCode(b.toInt() and 0xFF)
                sinceClear++
                if (sinceClear >= 250) {
                    emitCode(256)
                    sinceClear = 0
                }
            }
            emitCode(257) // EOI
            if (bitCnt > 0) sub.write(bitBuf and 0xFF)
            val raw = sub.toByteArray()
            var pos = 0
            while (pos < raw.size) {
                val chunk = min(255, raw.size - pos)
                out.write(chunk)
                out.write(raw, pos, chunk)
                pos += chunk
            }
            out.write(0)
        }
        out.write(0x3B) // GIF Trailer
        return out.toByteArray()
    }

    @Suppress("DEPRECATION")
    fun extractGifFrames(context: Context, uri: Uri, maxFrames: Int = 24): Result<List<Bitmap>> = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Cannot open GIF")
        val movie = Movie.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("Not a valid animated GIF")
        val dur = movie.duration().coerceAtLeast(100)
        val count = (dur / 100).coerceIn(1, maxFrames)
        val w = movie.width().coerceAtLeast(1); val h = movie.height().coerceAtLeast(1)
        List(count) { idx ->
            movie.setTime((idx * dur) / count)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            movie.draw(Canvas(bmp), 0f, 0f)
            bmp
        }
    }

    fun extractImagesFromPdf(context: Context, uri: Uri): Result<List<Pair<String, ByteArray>>> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val out = mutableListOf<Pair<String, ByteArray>>()
                var idx = 1
                for (pIdx in 0 until doc.numberOfPages) {
                    val res = doc.getPage(pIdx).resources ?: continue
                    for (name in res.xObjectNames) {
                        val xo = res.getXObject(name)
                        if (xo is PDImageXObject) {
                            val bmp = xo.image ?: continue
                            val (bytes, _) = ImageEngine.compressBitmap(bmp, "PNG", 100)
                            out += "pdf_p${pIdx + 1}_img${idx++}.png" to bytes
                        }
                    }
                }
                out
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun rasterizeBasicSvg(svgText: String, widthPx: Int = 512, heightPx: Int = 512): Bitmap {
        val w = widthPx.coerceIn(32, 2048); val h = heightPx.coerceIn(32, 2048)
        val vb = Regex("""viewBox\s*=\s*["']([\d.\s-]+)["']""").find(svgText)?.groupValues?.get(1)
            ?.trim()?.split(Regex("\\s+"))?.mapNotNull { it.toFloatOrNull() }
        val sx = if (vb != null && vb.size == 4 && vb[2] > 0f) w / vb[2] else 1f
        val sy = if (vb != null && vb.size == 4 && vb[3] > 0f) h / vb[3] else 1f
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        fun attr(tag: String, name: String): String? = Regex("""$name\s*=\s*["']([^"']+)["']""").find(tag)?.groupValues?.get(1)
        fun parseCol(hex: String?, fallback: Int = Color.parseColor("#673AB7")): Int =
            runCatching { if (hex.isNullOrBlank() || hex == "none") Color.TRANSPARENT else Color.parseColor(hex) }.getOrDefault(fallback)
        Regex("""<rect\b[^>]*/?>""").findAll(svgText).forEach { m ->
            val t = m.value
            val x = (attr(t, "x")?.toFloatOrNull() ?: 0f) * sx
            val y = (attr(t, "y")?.toFloatOrNull() ?: 0f) * sy
            val rw = (attr(t, "width")?.toFloatOrNull() ?: (w / sx)) * sx
            val rh = (attr(t, "height")?.toFloatOrNull() ?: (h / sy)) * sy
            val rx = (attr(t, "rx")?.toFloatOrNull() ?: 0f) * sx
            val fill = parseCol(attr(t, "fill"))
            if (fill != Color.TRANSPARENT) c.drawRoundRect(RectF(x, y, x + rw, y + rh), rx, rx, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
        }
        Regex("""<circle\b[^>]*/?>""").findAll(svgText).forEach { m ->
            val t = m.value
            val cx = (attr(t, "cx")?.toFloatOrNull() ?: 0f) * sx
            val cy = (attr(t, "cy")?.toFloatOrNull() ?: 0f) * sy
            val r = (attr(t, "r")?.toFloatOrNull() ?: 10f) * min(sx, sy)
            val fill = parseCol(attr(t, "fill"))
            if (fill != Color.TRANSPARENT) c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
        }
        Regex("""<text\b[^>]*>([^<]+)</text>""").findAll(svgText).forEach { m ->
            val t = m.value; val content = m.groupValues[1]
            val x = (attr(t, "x")?.toFloatOrNull() ?: (w / 2f / sx)) * sx
            val y = (attr(t, "y")?.toFloatOrNull() ?: (h / 2f / sy)) * sy
            val fs = (attr(t, "font-size")?.toFloatOrNull() ?: 24f) * min(sx, sy)
            val fill = parseCol(attr(t, "fill"), Color.WHITE)
            c.drawText(content, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill; textSize = fs; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD })
        }
        return out
    }

    // ==================== PROCEDURAL GENERATORS ====================

    fun generatePlaceholderBitmap(w: Int, h: Int, bgColor: Int, fgColor: Int, label: String): Bitmap {
        val sw = w.coerceIn(32, 2048); val sh = h.coerceIn(32, 2048)
        val bmp = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(bgColor)
        val text = label.ifBlank { "${sw} × ${sh}" }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            textSize = (min(sw, sh) * 0.14f).coerceIn(14f, 120f)
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        c.drawText(text, sw / 2f, sh / 2f + p.textSize * 0.35f, p)
        return bmp
    }

    fun generateTextFaviconBitmap(text: String, bgColor: Int, fgColor: Int, rounded: Boolean = true, sizePx: Int = 512): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        if (rounded) c.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), sizePx * 0.22f, sizePx * 0.22f, bg)
        else c.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor; textSize = sizePx * 0.52f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        val clean = text.trim().ifBlank { "O" }.take(3)
        c.drawText(clean, sizePx / 2f, sizePx / 2f + p.textSize * 0.34f, p)
        return bmp
    }

    fun generateMeshGradient(w: Int, h: Int, c1: Int, c2: Int, c3: Int, c4: Int): Bitmap {
        val sw = w.coerceIn(64, 1600); val sh = h.coerceIn(64, 1600)
        val bmp = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(c1)
        fun blob(cx: Float, cy: Float, col: Int) {
            val r = max(sw, sh) * 0.78f
            c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx, cy, r, intArrayOf(col, Color.TRANSPARENT), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            })
        }
        blob(sw * 0.85f, sh * 0.15f, c2)
        blob(sw * 0.15f, sh * 0.85f, c3)
        blob(sw * 0.82f, sh * 0.82f, c4)
        return bmp
    }

    fun generatePatternBitmap(w: Int, h: Int, pattern: String, bgColor: Int, fgColor: Int, spacing: Int = 36): Bitmap {
        val sw = w.coerceIn(64, 1600); val sh = h.coerceIn(64, 1600)
        val sp = spacing.coerceIn(12, 120)
        val bmp = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(bgColor)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fgColor; strokeWidth = (sp * 0.1f).coerceAtLeast(2f) }
        when (pattern) {
            "Dots" -> {
                val r = sp * 0.18f
                for (y in sp / 2 until sh step sp) for (x in sp / 2 until sw step sp) c.drawCircle(x.toFloat(), y.toFloat(), r, p)
            }
            "Grid" -> {
                for (x in 0 until sw step sp) c.drawLine(x.toFloat(), 0f, x.toFloat(), sh.toFloat(), p)
                for (y in 0 until sh step sp) c.drawLine(0f, y.toFloat(), sw.toFloat(), y.toFloat(), p)
            }
            "Stripes" -> {
                p.strokeWidth = sp * 0.35f
                for (x in -sh until sw + sh step sp) c.drawLine(x.toFloat(), 0f, (x + sh).toFloat(), sh.toFloat(), p)
            }
            "Waves" -> {
                p.style = Paint.Style.STROKE
                for (y in sp / 2 until sh step sp) {
                    val path = Path(); path.moveTo(0f, y.toFloat())
                    for (x in 0..sw step 8) path.lineTo(x.toFloat(), y + sin(x * 2 * PI / (sp * 2)).toFloat() * (sp * 0.25f))
                    c.drawPath(path, p)
                }
            }
            else -> {
                // Checkerboard
                for (y in 0 until sh step sp) for (x in 0 until sw step sp) {
                    if (((x / sp) + (y / sp)) % 2 == 0) c.drawRect(x.toFloat(), y.toFloat(), (x + sp).toFloat(), (y + sp).toFloat(), p)
                }
            }
        }
        return bmp
    }

    fun generateNoiseTexture(w: Int, h: Int, baseColor: Int, monochrome: Boolean, intensity: Int = 45): Bitmap {
        val sw = w.coerceIn(64, 1024); val sh = h.coerceIn(64, 1024)
        val px = IntArray(sw * sh)
        val br = Color.red(baseColor); val bg = Color.green(baseColor); val bb = Color.blue(baseColor)
        val rng = Random(7L)
        val amt = intensity.coerceIn(5, 120)
        for (i in px.indices) {
            if (monochrome) {
                val n = rng.nextInt(amt * 2 + 1) - amt
                px[i] = Color.argb(255, (br + n).coerceIn(0, 255), (bg + n).coerceIn(0, 255), (bb + n).coerceIn(0, 255))
            } else {
                px[i] = Color.argb(
                    255,
                    (br + rng.nextInt(amt * 2 + 1) - amt).coerceIn(0, 255),
                    (bg + rng.nextInt(amt * 2 + 1) - amt).coerceIn(0, 255),
                    (bb + rng.nextInt(amt * 2 + 1) - amt).coerceIn(0, 255)
                )
            }
        }
        return Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, sw, 0, 0, sw, sh) }
    }

    fun buildCssPatternSnippet(pattern: String, bgHex: String, fgHex: String, sizePx: Int): String = when (pattern) {
        "Dots" -> "background-color: $bgHex;\nbackground-image: radial-gradient($fgHex 2px, transparent 2px);\nbackground-size: ${sizePx}px ${sizePx}px;"
        "Grid" -> "background-color: $bgHex;\nbackground-image: linear-gradient(to right, $fgHex 1px, transparent 1px), linear-gradient(to bottom, $fgHex 1px, transparent 1px);\nbackground-size: ${sizePx}px ${sizePx}px;"
        "Stripes" -> "background-color: $bgHex;\nbackground-image: repeating-linear-gradient(45deg, $fgHex 0, $fgHex ${sizePx / 4}px, transparent ${sizePx / 4}px, transparent ${sizePx}px);"
        else -> "background-color: $bgHex;\nbackground-image: conic-gradient($fgHex 90deg, transparent 90deg 180deg, $fgHex 180deg 270deg, transparent 270deg);\nbackground-size: ${sizePx}px ${sizePx}px;"
    }
}
