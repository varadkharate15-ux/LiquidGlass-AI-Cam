package com.liquidglass.aicam

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.MediaStore
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.exifinterface.media.ExifInterface
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class GeminiEnhanceWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val CHANNEL_ID = "ai_camera_bg"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)

        val imagePath = inputData.getString("image_path") ?: return@withContext Result.failure()
        val captureMode = inputData.getString("capture_mode") ?: "PHOTO"
        val bokehAperture = inputData.getFloat("bokeh_aperture", 1.4f)
        val xpanFilter = inputData.getString("xpan_filter") ?: "B&W"
        val xpanFocal = inputData.getString("xpan_focal") ?: "45mm"
        val lutName = inputData.getString("lut_name") ?: CameraLut.SONY_A1.name
        val aspectRatio = inputData.getString("aspect_ratio") ?: "FULL"
        val hdrMode = inputData.getString("hdr_mode") ?: "OFF"

        val file = File(imagePath)
        if (!file.exists()) return@withContext Result.failure()

        val prefs = context.getSharedPreferences(CameraPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        val useFastGrade = prefs.getBoolean(CameraPrefs.KEY_USE_FAST_GRADE, true)
        val watermarkEnabled = prefs.getBoolean(CameraPrefs.KEY_WATERMARK, false)

        try {
            val rawBitmap = decodeAndFixOrientation(file.absolutePath)
                ?: return@withContext Result.failure()

            val baseBitmap = if (captureMode != "XPAN") {
                cropToAspect(rawBitmap, aspectRatio)
            } else {
                rawBitmap
            }
            if (baseBitmap !== rawBitmap) rawBitmap.recycle()

            // 1. XPAN 65:24 Panoramic Pipeline
            if (captureMode == "XPAN") {
                val xpanBmp = applyXpanCropAndFilter(baseBitmap, xpanFilter == "B&W")
                baseBitmap.recycle()
                val finalBmp = if (watermarkEnabled) {
                    applyCinemaWatermark(xpanBmp, "XPAN 65:24", "$xpanFocal · $xpanFilter", isXpan = true)
                } else xpanBmp

                val bytes = bitmapToJpegBytes(finalBmp, 94)
                if (finalBmp !== xpanBmp) finalBmp.recycle()
                xpanBmp.recycle()

                val prefix = if (xpanFilter == "B&W") "XPAN_BW_" else "XPAN_COLOR_"
                saveToGallery(bytes, prefix)
                notifyUser("XPAN 65:24 Ready", "$xpanFocal $xpanFilter photo Pictures/LiquidGlassAI madhe save zala.")
                return@withContext Result.success()
            }

            // 2. NIGHT Low-Light Boost Pipeline
            if (captureMode == "NIGHT") {
                val nightBmp = applyNightEnhance(baseBitmap)
                baseBitmap.recycle()
                val finalBmp = if (watermarkEnabled) {
                    applyCinemaWatermark(nightBmp, "NIGHT STUDIO", "24mm · f/1.4 · LOW-LIGHT", isXpan = false)
                } else nightBmp

                val bytes = bitmapToJpegBytes(finalBmp, 94)
                if (finalBmp !== nightBmp) finalBmp.recycle()
                nightBmp.recycle()

                saveToGallery(bytes, "NIGHT_BOOST_")
                notifyUser("Night Photo Ready", "Low-light enhanced photo Pictures/LiquidGlassAI madhe save zala.")
                return@withContext Result.success()
            }

            // 3. PHOTO / PORTRAIT / PRO Pipeline
            if (useFastGrade) {
                val selectedLut = runCatching { CameraLut.valueOf(lutName) }.getOrDefault(CameraLut.SONY_A1)
                val effectiveLut = if (selectedLut == CameraLut.ORIGINAL) CameraLut.SONY_A1 else selectedLut
                val graded = applyFastLutGrade(baseBitmap, effectiveLut, captureMode == "PORTRAIT", bokehAperture, hdrMode)
                baseBitmap.recycle()

                val specLine = if (captureMode == "PORTRAIT") {
                    "85mm · ${String.format(Locale.US, "f/%.1f", bokehAperture)} · 1/200s · ISO 100"
                } else {
                    val hdrTag = if (hdrMode != "OFF") " · $hdrMode" else ""
                    "85mm · f/1.6 · ${effectiveLut.label}$hdrTag"
                }
                val finalBmp = if (watermarkEnabled) {
                    applyCinemaWatermark(graded, "LIQUIDGLASS PRO", specLine, isXpan = false)
                } else graded

                val outBytes = bitmapToJpegBytes(finalBmp, 94)
                if (finalBmp !== graded) finalBmp.recycle()
                graded.recycle()

                val prefix = if (captureMode == "PORTRAIT") "PORTRAIT_" else "GRADE_${effectiveLut.name}_"
                saveToGallery(outBytes, prefix)
                notifyUser("Photo Ready", "${effectiveLut.label} grade Pictures/LiquidGlassAI madhe save zala.")
                Result.success()
            } else {
                val resized = scaleDown(baseBitmap, 1600)
                if (resized !== baseBitmap) baseBitmap.recycle()
                val res = enhanceWithGeminiCloud(prefs, resized, captureMode, bokehAperture, watermarkEnabled)
                resized.recycle()
                res
            }
        } catch (e: Exception) {
            notifyUser("Edit Failed", e.localizedMessage ?: "Error")
            Result.failure()
        } finally {
            file.delete()
        }
    }

    private fun cropToAspect(src: Bitmap, aspect: String): Bitmap {
        val w = src.width
        val h = src.height
        val targetRatio = when (aspect) {
            "3:4", "4:3" -> 3f / 4f
            "1:1" -> 1f
            "9:16", "16:9" -> 9f / 16f
            else -> return src
        }
        val currentRatio = w.toFloat() / h.toFloat()
        return if (currentRatio > targetRatio) {
            val newW = (h * targetRatio).toInt().coerceIn(1, w)
            Bitmap.createBitmap(src, (w - newW) / 2, 0, newW, h)
        } else {
            val newH = (w / targetRatio).toInt().coerceIn(1, h)
            Bitmap.createBitmap(src, 0, (h - newH) / 2, w, newH)
        }
    }

    private fun applyXpanCropAndFilter(source: Bitmap, isBlackAndWhite: Boolean): Bitmap {
        val w = source.width
        val h = source.height
        val targetH = ((w * 24f) / 65f).toInt().coerceIn(1, h)
        val topOffset = ((h - targetH) / 2).coerceAtLeast(0)

        val output = Bitmap.createBitmap(w, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val cm = if (isBlackAndWhite) {
            CameraLut.NOIR.toColorMatrix()!!
        } else {
            CameraLut.KODAK.toColorMatrix()!!
        }

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, -topOffset.toFloat(), paint)

        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, targetH * 0.5f, w * 0.65f,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(72, 0, 0, 0)),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), targetH.toFloat(), vignettePaint)
        return output
    }

    private fun applyNightEnhance(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val cm = ColorMatrix().apply {
            setSaturation(1.12f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0f, 0f, 16f,
                        0f, 1.18f, 0f, 0f, 15f,
                        0f, 0f, 1.20f, 0f, 18f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    private fun applyFastLutGrade(
        source: Bitmap,
        lut: CameraLut,
        isPortrait: Boolean,
        bokehAperture: Float,
        hdrMode: String
    ): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val cm = ColorMatrix(lut.toColorMatrix() ?: CameraLut.SONY_A1.toColorMatrix()!!)

        if (hdrMode == "HDR" || hdrMode == "HDR+") {
            val lift = if (hdrMode == "HDR+") 8f else 4f
            val contrast = if (hdrMode == "HDR+") 1.07f else 1.04f
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, lift,
                        0f, contrast, 0f, 0f, lift,
                        0f, 0f, contrast, 0f, lift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val cx = source.width * 0.5f
        val cy = source.height * 0.46f
        val radius = maxOf(source.width, source.height) * 0.72f
        val edgeAlpha = if (isPortrait) {
            val strength = ((8.0f - bokehAperture).coerceIn(0f, 6.6f)) / 6.6f
            (48 + strength * 56).toInt()
        } else {
            34
        }
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(edgeAlpha, 0, 0, 0)),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), vignettePaint)
        return output
    }

    private fun applyCinemaWatermark(
        source: Bitmap,
        brandTitle: String,
        lensSpecs: String,
        isXpan: Boolean
    ): Bitmap {
        val w = source.width
        val h = source.height
        val barH = (w * 0.11f).toInt().coerceIn(92, 220)
        val out = Bitmap.createBitmap(w, h + barH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        canvas.drawColor(if (isXpan) Color.parseColor("#0D0E12") else Color.WHITE)
        canvas.drawBitmap(source, 0f, 0f, null)

        val textPrimary = if (isXpan) Color.WHITE else Color.parseColor("#111216")
        val textSecondary = if (isXpan) Color.parseColor("#B0B3BD") else Color.parseColor("#666B75")
        val pad = w * 0.045f

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isXpan) Color.parseColor("#FF6B00") else Color.parseColor("#D4A106")
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = barH * 0.27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = barH * 0.18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            letterSpacing = 0.05f
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = barH * 0.20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        val centerY = h + barH * 0.50f
        canvas.drawCircle(pad + barH * 0.08f, centerY - barH * 0.07f, barH * 0.07f, dotPaint)
        canvas.drawText(brandTitle, pad + barH * 0.22f, centerY, titlePaint)
        canvas.drawText("LIQUIDGLASS AI CAM", pad + barH * 0.22f, centerY + barH * 0.24f, subPaint)

        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()).uppercase(Locale.US)
        canvas.drawText(lensSpecs, w - pad, centerY, rightPaint)
        subPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(dateStr, w - pad, centerY + barH * 0.24f, subPaint)

        return out
    }

    private fun enhanceWithGeminiCloud(
        prefs: android.content.SharedPreferences,
        resized: Bitmap,
        captureMode: String,
        bokehAperture: Float,
        watermarkEnabled: Boolean
    ): Result {
        val apiKey = prefs.getString(CameraPrefs.KEY_API, "")?.trim().orEmpty()
        val modelName = prefs.getString(CameraPrefs.KEY_MODEL, CameraPrefs.DEFAULT_MODEL)?.trim().orEmpty()
            .ifEmpty { CameraPrefs.DEFAULT_MODEL }
        val basePrompt = prefs.getString(CameraPrefs.KEY_PROMPT, CameraPrefs.DEFAULT_PROMPT)?.trim().orEmpty()
            .ifEmpty { CameraPrefs.DEFAULT_PROMPT }

        if (apiKey.isEmpty()) {
            notifyUser("API Key missing", "Settings madhe Fast Grade ON kar kinva Gemini key tak.")
            return Result.failure()
        }

        val apertureLabel = String.format(Locale.US, "f/%.1f", bokehAperture)
        val finalPrompt = if (captureMode == "PORTRAIT") {
            "PORTRAIT BOKEH ($apertureLabel): Keep subject sharp and render natural shallow optical depth blur on the original background.\n\n$basePrompt"
        } else {
            basePrompt
        }

        notifyUser("Gemini Cloud AI...", "Background madhe 4K edit suru ahe")

        val base64Input = Base64.encodeToString(bitmapToJpegBytes(resized, 88), Base64.NO_WRAP)
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
        val requestJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", finalPrompt) })
                        put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", base64Input)
                            })
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseModalities", JSONArray().apply {
                    put("TEXT")
                    put("IMAGE")
                })
            })
        }

        val body = requestJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url).post(body).build()

        client.newCall(request).execute().use { response ->
            val respStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                notifyUser("Gemini API Error (${response.code})", "Billing kinva Fast Grade check kar.")
                return Result.failure()
            }
            val imageBase64 = extractImageBase64(respStr)
            return if (imageBase64 != null) {
                val decodedBytes = Base64.decode(imageBase64, Base64.DEFAULT)
                val finalBytes = if (watermarkEnabled) {
                    val bmp = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    if (bmp != null) {
                        val wm = applyCinemaWatermark(bmp, "LIQUIDGLASS AI", "85mm · $apertureLabel · 4K", isXpan = false)
                        val out = bitmapToJpegBytes(wm, 95)
                        wm.recycle()
                        bmp.recycle()
                        out
                    } else decodedBytes
                } else decodedBytes

                val prefix = if (captureMode == "PORTRAIT") "AI_BOKEH_" else "AI_PRO_"
                saveToGallery(finalBytes, prefix)
                notifyUser("AI Photo Ready", "Pictures/LiquidGlassAI folder madhe save zala.")
                Result.success()
            } else {
                notifyUser("AI Image nahi bhetli", "Model ne fakt text dila.")
                Result.failure()
            }
        }
    }

    private fun extractImageBase64(jsonStr: String): String? {
        val root = JSONObject(jsonStr)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            val inline = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
            val data = inline?.optString("data")
            if (!data.isNullOrEmpty()) return data
        }
        return null
    }

    private fun decodeAndFixOrientation(path: String): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        while (maxOf(opts.outWidth / sample, opts.outHeight / sample) > 2400) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeFile(path, decodeOpts) ?: return null

        val exif = ExifInterface(path)
        val rotation = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rotation == 0f) return bmp
        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        bmp.recycle()
        return rotated
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(bitmap, (width * ratio).toInt(), (height * ratio).toInt(), true)
    }

    private fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    private fun saveToGallery(bytes: ByteArray, prefix: String) {
        val name = "${prefix}${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LiquidGlassAI")
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
    }

    private fun notifyUser(title: String, msg: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(CHANNEL_ID, "AI Background Edit", NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(channel)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle(title)
            .setContentText(msg)
            .setAutoCancel(true)
            .build()
        nm.notify(101, notification)
    }
}
