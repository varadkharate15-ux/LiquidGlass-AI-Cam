package com.liquidglass.aicam

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.exifinterface.media.ExifInterface
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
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
        const val DEFAULT_MODEL = "gemini-3.1-flash-image-preview"
        const val DEFAULT_PROMPT = "Enhance the portrait while strictly preserving the subject's identity with accurate facial geometry. Do not change their expression or face shape. Only allow subtle feature cleanup without altering who they are. Keep the exact same background from the reference image. No replacements, no changes, no new objects, no layout shifts. The environment must look identical. The image must be recreated as if it was shot on a Sony A1, using an 85mm f1.4 lens, at f1.6, ISO 100, 1/200 shutter speed, cinematic shallow depth of field, perfect facial focus, and an editorial-neutral color profile. This Sony A1+ 85mm f1.4 setup is mandatory. The final image must clearly look like premium full-frame Sony A1 quality. Lighting must match the exact direction, angle, and mood of the reference photo. Upgrade the lighting into a cinematic, subject-focused style: soft directional light, warm highlights, cool shadows, deeper contrast, expanded dynamic range, micro-contrast boost, smooth gradations, and zero harsh shadows. Maintain neutral premium color tone, cinematic contrast curve, natural saturation, real skin texture (not plastic), and subtle film grain. No fake glow, no runway lighting, no over smoothing. Render in 4K resolution, 10-bit color, cinematic editorial style, premium clarity, portrait crop, and keep the original environmental vibe untouched. Re-render the subject with improved realism, depth, texture, and lighting while keeping identity and background fully preserved. NEGATIVE INSTRUCTIONS: No new background. No background change. No overly dramatic lighting."
        private const val CHANNEL_ID = "ai_camera_bg"
    }

    override suspend fun doWork(): Result {
        val imagePath = inputData.getString("image_path") ?: return Result.failure()
        val file = File(imagePath)
        if (!file.exists()) return Result.failure()

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val apiKey = prefs.getString(KEY_API, "")?.trim().orEmpty()
        val modelName = prefs.getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty()
            .ifEmpty { DEFAULT_MODEL }
        val prompt = prefs.getString(KEY_PROMPT, DEFAULT_PROMPT)?.trim().orEmpty()
            .ifEmpty { DEFAULT_PROMPT }

        if (apiKey.isEmpty()) {
            notifyUser("API Key missing", "App Settings madhe Gemini API key tak.")
            file.delete()
            return Result.failure()
        }

        notifyUser("AI Processing...", "Background madhe Sony A1 photo edit suru ahe")

        return try {
            val bitmap = decodeAndFixOrientation(file.absolutePath)
                ?: return Result.failure().also { file.delete() }
            val resized = scaleDown(bitmap, 1600)
            val base64Input = bitmapToBase64(resized)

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
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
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

            val body = requestJson.toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            client.newCall(request).execute().use { response ->
                val respStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    notifyUser("Gemini API Error (${response.code})", "Settings madhe API key kinva model check kar.")
                    file.delete()
                    return Result.failure()
                }

                val imageBase64 = extractImageBase64(respStr)
                if (imageBase64 != null) {
                    val outBytes = Base64.decode(imageBase64, Base64.DEFAULT)
                    saveToGallery(outBytes)
                    notifyUser("AI Photo Ready", "Pictures/SmoothCamAI folder madhe save zala.")
                    file.delete()
                    Result.success()
                } else {
                    notifyUser("AI Image nahi bhetli", "Model ne fakt text dila. Punha try kar.")
                    file.delete()
                    Result.failure()
                }
            }
        } catch (e: Exception) {
            notifyUser("AI Edit Failed", e.localizedMessage ?: "Network error")
            file.delete()
            Result.failure()
        }
    }

    private fun extractImageBase64(jsonStr: String): String? {
        val root = JSONObject(jsonStr)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts") ?: return null

        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            val inline = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
            val data = inline?.optString("data")
            if (!data.isNullOrEmpty()) return data
        }
        return null
    }

    private fun decodeAndFixOrientation(path: String): Bitmap? {
        val bmp = BitmapFactory.decodeFile(path) ?: return null
        val exif = ExifInterface(path)
        val rotation = when (
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rotation == 0f) return bmp
        val matrix = Matrix().apply { postRotate(rotation) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (width * ratio).toInt(),
            (height * ratio).toInt(),
            true
        )
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun saveToGallery(bytes: ByteArray) {
        val name = "AI_SONY_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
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
