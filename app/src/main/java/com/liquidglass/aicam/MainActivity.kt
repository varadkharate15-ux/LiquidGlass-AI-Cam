package com.liquidglass.aicam

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Range
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FilterFrames
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.CAMERA] == true) {
            recreate()
        } else {
            Toast.makeText(this, "Camera permission avashyak ahe!", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.CAMERA)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }

        setContent {
            LiquidGlassUltimateCamera()
        }
    }
}

@Composable
fun LiquidGlassUltimateCamera() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(CameraPrefs.PREFS_NAME, Context.MODE_PRIVATE) }

    // Persisted settings
    var apiKey by remember { mutableStateOf(prefs.getString(CameraPrefs.KEY_API, "") ?: "") }
    var modelName by remember { mutableStateOf(prefs.getString(CameraPrefs.KEY_MODEL, CameraPrefs.DEFAULT_MODEL) ?: CameraPrefs.DEFAULT_MODEL) }
    var promptText by remember { mutableStateOf(prefs.getString(CameraPrefs.KEY_PROMPT, CameraPrefs.DEFAULT_PROMPT) ?: CameraPrefs.DEFAULT_PROMPT) }
    var autoAiEnabled by remember { mutableStateOf(prefs.getBoolean(CameraPrefs.KEY_AUTO_AI, true)) }
    var useFastGrade by remember { mutableStateOf(prefs.getBoolean(CameraPrefs.KEY_USE_FAST_GRADE, true)) }
    var autoAiPopup by remember { mutableStateOf(prefs.getBoolean(CameraPrefs.KEY_AUTO_AI_POPUP, false)) }
    var watermarkEnabled by remember { mutableStateOf(prefs.getBoolean(CameraPrefs.KEY_WATERMARK, false)) }

    // Modes & camera state
    val modes = remember { listOf("SLO-MO", "VIDEO", "PHOTO", "PORTRAIT", "XPAN", "NIGHT", "PRO") }
    var selectedMode by remember { mutableStateOf("PHOTO") }
    val isVideoMode = selectedMode == "VIDEO" || selectedMode == "SLO-MO"

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var guideMode by remember { mutableIntStateOf(0) } // 0=Off, 1=3x3 Grid, 2=Crosshair
    var selectedAspect by remember { mutableStateOf("FULL") }
    var timerSeconds by remember { mutableIntStateOf(0) } // 0, 3, 10
    var activeCountdown by remember { mutableIntStateOf(0) }
    var selectedLut by remember { mutableStateOf(CameraLut.SONY_A1) }

    // Mode-specific states
    var xpanColorMode by remember { mutableStateOf("B&W") }
    var xpanFocalLength by remember { mutableStateOf("45mm") }
    var sloMoFps by remember { mutableIntStateOf(120) }
    var bokehAperture by remember { mutableFloatStateOf(1.4f) }

    // PRO Manual states
    var selectedProTab by remember { mutableStateOf("ISO") } // ISO, SHUTTER, WB, MF
    var proIso by remember { mutableIntStateOf(0) } // 0 = AUTO
    var proShutterIndex by remember { mutableIntStateOf(3) }
    val shutterSpeeds = remember {
        listOf(
            "1/1000" to 1_000_000L,
            "1/500" to 2_000_000L,
            "1/250" to 4_000_000L,
            "1/125" to 8_000_000L,
            "1/60" to 16_666_666L,
            "1/30" to 33_333_333L,
            "1/15" to 66_666_666L
        )
    }
    var proWbIndex by remember { mutableIntStateOf(0) }
    val wbOptions = remember {
        listOf(
            "AUTO" to CaptureRequest.CONTROL_AWB_MODE_AUTO,
            "DAY" to CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT,
            "CLOUD" to CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT,
            "WARM" to CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT,
            "COOL" to CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
        )
    }
    var proManualFocus by remember { mutableFloatStateOf(-1f) } // -1f = Auto AF, 0..10f = MF

    // Recording states
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }

    // Overlays & Trays
    var showBokehSlider by remember { mutableStateOf(false) }
    var showLutTray by remember { mutableStateOf(false) }
    var showZoomSlider by remember { mutableStateOf(false) }
    var showExposureBar by remember { mutableStateOf(false) }
    var exposureFraction by remember { mutableFloatStateOf(0.5f) }
    var showGlassMenu by remember { mutableStateOf(false) }
    var showDirectAiSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Focus & Thumbnail
    var focusOffset by remember { mutableStateOf<Offset?>(null) }
    var focusPulse by remember { mutableStateOf(false) }
    var isDraggingExposure by remember { mutableStateOf(false) }
    var shutterFlash by remember { mutableStateOf(false) }
    var lastSavedUri by remember { mutableStateOf<Uri?>(null) }
    var lastThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Rich Physics Animations
    var targetZoom by remember { mutableFloatStateOf(1f) }
    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "zoomSpring"
    )
    var modeSwitching by remember { mutableStateOf(false) }
    var cardFlipAngle by remember { mutableFloatStateOf(0f) }
    val animatedFlipY by animateFloatAsState(
        targetValue = cardFlipAngle,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "preview3DFlip"
    )
    var flipIconSpin by remember { mutableFloatStateOf(0f) }
    val animatedFlipSpin by animateFloatAsState(
        targetValue = flipIconSpin,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessLow),
        label = "flipIconSpin"
    )

    val anyModalOpen = showGlassMenu || showDirectAiSheet || showSettingsDialog
    val targetPreviewBlur = when {
        modeSwitching -> 42f
        anyModalOpen -> 26f
        else -> 0f
    }
    val animatedBlur by animateFloatAsState(
        targetValue = targetPreviewBlur,
        animationSpec = tween(durationMillis = if (modeSwitching) 140 else 300),
        label = "gpuBlur"
    )
    val previewScale by animateFloatAsState(
        targetValue = when {
            modeSwitching -> 0.94f
            anyModalOpen -> 0.97f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "previewScale"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (focusPulse) 1.30f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "focusBounce"
    )

    // Recording pulse animation
    val recPulseTransition = rememberInfiniteTransition(label = "recPulse")
    val recDotAlpha by recPulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "recAlpha"
    )

    // Camera handles
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val modeScrollState = rememberScrollState()

    fun switchMode(newMode: String) {
        if (newMode == selectedMode) return
        if (isRecording) {
            Toast.makeText(context, "Adhi recording stop kar!", Toast.LENGTH_SHORT).show()
            return
        }
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        modeSwitching = true
        selectedMode = newMode
        if (newMode != "PORTRAIT") showBokehSlider = false
        if (newMode == "XPAN") {
            targetZoom = when (xpanFocalLength) {
                "30mm" -> 1.0f
                "45mm" -> 1.5f
                else -> 3.0f
            }
        }
    }

    // Auto-scroll mode bar to keep selected mode centered
    LaunchedEffect(selectedMode) {
        val idx = modes.indexOf(selectedMode).coerceAtLeast(0)
        val itemPx = (78 * density).toInt()
        modeScrollState.animateScrollTo((idx * itemPx - itemPx).coerceAtLeast(0))
    }

    // Live recording timer
    LaunchedEffect(isRecording, isPaused) {
        while (isRecording) {
            delay(1000)
            if (!isPaused) recordingSeconds++
        }
    }

    LaunchedEffect(modeSwitching) {
        if (modeSwitching) {
            delay(250)
            modeSwitching = false
        }
    }

    LaunchedEffect(animatedZoom, camera) {
        val cam = camera ?: return@LaunchedEffect
        val zState = cam.cameraInfo.zoomState.value
        val minZ = zState?.minZoomRatio ?: 1f
        val maxZ = zState?.maxZoomRatio ?: 5f
        cam.cameraControl.setZoomRatio(animatedZoom.coerceIn(minZ, maxZ))
    }

    LaunchedEffect(focusOffset, isDraggingExposure) {
        if (focusOffset != null && !isDraggingExposure) {
            delay(3200)
            focusOffset = null
        }
    }

    LaunchedEffect(focusPulse) {
        if (focusPulse) {
            delay(95)
            focusPulse = false
        }
    }

    LaunchedEffect(shutterFlash) {
        if (shutterFlash) {
            delay(110)
            shutterFlash = false
        }
    }

    // Re-bind CameraX cleanly for Photo vs Video/Slo-Mo (2 streams max -> rock-solid on every Android!)
    LaunchedEffect(lensFacing, flashMode, isVideoMode) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                cameraProvider.unbindAll()
                if (isVideoMode) {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.FHD))
                        .build()
                    val vCap = VideoCapture.withOutput(recorder)
                    camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, vCap)
                    videoCapture = vCap
                    imageCapture = null
                } else {
                    val iCap = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setFlashMode(flashMode)
                        .build()
                    camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, iCap)
                    imageCapture = iCap
                    videoCapture = null
                }
                targetZoom = 1f
            } catch (e: Exception) {
                Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Apply Camera2 Interop settings for PRO, NIGHT, and SLO-MO safely
    LaunchedEffect(camera, selectedMode, proIso, proShutterIndex, proWbIndex, proManualFocus, sloMoFps) {
        val cam = camera ?: return@LaunchedEffect
        val c2Control = Camera2CameraControl.from(cam.cameraControl)
        try {
            when (selectedMode) {
                "PRO" -> {
                    val builder = CaptureRequestOptions.Builder()
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, wbOptions[proWbIndex].second)
                    if (proIso > 0) {
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                        builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, proIso)
                        builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, shutterSpeeds[proShutterIndex].second)
                    } else {
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                    }
                    if (proManualFocus >= 0f) {
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                        builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, proManualFocus)
                    } else {
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    }
                    c2Control.setCaptureRequestOptions(builder.build())
                }
                "SLO-MO" -> {
                    val c2Info = Camera2CameraInfo.from(cam.cameraInfo)
                    val ranges = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    val bestRange = ranges?.maxByOrNull { it.upper } ?: Range(30, 30)
                    val opts = CaptureRequestOptions.Builder()
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, bestRange)
                        .build()
                    c2Control.setCaptureRequestOptions(opts)
                }
                "NIGHT" -> {
                    c2Control.clearCaptureRequestOptions()
                    val expState = cam.cameraInfo.exposureState
                    if (expState.isExposureCompensationSupported) {
                        val boost = (expState.exposureCompensationRange.upper * 0.35f).roundToInt()
                        cam.cameraControl.setExposureCompensationIndex(boost)
                    }
                }
                else -> {
                    c2Control.clearCaptureRequestOptions()
                }
            }
        } catch (_: Exception) {
            // Gracefully ignore unsupported Camera2 options on budget sensors
        }
    }

    fun applyExposure(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        exposureFraction = clamped
        val cam = camera ?: return
        val state = cam.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) return
        val range = state.exposureCompensationRange
        val index = (range.lower + (range.upper - range.lower) * clamped).roundToInt()
        cam.cameraControl.setExposureCompensationIndex(index.coerceIn(range.lower, range.upper))
    }

    fun buildCurrentAiPrompt(): String {
        val apertureLabel = String.format(Locale.US, "f/%.1f", bokehAperture)
        return if (selectedMode == "PORTRAIT") {
            "PORTRAIT BOKEH ($apertureLabel): Apply authentic Sony 85mm $apertureLabel optical background bokeh blur while keeping the face sharp.\n\n$promptText"
        } else {
            promptText
        }
    }

    @SuppressLint("MissingPermission")
    fun toggleVideoRecording() {
        val vCap = videoCapture ?: return
        val currentRec = activeRecording
        if (currentRec != null) {
            currentRec.stop()
            activeRecording = null
            isRecording = false
            isPaused = false
            recordingSeconds = 0L
            return
        }

        val prefix = if (selectedMode == "SLO-MO") "SLOMO_${sloMoFps}FPS_" else "VID_"
        val name = "${prefix}${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/LiquidGlassCam")
            }
        }
        val mediaStoreOutput = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        var pending = vCap.output.prepareRecording(context, mediaStoreOutput)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pending = pending.withAudioEnabled()
        }

        recordingSeconds = 0L
        isPaused = false
        isRecording = true

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    isPaused = false
                    activeRecording = null
                    if (!event.hasError()) {
                        Toast.makeText(context, "Video saved in Movies/LiquidGlassCam!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Video error: ${event.error}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun executePhotoCapture() {
        val capture = imageCapture ?: return
        shutterFlash = true
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

        val cacheFile = File(context.cacheDir, "raw_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(cacheFile).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = saveOriginalToGallery(context, cacheFile)
                    if (savedUri != null) lastSavedUri = savedUri

                    // Load circular gallery thumbnail asynchronously
                    scope.launch(Dispatchers.IO) {
                        val thumb = decodeTinyThumb(cacheFile.absolutePath)
                        if (thumb != null) {
                            withContext(Dispatchers.Main) { lastThumbBitmap = thumb }
                        }
                    }

                    if (selectedMode == "XPAN") {
                        val req = OneTimeWorkRequestBuilder<GeminiEnhanceWorker>()
                            .setInputData(
                                workDataOf(
                                    "image_path" to cacheFile.absolutePath,
                                    "capture_mode" to "XPAN",
                                    "xpan_filter" to xpanColorMode,
                                    "xpan_focal" to xpanFocalLength
                                )
                            )
                            .build()
                        WorkManager.getInstance(context).enqueue(req)
                        return
                    }

                    if (selectedMode == "NIGHT") {
                        val req = OneTimeWorkRequestBuilder<GeminiEnhanceWorker>()
                            .setInputData(
                                workDataOf(
                                    "image_path" to cacheFile.absolutePath,
                                    "capture_mode" to "NIGHT",
                                    "aspect_ratio" to selectedAspect
                                )
                            )
                            .build()
                        WorkManager.getInstance(context).enqueue(req)
                        return
                    }

                    val isAiMode = selectedMode == "PHOTO" || selectedMode == "PORTRAIT" || selectedMode == "PRO"
                    if ((selectedMode == "PHOTO" || selectedMode == "PORTRAIT") && autoAiPopup && savedUri != null) {
                        showDirectAiSheet = true
                    }

                    val shouldProcess = (autoAiEnabled && isAiMode) || selectedLut != CameraLut.ORIGINAL || watermarkEnabled || selectedAspect != "FULL"
                    if (shouldProcess) {
                        if (!useFastGrade && apiKey.isBlank()) {
                            Toast.makeText(context, "Settings madhe Fast Grade ON kar kinva API key tak.", Toast.LENGTH_SHORT).show()
                            cacheFile.delete()
                        } else {
                            val req = OneTimeWorkRequestBuilder<GeminiEnhanceWorker>()
                                .setInputData(
                                    workDataOf(
                                        "image_path" to cacheFile.absolutePath,
                                        "capture_mode" to selectedMode,
                                        "bokeh_aperture" to bokehAperture,
                                        "lut_name" to selectedLut.name,
                                        "aspect_ratio" to selectedAspect
                                    )
                                )
                                .build()
                            WorkManager.getInstance(context).enqueue(req)
                        }
                    } else {
                        cacheFile.delete()
                    }
                }

                override fun onError(exc: ImageCaptureException) {
                    Toast.makeText(context, "Capture failed: ${exc.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    fun triggerShutter() {
        if (isVideoMode) {
            toggleVideoRecording()
            return
        }
        if (activeCountdown > 0) return
        if (timerSeconds > 0) {
            scope.launch {
                for (sec in timerSeconds downTo 1) {
                    activeCountdown = sec
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    delay(1000)
                }
                activeCountdown = 0
                executePhotoCapture()
            }
        } else {
            executePhotoCapture()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // LIVE VIEWFINDER WITH 3D FLIP + GPU BLUR + LIVE LUT PREVIEW
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = previewScale
                    scaleY = previewScale
                    rotationY = animatedFlipY
                    cameraDistance = 14f * density
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (anyModalOpen) return@detectTapGestures
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        focusOffset = offset
                        focusPulse = true
                        val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(
                            point,
                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                        )
                            .setAutoCancelDuration(4, TimeUnit.SECONDS)
                            .build()
                        camera?.cameraControl?.startFocusAndMetering(action)
                    }
                }
        ) {
            AndroidView(
                factory = { previewView },
                update = { pView ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val blurEffect = if (animatedBlur > 0.8f) {
                            android.graphics.RenderEffect.createBlurEffect(
                                animatedBlur, animatedBlur, android.graphics.Shader.TileMode.CLAMP
                            )
                        } else null

                        val liveMatrix = when {
                            selectedMode == "XPAN" && xpanColorMode == "B&W" -> CameraLut.NOIR_BW.toColorMatrix()
                            selectedMode == "XPAN" -> CameraLut.KODAK_GOLD.toColorMatrix()
                            else -> selectedLut.toColorMatrix()
                        }
                        val colorEffect = liveMatrix?.let {
                            android.graphics.RenderEffect.createColorFilterEffect(
                                android.graphics.ColorMatrixColorFilter(it)
                            )
                        }

                        val finalEffect = when {
                            blurEffect != null && colorEffect != null ->
                                android.graphics.RenderEffect.createChainEffect(blurEffect, colorEffect)
                            blurEffect != null -> blurEffect
                            colorEffect != null -> colorEffect
                            else -> null
                        }
                        pView.setRenderEffect(finalEffect)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Translucent dark veil during mode blur / modal open
        if (animatedBlur > 0.5f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (animatedBlur / 42f) * 0.34f))
            )
        }

        // XPAN 65:24 LETTERBOX FRAME WITH WHITE CORNERS, TICKS & ORANGE DOT
        AnimatedVisibility(
            visible = selectedMode == "XPAN",
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().weight(0.85f).background(Color.Black))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(65f / 24f)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val corner = 20f
                        val stroke = 3.5f
                        val tick = 10f
                        val c = Color.White.copy(alpha = 0.92f)
                        drawLine(c, Offset(0f, 0f), Offset(corner, 0f), stroke)
                        drawLine(c, Offset(0f, 0f), Offset(0f, corner), stroke)
                        drawLine(c, Offset(w - corner, 0f), Offset(w, 0f), stroke)
                        drawLine(c, Offset(w, 0f), Offset(w, corner), stroke)
                        drawLine(c, Offset(0f, h), Offset(corner, h), stroke)
                        drawLine(c, Offset(0f, h - corner), Offset(0f, h), stroke)
                        drawLine(c, Offset(w - corner, h), Offset(w, h), stroke)
                        drawLine(c, Offset(w, h - corner), Offset(w, h), stroke)
                        drawLine(c, Offset(w / 2f, 0f), Offset(w / 2f, tick), 2.5f)
                        drawLine(c, Offset(w / 2f, h - tick), Offset(w / 2f, h), 2.5f)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.25f)
                        .background(Color.Black)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(GlassColors.XpanOrange))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "XPAN · 65:24",
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "$xpanFocalLength · $xpanColorMode",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }

        // Aspect Ratio Masks (4:3, 1:1)
        AnimatedVisibility(
            visible = (selectedAspect == "4:3" || selectedAspect == "1:1") && selectedMode != "XPAN",
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            val topPad = if (selectedAspect == "1:1") 165.dp else 105.dp
            val botPad = if (selectedAspect == "1:1") 225.dp else 165.dp
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().height(topPad).background(Color.Black.copy(alpha = 0.85f)))
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.fillMaxWidth().height(botPad).background(Color.Black.copy(alpha = 0.85f)))
            }
        }

        // Guides Overlay (3x3 Rule-of-Thirds or Crosshair Level)
        if (guideMode > 0 && selectedMode != "XPAN") {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val lineColor = Color.White.copy(alpha = 0.36f)
                if (guideMode == 1) {
                    drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.5f)
                    drawLine(lineColor, Offset(2 * w / 3f, 0f), Offset(2 * w / 3f, h), strokeWidth = 1.5f)
                    drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.5f)
                    drawLine(lineColor, Offset(0f, 2 * h / 3f), Offset(w, 2 * h / 3f), strokeWidth = 1.5f)
                } else {
                    val cx = w / 2f
                    val cy = h / 2f
                    drawLine(GlassColors.Gold.copy(alpha = 0.7f), Offset(cx - 56f, cy), Offset(cx + 56f, cy), strokeWidth = 2.5f)
                    drawLine(GlassColors.Gold.copy(alpha = 0.7f), Offset(cx, cy - 56f), Offset(cx, cy + 56f), strokeWidth = 2.5f)
                    drawCircle(Color.White.copy(alpha = 0.45f), radius = 14f, center = Offset(cx, cy))
                }
            }
        }

        // Shutter flash animation
        AnimatedVisibility(
            visible = shutterFlash,
            enter = fadeIn(tween(40)),
            exit = fadeOut(tween(130)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)))
        }

        // Big Animated Timer Countdown (3 - 2 - 1)
        AnimatedVisibility(
            visible = activeCountdown > 0,
            enter = fadeIn() + scaleIn(spring(dampingRatio = 0.45f)),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            AnimatedContent(
                targetState = activeCountdown,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.45f), initialScale = 1.6f))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.6f))
                },
                label = "timerPop"
            ) { sec ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(120.dp)
                        .liquidGlass(CircleShape, highlightGold = true, shimmer = true)
                ) {
                    Text(
                        text = "$sec",
                        color = GlassColors.Gold,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Spring Tap-to-Focus Box + Vertical Sun Exposure Slider
        focusOffset?.let { pos ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (pos.x - 46.dp.toPx()).roundToInt().coerceAtLeast(12),
                            (pos.y - 54.dp.toPx()).roundToInt().coerceAtLeast(110)
                        )
                    }
                    .graphicsLayer(scaleX = focusScale, scaleY = focusScale)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (selectedMode == "PORTRAIT") {
                        Box(
                            modifier = Modifier
                                .liquidGlass(RoundedCornerShape(10.dp), highlightGold = true)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("• AF LOCK", color = GlassColors.Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                    }
                    Canvas(modifier = Modifier.size(86.dp)) {
                        val s = size.width
                        val corner = 22f
                        val tick = 7f
                        val stroke = 4f
                        drawLine(GlassColors.Gold, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(0f, 0f), Offset(0f, corner), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(s - corner, 0f), Offset(s, 0f), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(s, 0f), Offset(s, corner), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(0f, s), Offset(corner, s), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(0f, s - corner), Offset(0f, s), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(s - corner, s), Offset(s, s), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(s, s - corner), Offset(s, s), stroke, StrokeCap.Round)
                        drawLine(GlassColors.Gold, Offset(s / 2f, 0f), Offset(s / 2f, tick), 2.5f)
                        drawLine(GlassColors.Gold, Offset(s / 2f, s - tick), Offset(s / 2f, s), 2.5f)
                        drawLine(GlassColors.Gold, Offset(0f, s / 2f), Offset(tick, s / 2f), 2.5f)
                        drawLine(GlassColors.Gold, Offset(s - tick, s / 2f), Offset(s, s / 2f), 2.5f)
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (selectedMode == "PORTRAIT") {
                        Text(String.format(Locale.US, "f/%.1f", bokehAperture), color = GlassColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .width(28.dp)
                            .height(92.dp)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { isDraggingExposure = true },
                                    onDragEnd = { isDraggingExposure = false },
                                    onDragCancel = { isDraggingExposure = false }
                                ) { _, dragAmount ->
                                    applyExposure(exposureFraction - (dragAmount / 230f))
                                }
                            }
                    ) {
                        Box(modifier = Modifier.width(1.5.dp).height(92.dp).background(GlassColors.Gold.copy(alpha = 0.55f)))
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = "Exposure",
                            tint = GlassColors.Gold,
                            modifier = Modifier
                                .offset { IntOffset(0, ((1f - exposureFraction) * 72.dp.toPx()).roundToInt()) }
                                .size(20.dp)
                        )
                    }
                }
            }
        }

        // TOP LIQUID GLASS BAR + CONTEXTUAL STATUS PILLS
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 10.dp, start = 14.dp, end = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(28.dp), shimmer = true)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val aiActiveHere = autoAiEnabled && !isVideoMode && selectedMode != "XPAN"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .jellyBounceClick {
                            autoAiEnabled = !autoAiEnabled
                            prefs.edit().putBoolean(CameraPrefs.KEY_AUTO_AI, autoAiEnabled).apply()
                        }
                        .liquidGlass(CircleShape, highlightGold = aiActiveHere)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (autoAiEnabled) "AI" else "OFF",
                        color = if (aiActiveHere) GlassColors.Gold else Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .jellyBounceClick {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                                else -> ImageCapture.FLASH_MODE_OFF
                            }
                        }
                ) {
                    Icon(
                        imageVector = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> Icons.Default.FlashOn
                            ImageCapture.FLASH_MODE_AUTO -> Icons.Default.FlashAuto
                            else -> Icons.Default.FlashOff
                        },
                        contentDescription = "Flash",
                        tint = if (flashMode == ImageCapture.FLASH_MODE_OFF) Color.White else GlassColors.Gold
                    )
                }

                // Aspect Ratio Button
                Box(
                    modifier = Modifier
                        .jellyBounceClick {
                            selectedAspect = when (selectedAspect) {
                                "FULL" -> "4:3"
                                "4:3" -> "16:9"
                                "16:9" -> "1:1"
                                else -> "FULL"
                            }
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (selectedAspect == "FULL") GlassColors.Gold else Color.White.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = selectedAspect,
                        color = if (selectedAspect == "FULL") GlassColors.Gold else Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // LUT Filter Toggle Pill
                Box(
                    modifier = Modifier
                        .jellyBounceClick { showLutTray = !showLutTray }
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showLutTray || selectedLut != CameraLut.ORIGINAL) GlassColors.Gold.copy(alpha = 0.2f) else Color.Transparent)
                        .border(1.dp, if (showLutTray || selectedLut != CameraLut.ORIGINAL) GlassColors.Gold else Color.White.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "LUT",
                        color = if (showLutTray || selectedLut != CameraLut.ORIGINAL) GlassColors.Gold else Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Timer Quick Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .jellyBounceClick {
                            timerSeconds = when (timerSeconds) {
                                0 -> 3
                                3 -> 10
                                else -> 0
                            }
                        }
                        .padding(horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Timer",
                            tint = if (timerSeconds > 0) GlassColors.Gold else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        if (timerSeconds > 0) {
                            Text("${timerSeconds}s", color = GlassColors.Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .jellyBounceClick { showSettingsDialog = true }
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(21.dp))
                }
            }

            // Live Video Recording Timer Pill
            AnimatedVisibility(
                visible = isRecording,
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.55f)),
                exit = fadeOut() + scaleOut()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .liquidGlass(RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(GlassColors.RecordRed.copy(alpha = if (isPaused) 0.4f else recDotAlpha))
                    )
                    val mins = recordingSeconds / 60
                    val secs = recordingSeconds % 60
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isPaused) {
                        Text("PAUSED", color = GlassColors.Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // AE/AF LOCK Badge
            AnimatedVisibility(
                visible = focusOffset != null && !isRecording,
                enter = fadeIn(tween(160)) + scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.8f),
                exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.85f)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .liquidGlass(RoundedCornerShape(16.dp), highlightGold = true)
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text("AE/AF LOCK", color = GlassColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
            }

            // Contextual Mode Badges (Portrait Bokeh, XPAN, Night, Pro)
            AnimatedVisibility(
                visible = selectedMode == "PORTRAIT" && focusOffset == null && !isRecording,
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.85f),
                exit = fadeOut(tween(140))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .jellyBounceClick { showBokehSlider = !showBokehSlider }
                        .liquidGlass(RoundedCornerShape(20.dp), highlightGold = showBokehSlider)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Portrait Bokeh • ${String.format(Locale.US, "f/%.1f", bokehAperture)}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            AnimatedVisibility(
                visible = selectedMode == "XPAN" && focusOffset == null,
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.85f),
                exit = fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .liquidGlass(RoundedCornerShape(18.dp), highlightGold = true)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "XPAN 65:24 · $xpanFocalLength $xpanColorMode",
                        color = GlassColors.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            AnimatedVisibility(
                visible = selectedMode == "NIGHT" && focusOffset == null,
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.85f),
                exit = fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .liquidGlass(RoundedCornerShape(18.dp), highlightGold = true)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text("NIGHT BOOST • LOW-LIGHT AI", color = GlassColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // BOTTOM CONTROLS STACK
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            // LIVE LUT FILTER CAROUSEL TRAY
            AnimatedVisibility(
                visible = showLutTray && selectedMode != "XPAN",
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.58f)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    CameraLut.values().forEach { lut ->
                        val active = selectedLut == lut
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .jellyBounceClick(scaleDown = 0.86f) { selectedLut = lut }
                                .then(
                                    if (active) Modifier.liquidGlass(RoundedCornerShape(16.dp), highlightGold = true)
                                    else Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x22FFFFFF))
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = lut.label,
                                color = if (active) GlassColors.Gold else Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // PRO MANUAL CONTROLS DECK (ISO | SHUTTER | WB | MF)
            AnimatedVisibility(
                visible = selectedMode == "PRO",
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.58f)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val tabs = listOf(
                            "ISO" to (if (proIso == 0) "AUTO" else "$proIso"),
                            "SHUTTER" to (if (proIso == 0) "AUTO" else shutterSpeeds[proShutterIndex].first),
                            "WB" to wbOptions[proWbIndex].first,
                            "MF" to (if (proManualFocus < 0f) "AUTO" else String.format(Locale.US, "%.1f", proManualFocus))
                        )
                        tabs.forEach { (tab, valueLabel) ->
                            val active = selectedProTab == tab
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .jellyBounceClick(scaleDown = 0.88f) { selectedProTab = tab }
                                    .then(if (active) Modifier.liquidGlassCapsule(RoundedCornerShape(14.dp)) else Modifier)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(tab, color = if (active) GlassColors.Gold else Color.White.copy(alpha = 0.65f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(valueLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    when (selectedProTab) {
                        "ISO" -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "AUTO",
                                    color = if (proIso == 0) GlassColors.Gold else Color.White.copy(alpha = 0.6f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.jellyBounceClick { proIso = 0 }.padding(end = 8.dp)
                                )
                                Slider(
                                    value = proIso.toFloat(),
                                    onValueChange = { proIso = if (it < 80f) 0 else (it / 50f).roundToInt() * 50 },
                                    valueRange = 0f..3200f,
                                    colors = SliderDefaults.colors(thumbColor = GlassColors.Gold, activeTrackColor = GlassColors.Gold),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        "SHUTTER" -> {
                            Slider(
                                value = proShutterIndex.toFloat(),
                                onValueChange = {
                                    if (proIso == 0) proIso = 200
                                    proShutterIndex = it.roundToInt().coerceIn(0, shutterSpeeds.lastIndex)
                                },
                                valueRange = 0f..shutterSpeeds.lastIndex.toFloat(),
                                colors = SliderDefaults.colors(thumbColor = GlassColors.Gold, activeTrackColor = GlassColors.Gold),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        "WB" -> {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                wbOptions.forEachIndexed { idx, (label, _) ->
                                    val active = proWbIndex == idx
                                    Box(
                                        modifier = Modifier
                                            .jellyBounceClick { proWbIndex = idx }
                                            .then(if (active) Modifier.liquidGlassCapsule(RoundedCornerShape(12.dp)) else Modifier)
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(label, color = if (active) GlassColors.Gold else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        "MF" -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "AF",
                                    color = if (proManualFocus < 0f) GlassColors.Gold else Color.White.copy(alpha = 0.6f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.jellyBounceClick { proManualFocus = -1f }.padding(end = 8.dp)
                                )
                                Slider(
                                    value = if (proManualFocus < 0f) 0f else proManualFocus,
                                    onValueChange = { proManualFocus = it },
                                    valueRange = 0f..10f,
                                    colors = SliderDefaults.colors(thumbColor = GlassColors.Gold, activeTrackColor = GlassColors.Gold),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Bokeh Aperture Slider
            AnimatedVisibility(
                visible = selectedMode == "PORTRAIT" && showBokehSlider,
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.58f)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.BlurOn, contentDescription = null, tint = GlassColors.Gold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(String.format(Locale.US, "f/%.1f", bokehAperture), color = GlassColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = bokehAperture,
                        onValueChange = { bokehAperture = (it * 10).roundToInt() / 10f },
                        valueRange = 1.4f..8.0f,
                        colors = SliderDefaults.colors(thumbColor = GlassColors.Gold, activeTrackColor = GlassColors.Gold),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            // Exposure Slider
            AnimatedVisibility(
                visible = showExposureBar,
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.58f)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = GlassColors.Gold, modifier = Modifier.size(18.dp))
                    Slider(
                        value = exposureFraction,
                        onValueChange = { applyExposure(it) },
                        colors = SliderDefaults.colors(thumbColor = GlassColors.Gold, activeTrackColor = GlassColors.Gold),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            // Smooth Zoom Slider
            AnimatedVisibility(
                visible = showZoomSlider,
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.58f)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Text(String.format(Locale.US, "%.1fx", targetZoom), color = GlassColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = targetZoom,
                        onValueChange = { targetZoom = it },
                        valueRange = 1f..5f,
                        colors = SliderDefaults.colors(thumbColor = GlassColors.Gold, activeTrackColor = GlassColors.Gold),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            // SLIDING SPRING-BOUNCE ZOOM PILLS (1x 2 3 5)
            val zoomStops = listOf(1f, 2f, 3f, 5f)
            val activeZoomIndex = zoomStops.indices.minByOrNull { abs(targetZoom - zoomStops[it]) } ?: 0
            val zoomOrbOffset by animateDpAsState(
                targetValue = 42.dp * activeZoomIndex,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
                label = "zoomOrbSlide"
            )
            Box(
                modifier = Modifier
                    .liquidGlass(RoundedCornerShape(24.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = zoomOrbOffset)
                        .size(36.dp)
                        .liquidGlassCapsule(CircleShape)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    zoomStops.forEachIndexed { idx, z ->
                        val isSelected = idx == activeZoomIndex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .jellyBounceClick(scaleDown = 0.80f) {
                                    if (isSelected) showZoomSlider = !showZoomSlider else targetZoom = z
                                }
                        ) {
                            Text(
                                text = if (isSelected) "${z.toInt()}x" else "${z.toInt()}",
                                color = if (isSelected) GlassColors.Gold else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // SLO-MO 120 FPS / 240 FPS LIQUID GLASS PILL
            AnimatedVisibility(
                visible = selectedMode == "SLO-MO",
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.55f), initialScale = 0.88f) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    listOf(120, 240).forEach { fps ->
                        val active = sloMoFps == fps
                        Box(
                            modifier = Modifier
                                .jellyBounceClick { sloMoFps = fps }
                                .then(if (active) Modifier.liquidGlassCapsule(RoundedCornerShape(16.dp)) else Modifier)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$fps FPS",
                                color = if (active) GlassColors.Gold else Color.White.copy(alpha = 0.8f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // XPAN FILTER & FOCAL BAR (B&W | COLOR | 30mm 45mm 90mm)
            AnimatedVisibility(
                visible = selectedMode == "XPAN",
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.55f), initialScale = 0.88f) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .padding(top = 10.dp, start = 16.dp, end = 16.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    listOf("B&W", "COLOR").forEach { filter ->
                        val active = xpanColorMode == filter
                        Box(
                            modifier = Modifier
                                .jellyBounceClick(scaleDown = 0.85f) { xpanColorMode = filter }
                                .then(if (active) Modifier.liquidGlassCapsule(RoundedCornerShape(16.dp)) else Modifier)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = filter,
                                color = if (active) GlassColors.XpanOrange else Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(Color.White.copy(alpha = 0.28f))
                    )

                    listOf("30mm" to 1.0f, "45mm" to 1.5f, "90mm" to 3.0f).forEach { (focal, zoomVal) ->
                        val active = xpanFocalLength == focal
                        Box(
                            modifier = Modifier
                                .jellyBounceClick(scaleDown = 0.85f) {
                                    xpanFocalLength = focal
                                    targetZoom = zoomVal
                                }
                                .then(if (active) Modifier.liquidGlassCapsule(RoundedCornerShape(16.dp)) else Modifier)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = focal,
                                color = if (active) GlassColors.Gold else Color.White.copy(alpha = 0.82f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SHUTTER ROW: [Left Tools] | [Morphing Spring Shutter] | [9-Dots / Pause]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    AnimatedVisibility(
                        visible = selectedMode == "PORTRAIT",
                        enter = fadeIn() + scaleIn(spring(dampingRatio = 0.50f)),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .jellyBounceClick { showBokehSlider = !showBokehSlider }
                                .liquidGlass(CircleShape, highlightGold = showBokehSlider)
                        ) {
                            Text("f", color = GlassColors.Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
                        }
                    }

                    AnimatedVisibility(
                        visible = lastSavedUri != null && !isVideoMode && selectedMode != "XPAN",
                        enter = fadeIn() + scaleIn(spring(dampingRatio = 0.50f)),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .jellyBounceClick { showDirectAiSheet = !showDirectAiSheet }
                                .liquidGlass(CircleShape, highlightGold = true, shimmer = true)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Direct AI", tint = GlassColors.Gold, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Pause / Resume button during Video Recording
                    AnimatedVisibility(
                        visible = isRecording,
                        enter = fadeIn() + scaleIn(spring(dampingRatio = 0.50f)),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .jellyBounceClick {
                                    val rec = activeRecording ?: return@jellyBounceClick
                                    if (isPaused) {
                                        rec.resume()
                                        isPaused = false
                                    } else {
                                        rec.pause()
                                        isPaused = true
                                    }
                                }
                                .liquidGlass(CircleShape, highlightGold = isPaused)
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = "Pause/Resume",
                                tint = if (isPaused) GlassColors.Gold else Color.White
                            )
                        }
                    }
                }

                // MORPHING SPRING SHUTTER BUTTON (White Circle -> Red Circle -> Red Rounded Square)
                val innerSize by animateDpAsState(
                    targetValue = if (isRecording) 34.dp else 62.dp,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
                    label = "shutterInnerSize"
                )
                val innerRadius by animateDpAsState(
                    targetValue = if (isRecording) 10.dp else 31.dp,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                    label = "shutterInnerCorner"
                )
                val shutterColor by animateColorAsState(
                    targetValue = if (isVideoMode) GlassColors.RecordRed else Color.White,
                    animationSpec = tween(220),
                    label = "shutterColor"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(78.dp)
                        .jellyBounceClick(scaleDown = 0.84f) { triggerShutter() }
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .size(innerSize)
                            .clip(RoundedCornerShape(innerRadius))
                            .background(shutterColor)
                    )
                }

                // 9-Dots Liquid Glass Control Center Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .jellyBounceClick { showGlassMenu = !showGlassMenu }
                        .liquidGlass(CircleShape, highlightGold = showGlassMenu)
                ) {
                    Icon(Icons.Default.Apps, contentDescription = "Menu", tint = if (showGlassMenu) GlassColors.Gold else Color.White)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // BOTTOM ROW: Live Gallery Thumbnail | ELASTIC SLIDING LIQUID GLASS MODE BAR | 3D Flip Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                // Live Gallery Thumbnail Circle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .jellyBounceClick {
                            val intent = Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                            context.startActivity(intent)
                        }
                        .liquidGlass(CircleShape)
                ) {
                    val thumb = lastThumbBitmap
                    if (thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = "Last Capture",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                }

                // SCROLLABLE ELASTIC LIQUID GLASS MODE CAROUSEL (7 MODES!)
                val itemWidth = 78.dp
                val selectedIdx = modes.indexOf(selectedMode).coerceAtLeast(0)
                val capsuleOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIdx,
                    animationSpec = spring(
                        dampingRatio = 0.52f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "modeCapsuleSlide"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .height(44.dp)
                        .liquidGlass(RoundedCornerShape(26.dp))
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(modeScrollState)
                    ) {
                        // Sliding Liquid Glass Pill
                        Box(
                            modifier = Modifier
                                .offset(x = capsuleOffset)
                                .width(itemWidth)
                                .fillMaxHeight()
                                .liquidGlassCapsule(RoundedCornerShape(20.dp))
                        )
                        Row(modifier = Modifier.fillMaxHeight()) {
                            modes.forEach { mode ->
                                val active = selectedMode == mode
                                val textColor by animateColorAsState(
                                    targetValue = if (active) GlassColors.Gold else Color.White.copy(alpha = 0.72f),
                                    animationSpec = tween(180),
                                    label = "modeTxtColor"
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(itemWidth)
                                        .fillMaxHeight()
                                        .jellyBounceClick(scaleDown = 0.90f) { switchMode(mode) }
                                ) {
                                    Text(
                                        text = mode,
                                        color = textColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 3D Flip Camera Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .jellyBounceClick {
                            if (isRecording) return@jellyBounceClick
                            modeSwitching = true
                            flipIconSpin += 180f
                            cardFlipAngle = if (cardFlipAngle == 0f) 360f else 0f
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        }
                        .liquidGlass(CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Flip",
                        tint = Color.White,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer(rotationZ = animatedFlipSpin)
                    )
                }
            }
        }

        // DIRECT IN-APP LIQUID GLASS AI PICKER (Gemini | ChatGPT)
        AnimatedVisibility(
            visible = showDirectAiSheet && lastSavedUri != null,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.55f),
                initialOffsetY = { it / 2 }
            ) + scaleIn(spring(dampingRatio = 0.55f), initialScale = 0.86f),
            exit = fadeOut(tween(150)) + slideOutVertically { it / 2 } + scaleOut(targetScale = 0.9f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showDirectAiSheet = false }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 108.dp)
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(30.dp), highlightGold = true, shimmer = true)
                        .clickable(enabled = false) {}
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DIRECT 4K AI STUDIO",
                            color = GlassColors.Gold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(28.dp).jellyBounceClick { showDirectAiSheet = false }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Prompt auto-copy hoil — direct New Chat open kara:",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .jellyBounceClick {
                                    val uri = lastSavedUri ?: return@jellyBounceClick
                                    showDirectAiSheet = false
                                    launchDirectAiApp(context, uri, buildCurrentAiPrompt(), "com.google.android.apps.bard", "Gemini")
                                }
                                .liquidGlass(RoundedCornerShape(20.dp), highlightGold = true)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GlassColors.Gold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gemini", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .jellyBounceClick {
                                    val uri = lastSavedUri ?: return@jellyBounceClick
                                    showDirectAiSheet = false
                                    launchDirectAiApp(context, uri, buildCurrentAiPrompt(), "com.openai.chatgpt", "ChatGPT")
                                }
                                .liquidGlass(RoundedCornerShape(20.dp))
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = GlassColors.MintGreen, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ChatGPT", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 9-DOTS LIQUID GLASS CONTROL CENTER (9 REAL CONTROLS!)
        AnimatedVisibility(
            visible = showGlassMenu,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.55f),
                initialOffsetY = { it / 3 }
            ) + scaleIn(spring(dampingRatio = 0.55f), initialScale = 0.86f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showGlassMenu = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 92.dp)
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(32.dp), shimmer = true)
                        .clickable(enabled = false) {}
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("LIQUID GLASS CONTROLS", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(28.dp).jellyBounceClick { showGlassMenu = false }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        GlassControlTile(Icons.Default.FlashOn, "FLASH", flashMode != ImageCapture.FLASH_MODE_OFF) {
                            flashMode = if (flashMode == ImageCapture.FLASH_MODE_OFF) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                        }
                        GlassControlTile(Icons.Default.ColorLens, "LUT FILTER", selectedLut != CameraLut.ORIGINAL) {
                            showLutTray = !showLutTray
                            showGlassMenu = false
                        }
                        GlassControlTile(Icons.Default.BlurOn, "BOKEH", showBokehSlider) {
                            switchMode("PORTRAIT")
                            showBokehSlider = !showBokehSlider
                            showGlassMenu = false
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        GlassControlTile(Icons.Default.Tune, "EXPOSURE", showExposureBar) {
                            showExposureBar = !showExposureBar
                            showGlassMenu = false
                        }
                        GlassControlTile(
                            if (guideMode > 0) Icons.Default.GridOn else Icons.Default.GridOff,
                            when (guideMode) {
                                1 -> "GRID 3x3"
                                2 -> "LEVEL"
                                else -> "GUIDES"
                            },
                            guideMode > 0
                        ) {
                            guideMode = (guideMode + 1) % 3
                        }
                        GlassControlTile(Icons.Default.Timer, if (timerSeconds > 0) "${timerSeconds}s TIMER" else "TIMER", timerSeconds > 0) {
                            timerSeconds = when (timerSeconds) {
                                0 -> 3
                                3 -> 10
                                else -> 0
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        GlassControlTile(Icons.Default.FilterFrames, "WATERMARK", watermarkEnabled) {
                            watermarkEnabled = !watermarkEnabled
                            prefs.edit().putBoolean(CameraPrefs.KEY_WATERMARK, watermarkEnabled).apply()
                        }
                        GlassControlTile(Icons.Default.AutoAwesome, "AUTO AI", autoAiEnabled) {
                            autoAiEnabled = !autoAiEnabled
                            prefs.edit().putBoolean(CameraPrefs.KEY_AUTO_AI, autoAiEnabled).apply()
                        }
                        GlassControlTile(Icons.Default.Settings, "SETTINGS", useFastGrade || apiKey.isNotBlank()) {
                            showGlassMenu = false
                            showSettingsDialog = true
                        }
                    }
                }
            }
        }

        // APP SETTINGS DIALOG
        if (showSettingsDialog) {
            var tempKey by remember { mutableStateOf(apiKey) }
            var tempModel by remember { mutableStateOf(modelName) }
            var tempPrompt by remember { mutableStateOf(promptText) }
            var tempAuto by remember { mutableStateOf(autoAiEnabled) }
            var tempFast by remember { mutableStateOf(useFastGrade) }
            var tempAutoPopup by remember { mutableStateOf(autoAiPopup) }
            var tempWatermark by remember { mutableStateOf(watermarkEnabled) }

            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                containerColor = Color(0xEE14161D),
                title = {
                    Text("LiquidGlass Ultimate v2.0", color = GlassColors.Gold, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        SettingsSwitchRow("Background Auto-Process", "Photo/Portrait save zalyavar background grade", tempAuto) { tempAuto = it }
                        SettingsSwitchRow("Cinema Watermark Frame", "SONY A1 / HASSELBLAD XPAN gallery bar", tempWatermark) { tempWatermark = it }
                        SettingsSwitchRow("Photo nantar Direct AI Box", "Photo kadhtaach Gemini/ChatGPT popup yeil", tempAutoPopup) { tempAutoPopup = it }
                        SettingsSwitchRow("Zero-Lag Fast Grade (Free)", "0.2s LUT + Sony A1 Grade (Off = Cloud Gemini)", tempFast, goldTitle = true) { tempFast = it }

                        if (!tempFast) {
                            OutlinedTextField(
                                value = tempKey,
                                onValueChange = { tempKey = it },
                                label = { Text("Gemini API Key (Cloud)", color = Color.Gray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = GlassColors.Gold,
                                    unfocusedBorderColor = Color(0x33FFFFFF)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = tempModel,
                                onValueChange = { tempModel = it },
                                label = { Text("Gemini Image Model", color = Color.Gray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = GlassColors.Gold,
                                    unfocusedBorderColor = Color(0x33FFFFFF)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OutlinedTextField(
                            value = tempPrompt,
                            onValueChange = { tempPrompt = it },
                            label = { Text("Sony A1 AI Prompt", color = Color.Gray) },
                            minLines = 3,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = GlassColors.Gold,
                                unfocusedBorderColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            apiKey = tempKey.trim()
                            modelName = tempModel.trim().ifEmpty { CameraPrefs.DEFAULT_MODEL }
                            promptText = tempPrompt.trim().ifEmpty { CameraPrefs.DEFAULT_PROMPT }
                            autoAiEnabled = tempAuto
                            useFastGrade = tempFast
                            autoAiPopup = tempAutoPopup
                            watermarkEnabled = tempWatermark
                            prefs.edit()
                                .putString(CameraPrefs.KEY_API, apiKey)
                                .putString(CameraPrefs.KEY_MODEL, modelName)
                                .putString(CameraPrefs.KEY_PROMPT, promptText)
                                .putBoolean(CameraPrefs.KEY_AUTO_AI, autoAiEnabled)
                                .putBoolean(CameraPrefs.KEY_USE_FAST_GRADE, useFastGrade)
                                .putBoolean(CameraPrefs.KEY_AUTO_AI_POPUP, autoAiPopup)
                                .putBoolean(CameraPrefs.KEY_WATERMARK, watermarkEnabled)
                                .apply()
                            showSettingsDialog = false
                            Toast.makeText(context, "Settings Saved!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlassColors.Gold, contentColor = Color.Black)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSettingsDialog = false }) {
                        Text("Cancel", color = Color.White)
                    }
                }
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    goldTitle: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                color = if (goldTitle) GlassColors.Gold else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(subtitle, color = Color.Gray, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GlassColors.Gold)
        )
    }
}

@Composable
private fun GlassControlTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(84.dp).jellyBounceClick(scaleDown = 0.84f) { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .liquidGlass(CircleShape, highlightGold = active)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) GlassColors.Gold else Color.White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (active) GlassColors.Gold else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

private fun saveOriginalToGallery(context: Context, sourceFile: File): Uri? {
    val name = "CAM_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SmoothCam")
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    resolver.openOutputStream(uri)?.use { out ->
        sourceFile.inputStream().use { input -> input.copyTo(out) }
    }
    return uri
}

private fun decodeTinyThumb(path: String): Bitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inSampleSize = 10 }
        val bmp = BitmapFactory.decodeFile(path, opts) ?: return null
        val exif = ExifInterface(path)
        val rot = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rot == 0f) bmp else {
            val m = Matrix().apply { postRotate(rot) }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true).also { bmp.recycle() }
        }
    } catch (_: Exception) {
        null
    }
}

private fun launchDirectAiApp(
    context: Context,
    uri: Uri,
    prompt: String,
    packageName: String,
    appName: String
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Sony A1 Prompt", prompt))

    val directIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, prompt)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        setPackage(packageName)
    }

    try {
        context.startActivity(directIntent)
        Toast.makeText(context, "Prompt copy zala! $appName madhe Paste kar.", Toast.LENGTH_LONG).show()
    } catch (_: Exception) {
        Toast.makeText(context, "$appName app phone madhe sapadla nahi.", Toast.LENGTH_SHORT).show()
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, prompt)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(fallback, "Open photo in $appName"))
    }
}
