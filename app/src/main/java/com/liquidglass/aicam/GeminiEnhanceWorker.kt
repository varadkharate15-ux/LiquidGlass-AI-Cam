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
        const val PREFS_NAME = "LiquidGlassPrefs"
        const val KEY_API = "gemini_api_key"
        const val KEY_MODEL = "gemini_model_name"
        const val KEY_PROMPT = "gemini_prompt"
        const val KEY_AUTO_AI = "auto_ai_enabled"
        const val KEY_USE_OFFLINE_AI = "use_offline_ai"
        const val DEFAULT_MODEL = "gemini-2.5-flash-image"
        const val DEFAULT_PROMPT = "Enhance the portrait while strictly preserving the subject's identity with accurate facial geometry. Do not change their expression or face shape. Only allow subtle feature cleanup without altering who they are. Keep the exact same background from the reference image. No replacements, no changes, no new objects, no layout shifts. The environment must look identical. The image must be recreated as if it was shot on a Sony A1, using an 85mm f1.4 lens, at f1.6, ISO 100, 1/200 shutter speed, cinematic shallow depth of field, perfect facial focus, and an editorial-neutral color profile. This Sony A1+ 85mm f1.4 setup is mandatory. The final image must clearly look like premium full-frame Sony A1 quality. Lighting must match the exact direction, angle, and mood of the reference photo. Upgrade the lighting into a cinematic, subject-focused style: soft directional light, warm highlights, cool shadows, deeper contrast, expanded dynamic range, micro-contrast boost, smooth gradations, and zero harsh shadows. Maintain neutral premium color tone, cinematic contrast curve, natural saturation, real skin texture (not plastic), and subtle film grain. No fake glow, no runway lighting, no over smoothing. Render in 4K resolution, 10-bit color, cinematic editorial style, premium clarity, portrait crop, and keep the original environmental vibe untouched. Re-render the subject with improved realism, depth, texture, and lighting while keeping identity and background fully preserved. NEGATIVE INSTRUCTIONS: No new background. No background change. No overly dramatic lighting."
        private const val CHANNEL_ID = "ai_camera_bg"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)

        val imagePath = inputData.getString("image_path") ?: return@withContext Result.failure()
        val captureMode = inputData.getString("capture_mode") ?: "PHOTO"
        val bokehAperture = inputData.getFloat("bokeh_aperture", 1.4f)
        val xpanFilter = inputData.getString("xpan_filter") ?: "B&W"

        val file = File(imagePath)
        if (!file.exists()) return@withContext Result.failure()

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val useFastGrade = prefs.getBoolean(KEY_USE_OFFLINE_AI, true)

        try {
            val bitmap = decodeAndFixOrientation(file.absolutePath)
                ?: return@withContext Result.failure()

            // XPAN 65:24 Panoramic Crop + B&W / Color Film Filter (0.2s, 100% Free & Local)
            if (captureMode == "XPAN") {
                val xpanBmp = applyXpanCropAndFilter(bitmap, xpanFilter == "B&W")
                val outBytes = bitmapToJpegBytes(xpanBmp, 94)
                if (xpanBmp !== bitmap) xpanBmp.recycle()
                bitmap.recycle()

                val prefix = if (xpanFilter == "B&W") "XPAN_BW_" else "XPAN_COLOR_"
                saveToGallery(outBytes, prefix)
                notifyUser("XPAN 65:24 Ready", "$xpanFilter panoramic photo Pictures/SmoothCamAI madhe save zala.")
                return@withContext Result.success()
            }

            if (useFastGrade) {
                val graded = applyFastSonyGrade(bitmap, captureMode == "PORTRAIT", bokehAperture)
                val outBytes = bitmapToJpegBytes(graded, 93)
                if (graded !== bitmap) graded.recycle()
                bitmap.recycle()

                val prefix = if (captureMode == "PORTRAIT") "SONY_PORTRAIT_" else "SONY_GRADE_"
                saveToGallery(outBytes, prefix)
                notifyUser("Sony Grade Ready", "Pictures/SmoothCamAI madhe save zala (0% lag)")
                Result.success()
            } else {
                val resized = scaleDown(bitmap, 1600)
                if (resized !== bitmap) bitmap.recycle()
                val res = enhanceWithGeminiCloud(prefs, resized, captureMode, bokehAperture)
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

    // Real Hasselblad XPAN 65:24 Panoramic Crop + B&W / Color Film Look
    private fun applyXpanCropAndFilter(source: Bitmap, isBlackAndWhite: Boolean): Bitmap {
        val w = source.width
        val h = source.height
        val targetH = ((w * 24f) / 65f).toInt().coerceIn(1, h)
        val topOffset = ((h - targetH) / 2).coerceAtLeast(0)

        val output = Bitmap.createBitmap(w, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val cm = ColorMatrix()
        if (isBlackAndWhite) {
            cm.setSaturation(0f)
            // Classic high-contrast XPAN monochrome film curve
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.24f, 0f, 0f, 0f, -24f,
                        0f, 1.24f, 0f, 0f, -24f,
                        0f, 0f, 1.24f, 0f, -24f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else {
            // Cinematic XPAN warm film color
            cm.setSaturation(1.12f)
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.10f, 0f, 0f, 0f, -8f,
                        0f, 1.06f, 0f, 0f, -6f,
                        0f, 0f, 1.02f, 0f, -4f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, -topOffset.toFloat(), paint)

        // Subtle panoramic lens vignette
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, targetH * 0.5f, w * 0.65f,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(65, 0, 0, 0)),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), targetH.toFloat(), vignettePaint)
        return output
    }

    private fun applyFastSonyGrade(
        source: Bitmap,
        isPortrait: Boolean,
        bokehAperture: Float
    ): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val colorMatrix = ColorMatrix().apply { setSaturation(1.10f) }
        val toneMatrix = ColorMatrix(
            floatArrayOf(
                1.09f, 0f, 0f, 0f, -7f,
                0f, 1.07f, 0f, 0f, -7f,
                0f, 0f, 1.04f, 0f, -3f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        colorMatrix.postConcat(toneMatrix)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val cx = source.width * 0.5f
        val cy = source.height * 0.48f
        val radius = maxOf(source.width, source.height) * 0.72f
        val edgeAlpha = if (isPortrait) {
            val strength = ((8.0f - bokehAperture).coerceIn(0f, 6.6f)) / 6.6f
            (45 + strength * 50).toInt()
        } else {
            35
        }
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(edgeAlpha, 0, 0, 0)),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), vignettePaint)
        return output
    }

    private fun enhanceWithGeminiCloud(
        prefs: android.content.SharedPreferences,
        resized: Bitmap,
        captureMode: String,
        bokehAperture: Float
    ): Result {
        val apiKey = prefs.getString(KEY_API, "")?.trim().orEmpty()
        val modelName = prefs.getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty().ifEmpty { DEFAULT_MODEL }
        val basePrompt = prefs.getString(KEY_PROMPT, DEFAULT_PROMPT)?.trim().orEmpty().ifEmpty { DEFAULT_PROMPT }

        if (apiKey.isEmpty()) {
            notifyUser("API Key missing", "Settings madhe Fast Grade ON kar kinva Gemini key tak.")
            return Result.failure()
        }

        val apertureLabel = String.format(Locale.US, "f/%.1f", bokehAperture)
        val finalPrompt = if (captureMode == "PORTRAIT") {
            "PORTRAIT BOKEH MODE ($apertureLabel): Apply authentic full-frame Sony 85mm $apertureLabel optical shallow depth of field. Keep the subject tack-sharp while blurring the exact original background naturally.\n\n$basePrompt"
        } else {
            basePrompt
        }

        notifyUser("Gemini Cloud AI...", "Background madhe Sony A1 edit suru ahe")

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
                val outBytes = Base64.decode(imageBase64, Base64.DEFAULT)
                val prefix = if (captureMode == "PORTRAIT") "AI_BOKEH_" else "AI_SONY_"
                saveToGallery(outBytes, prefix)
                notifyUser("AI Photo Ready", "Pictures/SmoothCamAI folder madhe save zala.")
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
        while (maxOf(opts.outWidth / sample, opts.outHeight / sample) > 2200) {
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
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SmoothCamAI")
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
