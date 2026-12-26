package com.omnikit.app.engines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.util.Base64
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

data class ImageEditParams(
    val brightness: Float = 0f,       // -100..100
    val contrast: Float = 1f,         // 0.5..2.0
    val saturation: Float = 1f,       // 0..2.0
    val filterPreset: String = "None",
    val rotationDeg: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val watermarkText: String = "",
    val targetWidth: Int? = null,
    val targetHeight: Int? = null,
    val cropRatio: String = "Original",
    val screenshotPadding: Int = 0,
    val bgStartColor: Int = Color.parseColor("#673AB7"),
    val bgEndColor: Int = Color.parseColor("#FF8FC7"),
    val removeSolidBgTolerance: Int = 0,
    val circularAvatar: Boolean = false
)

object ImageEngine {

    fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                m.setRotate(180f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.setRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.setRotate(-90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int = 2048): Result<Bitmap> = runCatching {
        val exifOrientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decOpts) }
            ?: throw IllegalStateException("Unable to decode image")
        val oriented = applyExifOrientation(bmp, exifOrientation)
        oriented.copy(Bitmap.Config.ARGB_8888, true)
    }

    fun applyEdits(src: Bitmap, params: ImageEditParams): Bitmap {
        var current = src

        // 1. Crop aspect ratio
        if (params.cropRatio != "Original") {
            current = cropToAspect(current, params.cropRatio)
        }

        // 2. Rotate & flip
        if (params.rotationDeg != 0f || params.flipH || params.flipV) {
            val m = Matrix().apply {
                postRotate(params.rotationDeg)
                postScale(if (params.flipH) -1f else 1f, if (params.flipV) -1f else 1f)
            }
            current = Bitmap.createBitmap(current, 0, 0, current.width, current.height, m, true)
        }

        // 3. Resize
        if (params.targetWidth != null && params.targetHeight != null &&
            params.targetWidth > 0 && params.targetHeight > 0 &&
            (params.targetWidth != current.width || params.targetHeight != current.height)
        ) {
            current = Bitmap.createScaledBitmap(current, params.targetWidth, params.targetHeight, true)
        }

        // 4. Color adjustments & filters
        val cm = buildColorMatrix(params)
        val filtered = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(filtered)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
        canvas.drawBitmap(current, 0f, 0f, paint)
        current = filtered

        // 5. Remove solid background (uses top-left corner color as chroma key)
        if (params.removeSolidBgTolerance > 0) {
            current = keyOutSolidBackground(current, params.removeSolidBgTolerance)
        }

        // 6. Circular avatar cutout
        if (params.circularAvatar) {
            current = makeCircularAvatar(current, params.bgStartColor, params.bgEndColor)
        }

        // 7. Screenshot Studio gradient frame + shadow
        if (params.screenshotPadding > 0) {
            current = applyScreenshotFrame(current, params.screenshotPadding, params.bgStartColor, params.bgEndColor)
        }

        // 8. Text watermark
        if (params.watermarkText.isNotBlank()) {
            val copy = current.copy(Bitmap.Config.ARGB_8888, true)
            val c = Canvas(copy)
            val textSize = (min(copy.width, copy.height) * 0.055f).coerceIn(18f, 96f)
            val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 255, 255, 255)
                this.textSize = textSize
                setShadowLayer(6f, 2f, 2f, Color.argb(160, 0, 0, 0))
                textAlign = Paint.Align.RIGHT
            }
            c.drawText(params.watermarkText, copy.width - textSize * 0.6f, copy.height - textSize * 0.6f, wp)
            current = copy
        }

        return current
    }

    private fun buildColorMatrix(p: ImageEditParams): ColorMatrix {
        val cm = ColorMatrix()
        when (p.filterPreset) {
            "Grayscale" -> cm.setSaturation(0f)
            "Sepia" -> {
                cm.setSaturation(0f)
                val sepia = ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, 35f,
                        0f, 1f, 0f, 0f, 15f,
                        0f, 0f, 1f, 0f, -20f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                cm.postConcat(sepia)
            }
            "Invert" -> cm.set(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            "Warm" -> cm.set(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 10f,
                    0f, 1.03f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            "Cool" -> cm.set(
                floatArrayOf(
                    0.90f, 0f, 0f, 0f, 0f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 1.15f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            "Vintage" -> cm.set(
                floatArrayOf(
                    0.9f, 0.25f, 0.1f, 0f, 12f,
                    0.1f, 0.85f, 0.1f, 0f, 8f,
                    0.05f, 0.1f, 0.72f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
        if (p.saturation != 1f && p.filterPreset == "None") {
            val sat = ColorMatrix().apply { setSaturation(p.saturation) }
            cm.postConcat(sat)
        }
        val c = p.contrast
        val t = (-0.5f * c + 0.5f) * 255f + p.brightness
        val bc = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(bc)
        return cm
    }

    private fun cropToAspect(src: Bitmap, ratioLabel: String): Bitmap {
        val ratio = when (ratioLabel) {
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "16:9" -> 16f / 9f
            "9:16" -> 9f / 16f
            "3:2" -> 3f / 2f
            else -> return src
        }
        val srcRatio = src.width.toFloat() / src.height
        val (cw, ch) = if (srcRatio > ratio) {
            (src.height * ratio).roundToInt() to src.height
        } else {
            src.width to (src.width / ratio).roundToInt()
        }
        val x = ((src.width - cw) / 2).coerceAtLeast(0)
        val y = ((src.height - ch) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(src, x, y, cw.coerceAtMost(src.width - x), ch.coerceAtMost(src.height - y))
    }

    private fun keyOutSolidBackground(src: Bitmap, tolerance: Int): Bitmap {
        val w = src.width; val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val ref = pixels[0]
        val rr = Color.red(ref); val rg = Color.green(ref); val rb = Color.blue(ref)
        for (i in pixels.indices) {
            val p = pixels[i]
            val diff = abs(Color.red(p) - rr) + abs(Color.green(p) - rg) + abs(Color.blue(p) - rb)
            if (diff <= tolerance * 3) {
                pixels[i] = Color.TRANSPARENT
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun makeCircularAvatar(src: Bitmap, ringStart: Int, ringEnd: Int): Bitmap {
        val sq = cropToAspect(src, "1:1")
        val size = min(sq.width, 1024)
        val scaled = Bitmap.createScaledBitmap(sq, size, size, true)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val border = size * 0.045f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), ringStart, ringEnd, Shader.TileMode.CLAMP)
        }
        c.drawCircle(size / 2f, size / 2f, size / 2f, ringPaint)
        val path = Path().apply { addCircle(size / 2f, size / 2f, size / 2f - border, Path.Direction.CW) }
        c.save()
        c.clipPath(path)
        c.drawBitmap(scaled, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
        c.restore()
        return out
    }

    private fun applyScreenshotFrame(src: Bitmap, padPx: Int, startColor: Int, endColor: Int): Bitmap {
        val outW = src.width + padPx * 2
        val outH = src.height + padPx * 2
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, outW.toFloat(), outH.toFloat(), startColor, endColor, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bgPaint)

        val radius = (min(src.width, src.height) * 0.04f).coerceIn(16f, 52f)
        val rect = RectF(padPx.toFloat(), padPx.toFloat(), (padPx + src.width).toFloat(), (padPx + src.height).toFloat())
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 0, 0, 0)
            setShadowLayer(padPx * 0.45f, 0f, padPx * 0.18f, Color.argb(120, 0, 0, 0))
        }
        c.drawRoundRect(rect, radius, radius, shadowPaint)

        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(clipPath)
        c.drawBitmap(src, padPx.toFloat(), padPx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))
        c.restore()
        return out
    }

    fun renderSocialCard(
        width: Int,
        height: Int,
        headline: String,
        subtitle: String,
        badge: String,
        startColor: Int,
        endColor: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), startColor, endColor, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        // Subtle expressive decorative orb
        val orb = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(42, 255, 255, 255) }
        c.drawCircle(width * 0.85f, height * 0.2f, min(width, height) * 0.35f, orb)
        c.drawCircle(width * 0.12f, height * 0.88f, min(width, height) * 0.25f, orb)

        val pad = width * 0.08f
        if (badge.isNotBlank()) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(230, 255, 255, 255)
                textSize = height * 0.045f
                isFakeBoldText = true
            }
            c.drawText(badge.uppercase(), pad, height * 0.34f, bp)
        }

        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (height * 0.095f).coerceIn(32f, 110f)
            isFakeBoldText = true
        }
        val words = headline.split(" ")
        val lines = mutableListOf<String>()
        var cur = ""
        for (w in words) {
            val test = if (cur.isEmpty()) w else "$cur $w"
            if (hp.measureText(test) > width - pad * 2 && cur.isNotEmpty()) {
                lines += cur; cur = w
            } else cur = test
        }
        if (cur.isNotEmpty()) lines += cur

        var y = height * 0.48f
        lines.take(4).forEach { line ->
            c.drawText(line, pad, y, hp)
            y += hp.textSize * 1.18f
        }

        if (subtitle.isNotBlank()) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(225, 255, 255, 255)
                textSize = height * 0.048f
            }
            c.drawText(subtitle, pad, y + height * 0.03f, sp)
        }
        return bmp
    }

    fun compressBitmap(bitmap: Bitmap, format: String, quality: Int): Pair<ByteArray, String> {
        val baos = ByteArrayOutputStream()
        val (compressFmt, mime) = when (format.uppercase()) {
            "PNG" -> Bitmap.CompressFormat.PNG to "image/png"
            "WEBP" -> {
                val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
                else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                fmt to "image/webp"
            }
            else -> Bitmap.CompressFormat.JPEG to "image/jpeg"
        }
        bitmap.compress(compressFmt, quality.coerceIn(5, 100), baos)
        return baos.toByteArray() to mime
    }

    fun bitmapToBase64DataUrl(bitmap: Bitmap, format: String = "PNG", quality: Int = 85): String {
        val (bytes, mime) = compressBitmap(bitmap, format, quality)
        return "data:$mime;base64," + Base64.getEncoder().encodeToString(bytes)
    }

    fun extractDominantPalette(bitmap: Bitmap, count: Int = 6): List<String> {
        val small = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
        val buckets = mutableMapOf<Int, Int>()
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val p = small.getPixel(x, y)
                if (Color.alpha(p) < 128) continue
                val r = (Color.red(p) / 32) * 32 + 16
                val g = (Color.green(p) / 32) * 32 + 16
                val b = (Color.blue(p) / 32) * 32 + 16
                val key = Color.rgb(r.coerceAtMost(255), g.coerceAtMost(255), b.coerceAtMost(255))
                buckets[key] = (buckets[key] ?: 0) + 1
            }
        }
        return buckets.entries.sortedByDescending { it.value }
            .take(count)
            .map { (c, _) -> DesignEngine.toHex(Color.red(c), Color.green(c), Color.blue(c)) }
    }

    fun readExifMetadata(context: Context, uri: Uri): Map<String, String> {
        val out = linkedMapOf<String, String>()
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val tags = listOf(
                    ExifInterface.TAG_IMAGE_WIDTH to "Width",
                    ExifInterface.TAG_IMAGE_LENGTH to "Height",
                    ExifInterface.TAG_MAKE to "Camera Make",
                    ExifInterface.TAG_MODEL to "Camera Model",
                    ExifInterface.TAG_DATETIME_ORIGINAL to "Captured",
                    ExifInterface.TAG_F_NUMBER to "Aperture (f/)",
                    ExifInterface.TAG_EXPOSURE_TIME to "Exposure",
                    ExifInterface.TAG_ISO_SPEED_RATINGS to "ISO",
                    ExifInterface.TAG_FOCAL_LENGTH to "Focal Length",
                    ExifInterface.TAG_GPS_LATITUDE to "GPS Latitude",
                    ExifInterface.TAG_GPS_LONGITUDE to "GPS Longitude",
                    ExifInterface.TAG_SOFTWARE to "Software"
                )
                for ((tag, label) in tags) {
                    val v = exif.getAttribute(tag)
                    if (!v.isNullOrBlank()) out[label] = v
                }
            }
        }
        return out
    }
}
