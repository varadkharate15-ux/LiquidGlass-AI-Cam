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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.material.icons.filled.LocalFlorist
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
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

private fun modeSlotWidthDp(mode: String): Float = when (mode) {
    "TIME-LAPSE" -> 102f
    "SLO-MO" -> 76f
    "CINEMATIC" -> 96f
    "VIDEO" -> 64f
    "PHOTO" -> 68f
    "PORTRAIT" -> 86f
    "XPAN" -> 60f
    "NIGHT" -> 64f
    "PRO" -> 52f
    else -> 74f
}

private fun computeModeCentersDp(modes: List<String>, gapDp: Float = 10f): FloatArray {
    val centers = FloatArray(modes.size)
    for (i in 1 until modes.size) {
        val prevHalf = modeSlotWidthDp(modes[i - 1]) / 2f
        val currHalf = modeSlotWidthDp(modes[i]) / 2f
        centers[i] = centers[i - 1] + prevHalf + gapDp + currHalf
    }
    return centers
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

    // All 9 Modes matching reference video + Expanding Magnifying Wheel State
    val modes = remember {
        listOf("TIME-LAPSE", "SLO-MO", "CINEMATIC", "VIDEO", "PHOTO", "PORTRAIT", "XPAN", "NIGHT", "PRO")
    }
    val modeCentersDp = remember(modes) { computeModeCentersDp(modes) }
    var selectedMode by remember { mutableStateOf("PHOTO") }
    val modeWheelAnim = remember { Animatable(4f) } // Index 4 = PHOTO
    var isWheelExpanded by remember { mutableStateOf(false) }

    val wheelExpandProgress by animateFloatAsState(
        targetValue = if (isWheelExpanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "wheelExpand"
    )

    val liveNearestMode = modes[modeWheelAnim.value.roundToInt().coerceIn(0, modes.lastIndex)]
    val isVideoMode = selectedMode == "TIME-LAPSE" || selectedMode == "SLO-MO" || selectedMode == "CINEMATIC" || selectedMode == "VIDEO"
    val isLiveVideoLook = liveNearestMode == "TIME-LAPSE" || liveNearestMode == "SLO-MO" || liveNearestMode == "CINEMATIC" || liveNearestMode == "VIDEO"

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var isSceneDark by remember { mutableStateOf(false) }
    var macroEnabled by remember { mutableStateOf(false) }

    var guideMode by remember { mutableIntStateOf(0) }
    var selectedAspect by remember { mutableStateOf("FULL") }
    var timerSeconds by remember { mutableIntStateOf(0) }
    var activeCountdown by remember { mutableIntStateOf(0) }
    var selectedLut by remember { mutableStateOf(CameraLut.SONY_A1) }

    // Mode-specific states
    var xpanColorMode by remember { mutableStateOf("B&W") }
    var xpanFocalLength by remember { mutableStateOf("45mm") }
    var sloMoFps by remember { mutableIntStateOf(120) }
    var bokehAperture by remember { mutableFloatStateOf(1.4f) }

    // PRO Manual states
    var selectedProTab by remember { mutableStateOf("ISO") }
    var proIso by remember { mutableIntStateOf(0) }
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
    var proManualFocus by remember { mutableFloatStateOf(-1f) }

    // Recording states
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }

    // Auto-Flash & Center Yellow Capture Ring States
    var isCapturing by remember { mutableStateOf(false) }
    var showCaptureRing by remember { mutableStateOf(false) }
    var frontScreenFlash by remember { mutableStateOf(false) }
    val captureRingSweep = remember { Animatable(0f) }
    val captureRingSpin = remember { Animatable(0f) }
    var captureSpinJob by remember { mutableStateOf<Job?>(null) }

    // Overlays & Trays
    var showBokehSlider by remember { mutableStateOf(false) }
    var showLutTray by remember { mutableStateOf(false) }
    var isLensDialActive by remember { mutableStateOf(false) }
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

    // Hardware Zoom Range + Smooth Spring Zoom
    var hwMinZoom by remember { mutableFloatStateOf(1f) }
    var hwMaxZoom by remember { mutableFloatStateOf(5f) }
    var targetZoom by remember { mutableFloatStateOf(1f) }
    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "zoomSpring"
    )

    // Frozen Snapshot Blurred Transition (Zero Black Screen Flash)
    var frozenSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    var showFrozenOverlay by remember { mutableStateOf(false) }
    val flipOverlayY = remember { Animatable(0f) }

    var flipIconSpin by remember { mutableFloatStateOf(0f) }
    val animatedFlipSpin by animateFloatAsState(
        targetValue = flipIconSpin,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessLow),
        label = "flipIconSpin"
    )

    val anyModalOpen = showGlassMenu || showDirectAiSheet || showSettingsDialog
    val willAutoFlash = !isVideoMode && (
        flashMode == ImageCapture.FLASH_MODE_ON ||
            (flashMode == ImageCapture.FLASH_MODE_AUTO && isSceneDark)
        )

    val modalBlur by animateFloatAsState(
        targetValue = if (anyModalOpen) 26f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "modalGpuBlur"
    )
    val previewScale by animateFloatAsState(
        targetValue = when {
            showFrozenOverlay -> 0.96f
            anyModalOpen -> 0.97f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
        label = "previewScale"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (focusPulse) 1.32f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "focusBounce"
    )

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

    // LIVE DARK / BLACK SCENE DETECTOR
    LaunchedEffect(isVideoMode, isCapturing, anyModalOpen, showFrozenOverlay, lensFacing) {
        if (isVideoMode || isCapturing || anyModalOpen || showFrozenOverlay) return@LaunchedEffect
        delay(350)
        while (isActive) {
            val snap = try { previewView.bitmap } catch (_: Exception) { null }
            if (snap != null) {
                val avgLuma = withContext(Dispatchers.Default) {
                    try {
                        sampleAverageLuma(snap)
                    } finally {
                        snap.recycle()
                    }
                }
                if (avgLuma < 44f) {
                    isSceneDark = true
                } else if (avgLuma > 62f) {
                    isSceneDark = false
                }
            }
            delay(450)
        }
    }

    LaunchedEffect(imageCapture, flashMode, isSceneDark) {
        val cap = imageCapture ?: return@LaunchedEffect
        cap.flashMode = when {
            flashMode == ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_ON
            flashMode == ImageCapture.FLASH_MODE_AUTO && isSceneDark -> ImageCapture.FLASH_MODE_ON
            flashMode == ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_AUTO
            else -> ImageCapture.FLASH_MODE_OFF
        }
    }

    fun triggerIosFrozenTransition(is3DFlip: Boolean = false) {
        val snap = try { previewView.bitmap } catch (_: Exception) { null }
        if (snap != null) {
            frozenSnapshot = snap
            showFrozenOverlay = true
        }
        scope.launch {
            flipOverlayY.snapTo(0f)
            if (is3DFlip) {
                flipOverlayY.animateTo(
                    targetValue = 180f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
                )
            }
        }
    }

    fun switchMode(newMode: String) {
        val targetIdx = modes.indexOf(newMode).coerceAtLeast(0)
        scope.launch {
            modeWheelAnim.animateTo(
                targetValue = targetIdx.toFloat(),
                animationSpec = spring(dampingRatio = 0.54f, stiffness = Spring.StiffnessMedium)
            )
        }
        if (newMode == selectedMode) return
        if (isRecording || isCapturing) {
            Toast.makeText(context, "Capture complete hou de!", Toast.LENGTH_SHORT).show()
            return
        }
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        triggerIosFrozenTransition(is3DFlip = false)
        selectedMode = newMode
        if (newMode != "PORTRAIT" && newMode != "CINEMATIC") showBokehSlider = false
        if (newMode == "XPAN") {
            targetZoom = when (xpanFocalLength) {
                "30mm" -> 1.0f
                "45mm" -> 1.5f
                else -> 3.0f
            }.coerceIn(hwMinZoom, hwMaxZoom)
        }
    }

    LaunchedEffect(showFrozenOverlay, selectedMode, lensFacing) {
        if (showFrozenOverlay) {
            delay(420)
            showFrozenOverlay = false
            delay(280)
            frozenSnapshot = null
        }
    }

    LaunchedEffect(isLensDialActive, targetZoom) {
        if (isLensDialActive) {
            delay(1700)
            isLensDialActive = false
        }
    }

    LaunchedEffect(isRecording, isPaused) {
        while (isRecording) {
            delay(1000)
            if (!isPaused) recordingSeconds++
        }
    }

    LaunchedEffect(animatedZoom, camera) {
        val cam = camera ?: return@LaunchedEffect
        cam.cameraControl.setZoomRatio(animatedZoom.coerceIn(hwMinZoom, hwMaxZoom))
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

    // Bind CameraX cleanly
    LaunchedEffect(lensFacing, isVideoMode) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                cameraProvider.unbindAll()
                val boundCam = if (isVideoMode) {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.FHD))
                        .build()
                    val vCap = VideoCapture.withOutput(recorder)
                    videoCapture = vCap
                    imageCapture = null
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, vCap)
                } else {
                    val iCap = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setFlashMode(flashMode)
                        .build()
                    imageCapture = iCap
                    videoCapture = null
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, iCap)
                }
                camera = boundCam
                val zState = boundCam.cameraInfo.zoomState.value
                hwMinZoom = zState?.minZoomRatio ?: 1f
                hwMaxZoom = (zState?.maxZoomRatio ?: 5f).coerceAtMost(10f)
                targetZoom = 1f.coerceIn(hwMinZoom, hwMaxZoom)
            } catch (e: Exception) {
                Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Apply Camera2 Interop for PRO, NIGHT, SLO-MO, MACRO
    LaunchedEffect(camera, selectedMode, macroEnabled, proIso, proShutterIndex, proWbIndex, proManualFocus, sloMoFps) {
        val cam = camera ?: return@LaunchedEffect
        val c2Control = Camera2CameraControl.from(cam.cameraControl)
        try {
            when {
                selectedMode == "PRO" -> {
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
                selectedMode == "SLO-MO" -> {
                    val c2Info = Camera2CameraInfo.from(cam.cameraInfo)
                    val ranges = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    val bestRange = ranges?.maxByOrNull { it.upper } ?: Range(30, 30)
                    val opts = CaptureRequestOptions.Builder()
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, bestRange)
                        .build()
                    c2Control.setCaptureRequestOptions(opts)
                }
                selectedMode == "NIGHT" -> {
                    c2Control.clearCaptureRequestOptions()
                    val expState = cam.cameraInfo.exposureState
                    if (expState.isExposureCompensationSupported) {
                        val boost = (expState.exposureCompensationRange.upper * 0.35f).roundToInt()
                        cam.cameraControl.setExposureCompensationIndex(boost)
                    }
                }
                macroEnabled && !isVideoMode -> {
                    val opts = CaptureRequestOptions.Builder()
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_MACRO)
                        .build()
                    c2Control.setCaptureRequestOptions(opts)
                }
                else -> {
                    c2Control.clearCaptureRequestOptions()
                }
            }
        } catch (_: Exception) {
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

        val prefix = when (selectedMode) {
            "SLO-MO" -> "SLOMO_${sloMoFps}FPS_"
            "TIME-LAPSE" -> "TIMELAPSE_"
            "CINEMATIC" -> "CINEMATIC_"
            else -> "VID_"
        }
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

    fun finishCaptureUi(wasRingShown: Boolean) {
        try {
            camera?.cameraControl?.enableTorch(false)
        } catch (_: Exception) {
        }
        frontScreenFlash = false
        captureSpinJob?.cancel()
        captureSpinJob = null

        scope.launch {
            if (wasRingShown) {
                captureRingSweep.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 240, easing = LinearEasing)
                )
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                delay(220)
                showCaptureRing = false
                captureRingSweep.snapTo(0f)
            }
            isCapturing = false
        }
    }

    fun executePhotoCapture() {
        val capture = imageCapture ?: return
        if (isCapturing) return

        isCapturing = true
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

        val useFlashAssist = willAutoFlash || selectedMode == "NIGHT"
        val isBackCam = lensFacing == CameraSelector.LENS_FACING_BACK
        val showRingForShot = useFlashAssist || selectedMode == "PORTRAIT"

        scope.launch {
            if (showRingForShot) {
                showCaptureRing = true
                captureRingSweep.snapTo(78f)
                captureRingSpin.snapTo(-90f)
                captureSpinJob?.cancel()
                captureSpinJob = scope.launch {
                    while (isActive) {
                        captureRingSpin.animateTo(
                            targetValue = captureRingSpin.value + 360f,
                            animationSpec = tween(durationMillis = 950, easing = LinearEasing)
                        )
                    }
                }
            }

            if (useFlashAssist) {
                if (isBackCam) {
                    capture.flashMode = ImageCapture.FLASH_MODE_ON
                    try {
                        camera?.cameraControl?.enableTorch(true)
                    } catch (_: Exception) {
                    }
                    delay(900)
                } else {
                    frontScreenFlash = true
                    delay(450)
                }
            } else {
                capture.flashMode = ImageCapture.FLASH_MODE_OFF
                shutterFlash = true
            }

            val cacheFile = File(context.cacheDir, "raw_${System.currentTimeMillis()}.jpg")
            val outputOptions = ImageCapture.OutputFileOptions.Builder(cacheFile).build()

            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        finishCaptureUi(showRingForShot)

                        val savedUri = saveOriginalToGallery(context, cacheFile)
                        if (savedUri != null) lastSavedUri = savedUri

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
                        finishCaptureUi(showRingForShot)
                        Toast.makeText(context, "Capture failed: ${exc.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    fun triggerShutter() {
        if (isVideoMode) {
            toggleVideoRecording()
            return
        }
        if (activeCountdown > 0 || isCapturing) return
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
        // LIVE VIEWFINDER (Tap = Focus, Swipe = Expand Full-Width Mode Wheel, Pinch = Lens Zoom)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = previewScale
                    scaleY = previewScale
                }
                .pointerInput(anyModalOpen, isRecording, isCapturing, hwMinZoom, hwMaxZoom) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (anyModalOpen || isCapturing) return@awaitEachGesture
                        val startPos = down.position
                        var totalDx = 0f
                        var totalDy = 0f
                        var isPinching = false
                        var isSwipingMode = false

                        try {
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    if (abs(zoomChange - 1f) > 0.005f) {
                                        isPinching = true
                                        isLensDialActive = true
                                        val prevStop = targetZoom.roundToInt()
                                        val nextZ = (targetZoom * zoomChange).coerceIn(hwMinZoom, hwMaxZoom)
                                        targetZoom = nextZ
                                        if (nextZ.roundToInt() != prevStop) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                } else if (pressedCount == 1 && !isPinching) {
                                    val change = event.changes.first()
                                    val delta = change.position - change.previousPosition
                                    totalDx += delta.x
                                    totalDy += delta.y
                                    if (!isSwipingMode && abs(totalDx) > 28f && abs(totalDx) > abs(totalDy) * 1.25f && !isRecording) {
                                        isSwipingMode = true
                                        isWheelExpanded = true
                                    }
                                    if (isSwipingMode) {
                                        change.consume()
                                        val prevSnap = modeWheelAnim.value.roundToInt()
                                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                        val nextPos = (modeWheelAnim.value - (delta.x / (widthPx * 0.34f)))
                                            .coerceIn(0f, modes.lastIndex.toFloat())
                                        scope.launch { modeWheelAnim.snapTo(nextPos) }
                                        if (nextPos.roundToInt() != prevSnap) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            if (isSwipingMode) isWheelExpanded = false
                        }

                        if (isSwipingMode) {
                            val snappedIdx = modeWheelAnim.value.roundToInt().coerceIn(0, modes.lastIndex)
                            switchMode(modes[snappedIdx])
                        } else if (!isPinching && abs(totalDx) < 22f && abs(totalDy) < 22f) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            focusOffset = startPos
                            focusPulse = true
                            val point = previewView.meteringPointFactory.createPoint(startPos.x, startPos.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            ).setAutoCancelDuration(4, TimeUnit.SECONDS).build()
                            camera?.cameraControl?.startFocusAndMetering(action)
                        }
                    }
                }
        ) {
            AndroidView(
                factory = { previewView },
                update = { pView ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val blurEffect = if (modalBlur > 0.8f) {
                            android.graphics.RenderEffect.createBlurEffect(
                                modalBlur, modalBlur, android.graphics.Shader.TileMode.CLAMP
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

        // Front Camera Bright Screen-Flash Overlay
        AnimatedVisibility(
            visible = frontScreenFlash,
            enter = fadeIn(tween(80)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFF8EB)))
        }

        // Frozen Blurred Snapshot Overlay (Zero black-screen flash)
        AnimatedVisibility(
            visible = showFrozenOverlay && frozenSnapshot != null,
            enter = fadeIn(tween(90)),
            exit = fadeOut(tween(260)),
            modifier = Modifier.fillMaxSize()
        ) {
            frozenSnapshot?.let { snap ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationY = flipOverlayY.value
                            cameraDistance = 14f * density
                        }
                ) {
                    Image(
                        bitmap = snap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(26.dp)
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
                }
            }
        }

        if (modalBlur > 0.5f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (modalBlur / 26f) * 0.30f))
            )
        }

        // XPAN 65:24 LETTERBOX FRAME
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

        // Guides Overlay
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

        AnimatedVisibility(
            visible = shutterFlash,
            enter = fadeIn(tween(40)),
            exit = fadeOut(tween(130)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)))
        }

        // CENTER CIRCULAR YELLOW CAPTURE / FLASH PROGRESS RING
        AnimatedVisibility(
            visible = showCaptureRing,
            enter = fadeIn(tween(120)) + scaleIn(spring(dampingRatio = 0.55f), initialScale = 0.75f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.82f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xB8181A20))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            ) {
                Canvas(modifier = Modifier.size(54.dp)) {
                    val strokePx = 4.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = Color.White.copy(alpha = 0.18f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )
                    drawArc(
                        color = GlassColors.Gold,
                        startAngle = captureRingSpin.value,
                        sweepAngle = captureRingSweep.value,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Big Animated Timer Countdown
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
                    Text(text = "$sec", color = GlassColors.Gold, fontSize = 54.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Spring Tap-to-Focus Box + Vertical Sun Slider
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
                    if (selectedMode == "PORTRAIT" || selectedMode == "CINEMATIC") {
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

        // TOP LIQUID GLASS BAR + CONTEXTUAL BADGES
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
                                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                else -> ImageCapture.FLASH_MODE_AUTO
                            }
                        }
                        .then(if (willAutoFlash) Modifier.liquidGlass(CircleShape, highlightGold = true) else Modifier)
                ) {
                    Icon(
                        imageVector = when {
                            flashMode == ImageCapture.FLASH_MODE_ON -> Icons.Default.FlashOn
                            flashMode == ImageCapture.FLASH_MODE_AUTO && isSceneDark -> Icons.Default.FlashOn
                            flashMode == ImageCapture.FLASH_MODE_AUTO -> Icons.Default.FlashAuto
                            else -> Icons.Default.FlashOff
                        },
                        contentDescription = "Flash",
                        tint = when {
                            willAutoFlash -> GlassColors.Gold
                            flashMode == ImageCapture.FLASH_MODE_AUTO -> Color.White.copy(alpha = 0.9f)
                            else -> Color.White.copy(alpha = 0.55f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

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

            // Auto-Flash Active Indicator Pill
            AnimatedVisibility(
                visible = flashMode == ImageCapture.FLASH_MODE_AUTO && isSceneDark && !isVideoMode && !isRecording && focusOffset == null,
                enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.85f),
                exit = fadeOut(tween(150))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .liquidGlass(RoundedCornerShape(16.dp), highlightGold = true)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.FlashOn, contentDescription = null, tint = GlassColors.Gold, modifier = Modifier.size(13.dp))
                    Text("AUTO FLASH ON", color = GlassColors.Gold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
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

            AnimatedVisibility(
                visible = (selectedMode == "PORTRAIT" || selectedMode == "CINEMATIC") && focusOffset == null && !isRecording && !(flashMode == ImageCapture.FLASH_MODE_AUTO && isSceneDark),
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
                    val badgeLabel = if (selectedMode == "CINEMATIC") "Cinematic" else "Portrait Bokeh"
                    Text(
                        text = "$badgeLabel • ${String.format(Locale.US, "f/%.1f", bokehAperture)}",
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

            AnimatedVisibility(
                visible = selectedMode == "TIME-LAPSE" && focusOffset == null && !isRecording,
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.85f),
                exit = fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .liquidGlass(RoundedCornerShape(18.dp), highlightGold = true)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text("TIME-LAPSE • AUTO INTERVAL", color = GlassColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
            // LIVE LUT TRAY
            AnimatedVisibility(
                visible = showLutTray && selectedMode != "XPAN",
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.56f)),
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

            // PRO MANUAL DECK
            AnimatedVisibility(
                visible = selectedMode == "PRO",
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.56f)),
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
                visible = (selectedMode == "PORTRAIT" || selectedMode == "CINEMATIC") && showBokehSlider,
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.56f)),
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
                enter = fadeIn() + expandVertically(spring(dampingRatio = 0.56f)),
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

            // iOS SLIDING TICKED LENS ZOOM DIAL
            AnimatedVisibility(
                visible = isLensDialActive,
                enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.52f), initialScale = 0.86f) + expandVertically(),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.9f) + shrinkVertically()
            ) {
                IosZoomLensDial(
                    currentZoom = animatedZoom,
                    minZoom = hwMinZoom,
                    maxZoom = hwMaxZoom
                )
            }

            // MACRO BUTTON + SLIDABLE SPRING-BOUNCE LENS ZOOM PILL ROW
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                // Circular Macro Tulip Button on the Left (matching Video 1 & 2)
                AnimatedVisibility(
                    visible = !isVideoMode && selectedMode != "XPAN",
                    enter = fadeIn() + scaleIn(spring(dampingRatio = 0.52f)),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .jellyBounceClick {
                                macroEnabled = !macroEnabled
                                if (macroEnabled && targetZoom < 1.5f) {
                                    targetZoom = 1.5f.coerceIn(hwMinZoom, hwMaxZoom)
                                } else if (!macroEnabled && abs(targetZoom - 1.5f) < 0.2f) {
                                    targetZoom = 1f.coerceIn(hwMinZoom, hwMaxZoom)
                                }
                            }
                            .liquidGlass(CircleShape, highlightGold = macroEnabled)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFlorist,
                            contentDescription = "Macro",
                            tint = if (macroEnabled) GlassColors.Gold else GlassColors.Gold.copy(alpha = 0.72f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                val zoomStops = remember(hwMinZoom, hwMaxZoom) {
                    buildList {
                        if (hwMinZoom <= 0.75f) add(hwMinZoom)
                        add(1f)
                        add(2f)
                        add(3f)
                        add(5f)
                    }
                }
                val activeZoomIndex = zoomStops.indices.minByOrNull { abs(targetZoom - zoomStops[it]) } ?: 0
                val zoomOrbOffset by animateDpAsState(
                    targetValue = 42.dp * activeZoomIndex,
                    animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
                    label = "zoomOrbSlide"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .pointerInput(hwMinZoom, hwMaxZoom) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isLensDialActive = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val span = (hwMaxZoom - hwMinZoom).coerceAtLeast(1f)
                                val prevWhole = targetZoom.roundToInt()
                                val nextZ = (targetZoom + (dragAmount / 240f) * span).coerceIn(hwMinZoom, hwMaxZoom)
                                targetZoom = nextZ
                                if (nextZ.roundToInt() != prevWhole) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                        }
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
                            val label = if (z < 1f) String.format(Locale.US, "%.1f", z) else "${z.toInt()}"
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .jellyBounceClick(scaleDown = 0.80f) {
                                        if (isSelected) {
                                            isLensDialActive = !isLensDialActive
                                        } else {
                                            targetZoom = z.coerceIn(hwMinZoom, hwMaxZoom)
                                            isLensDialActive = true
                                        }
                                    }
                            ) {
                                Text(
                                    text = if (isSelected) "${label}x" else label,
                                    color = if (isSelected) GlassColors.Gold else Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // SLO-MO FPS Pill
            AnimatedVisibility(
                visible = selectedMode == "SLO-MO",
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.54f), initialScale = 0.88f) + expandVertically(),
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

            // XPAN Filter & Focal Bar
            AnimatedVisibility(
                visible = selectedMode == "XPAN",
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.54f), initialScale = 0.88f) + expandVertically(),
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
                                    targetZoom = zoomVal.coerceIn(hwMinZoom, hwMaxZoom)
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

            // SHUTTER ROW
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    // Circular (f) Bokeh Button in PORTRAIT & CINEMATIC (matching Video 1, 2, 3)
                    AnimatedVisibility(
                        visible = liveNearestMode == "PORTRAIT" || liveNearestMode == "CINEMATIC",
                        enter = fadeIn() + scaleIn(spring(dampingRatio = 0.50f)),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .jellyBounceClick { showBokehSlider = !showBokehSlider }
                                .liquidGlass(CircleShape, highlightGold = true)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .border(1.4.dp, GlassColors.Gold, CircleShape)
                            ) {
                                Text(
                                    text = "f",
                                    color = GlassColors.Gold,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic
                                )
                            }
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

                // MORPHING SPRING SHUTTER (Live Red/White morph while sliding wheel + Grey while capturing)
                val innerSize by animateDpAsState(
                    targetValue = when {
                        isRecording -> 34.dp
                        isCapturing -> 56.dp
                        else -> 62.dp
                    },
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
                    label = "shutterInnerSize"
                )
                val innerRadius by animateDpAsState(
                    targetValue = if (isRecording) 10.dp else 31.dp,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                    label = "shutterInnerCorner"
                )
                val shutterColor by animateColorAsState(
                    targetValue = when {
                        isLiveVideoLook -> GlassColors.RecordRed
                        isCapturing -> Color(0xFFAFAFB6)
                        else -> Color.White
                    },
                    animationSpec = tween(180),
                    label = "shutterColor"
                )
                val ringBorderColor by animateColorAsState(
                    targetValue = if (isCapturing) Color(0x88FFFFFF) else Color.White,
                    animationSpec = tween(160),
                    label = "shutterBorder"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(78.dp)
                        .jellyBounceClick(scaleDown = 0.84f) { triggerShutter() }
                        .clip(CircleShape)
                        .border(4.dp, ringBorderColor, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .size(innerSize)
                            .clip(RoundedCornerShape(innerRadius))
                            .background(shutterColor)
                    )
                }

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

            // BOTTOM ROW: Auto-Hiding Gallery & Flip + EXPANDING FULL-WIDTH LIQUID GLASS MAGNIFYING MODE WHEEL!
            val sideAlpha = (1f - wheelExpandProgress * 1.45f).coerceIn(0f, 1f)
            val sideScale = 1f - 0.38f * wheelExpandProgress

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                // Gallery Circle (smoothly shrinks & fades out while sliding modes!)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 14.dp)
                        .size(48.dp)
                        .graphicsLayer {
                            alpha = sideAlpha
                            scaleX = sideScale
                            scaleY = sideScale
                            translationX = -22.dp.toPx() * wheelExpandProgress
                        }
                        .then(
                            if (wheelExpandProgress < 0.25f) {
                                Modifier.jellyBounceClick {
                                    val intent = Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                                    context.startActivity(intent)
                                }
                            } else Modifier
                        )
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

                // Flip Camera Circle (smoothly shrinks & fades out while sliding modes!)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 14.dp)
                        .size(48.dp)
                        .graphicsLayer {
                            alpha = sideAlpha
                            scaleX = sideScale
                            scaleY = sideScale
                            translationX = 22.dp.toPx() * wheelExpandProgress
                        }
                        .then(
                            if (wheelExpandProgress < 0.25f) {
                                Modifier.jellyBounceClick {
                                    if (isRecording || isCapturing) return@jellyBounceClick
                                    triggerIosFrozenTransition(is3DFlip = true)
                                    flipIconSpin += 180f
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                        CameraSelector.LENS_FACING_FRONT
                                    } else {
                                        CameraSelector.LENS_FACING_BACK
                                    }
                                }
                            } else Modifier
                        )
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

                // EXACT VIDEO 3 EXPANDING LIQUID GLASS MAGNIFYING MODE WHEEL
                IosExpandingLiquidModeWheel(
                    modes = modes,
                    modeCentersDp = modeCentersDp,
                    wheelProgress = modeWheelAnim.value,
                    expandProgress = wheelExpandProgress,
                    modifier = Modifier.fillMaxWidth(),
                    onPressChanged = { pressed ->
                        if (!isRecording && !isCapturing) {
                            isWheelExpanded = pressed
                        }
                    },
                    onDragPx = { dxPx ->
                        if (!isRecording && !isCapturing) {
                            val cur = modeWheelAnim.value
                            val lo = cur.toInt().coerceIn(0, modes.lastIndex)
                            val hi = (lo + 1).coerceIn(0, modes.lastIndex)
                            val spanDp = if (hi > lo) (modeCentersDp[hi] - modeCentersDp[lo]) else 72f
                            val deltaIdx = -(dxPx / density) / spanDp.coerceAtLeast(56f)
                            val next = (cur + deltaIdx).coerceIn(0f, modes.lastIndex.toFloat())
                            val prevSnap = cur.roundToInt()
                            scope.launch { modeWheelAnim.snapTo(next) }
                            if (next.roundToInt() != prevSnap) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    },
                    onDragFinished = {
                        val snapped = modeWheelAnim.value.roundToInt().coerceIn(0, modes.lastIndex)
                        switchMode(modes[snapped])
                    },
                    onTapOffsetDp = { tapOffsetDp ->
                        if (!isRecording && !isCapturing) {
                            val cur = modeWheelAnim.value
                            val lo = cur.toInt().coerceIn(0, modes.lastIndex)
                            val hi = (lo + 1).coerceIn(0, modes.lastIndex)
                            val frac = (cur - lo).coerceIn(0f, 1f)
                            val curCenterDp = modeCentersDp[lo] + (modeCentersDp[hi] - modeCentersDp[lo]) * frac
                            val targetCenterDp = curCenterDp + tapOffsetDp
                            val tappedIdx = modeCentersDp.indices.minByOrNull { abs(modeCentersDp[it] - targetCenterDp) } ?: lo
                            switchMode(modes[tappedIdx])
                        }
                    }
                )
            }
        }

        // DIRECT IN-APP LIQUID GLASS AI PICKER (Gemini | ChatGPT)
        AnimatedVisibility(
            visible = showDirectAiSheet && lastSavedUri != null,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.54f),
                initialOffsetY = { it / 2 }
            ) + scaleIn(spring(dampingRatio = 0.54f), initialScale = 0.86f),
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
                        Text("DIRECT 4K AI STUDIO", color = GlassColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(28.dp).jellyBounceClick { showDirectAiSheet = false }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Prompt auto-copy hoil — direct New Chat open kara:", color = Color.White.copy(alpha = 0.78f), fontSize = 11.5.sp)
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

        // 9-DOTS LIQUID GLASS CONTROL CENTER
        AnimatedVisibility(
            visible = showGlassMenu,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.54f),
                initialOffsetY = { it / 3 }
            ) + scaleIn(spring(dampingRatio = 0.54f), initialScale = 0.86f),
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
                        GlassControlTile(
                            when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> Icons.Default.FlashOn
                                ImageCapture.FLASH_MODE_AUTO -> Icons.Default.FlashAuto
                                else -> Icons.Default.FlashOff
                            },
                            when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> "FLASH ON"
                                ImageCapture.FLASH_MODE_AUTO -> "AUTO FLASH"
                                else -> "FLASH OFF"
                            },
                            flashMode != ImageCapture.FLASH_MODE_OFF
                        ) {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                else -> ImageCapture.FLASH_MODE_AUTO
                            }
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
                    Text("LiquidGlass Ultimate v2.3", color = GlassColors.Gold, fontWeight = FontWeight.Bold)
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

// EXACT VIDEO 3 EXPANDING FULL-WIDTH LIQUID GLASS MAGNIFYING MODE WHEEL
@Composable
private fun IosExpandingLiquidModeWheel(
    modes: List<String>,
    modeCentersDp: FloatArray,
    wheelProgress: Float,
    expandProgress: Float,
    modifier: Modifier = Modifier,
    onPressChanged: (Boolean) -> Unit,
    onDragPx: (Float) -> Unit,
    onDragFinished: () -> Unit,
    onTapOffsetDp: (Float) -> Unit
) {
    val lo = wheelProgress.toInt().coerceIn(0, modes.lastIndex)
    val hi = (lo + 1).coerceIn(0, modes.lastIndex)
    val frac = (wheelProgress - lo).coerceIn(0f, 1f)

    val currentCenterDp = modeCentersDp[lo] + (modeCentersDp[hi] - modeCentersDp[lo]) * frac
    val baseWordWidthDp = modeSlotWidthDp(modes[lo]) + (modeSlotWidthDp(modes[hi]) - modeSlotWidthDp(modes[lo])) * frac

    // Magnifying glass capsule dynamically fits current word & inflates while sliding!
    val capsuleWidthDp = (baseWordWidthDp + 18f + 16f * expandProgress).dp
    val capsuleHeightDp = lerp(38.dp, 48.dp, expandProgress)
    val outerHorizontalPad = lerp(72.dp, 0.dp, expandProgress)
    val outerShellAlpha = (1f - expandProgress * 1.25f).coerceIn(0f, 1f)

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(54.dp)
            .padding(horizontal = outerHorizontalPad)
            .pointerInput(modes) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    var totalDrag = 0f
                    var isDragging = false
                    onPressChanged(true)
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                val dx = change.position.x - change.previousPosition.x
                                totalDrag += dx
                                if (!isDragging && abs(totalDrag) > 8f) {
                                    isDragging = true
                                }
                                if (isDragging) {
                                    change.consume()
                                    onDragPx(dx)
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        onPressChanged(false)
                    }

                    if (isDragging) {
                        onDragFinished()
                    } else {
                        val centerPx = size.width / 2f
                        val tapOffsetDp = (startX - centerPx) / density
                        onTapOffsetDp(tapOffsetDp)
                    }
                }
            }
    ) {
        val visibleHalfDp = (maxWidth.value / 2f).coerceAtLeast(80f)

        // Outer Compact Dark Glass Pill Shell (dissolves smoothly as wheel expands full-width!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .graphicsLayer { alpha = outerShellAlpha }
                .liquidGlass(RoundedCornerShape(26.dp))
        )

        // LAYER 1: White Mode Strip (Clipped to expanding container)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(lerp(26.dp, 0.dp, expandProgress)))
                .clipToBounds()
        ) {
            modes.forEachIndexed { idx, mode ->
                val dxDp = modeCentersDp[idx] - currentCenterDp
                if (abs(dxDp) <= visibleHalfDp + 60f) {
                    val edgeRatio = (abs(dxDp) / (visibleHalfDp * 0.96f)).coerceIn(0f, 1f)
                    val edgeAlpha = (1f - edgeRatio * edgeRatio * 0.92f).coerceIn(0.08f, 1f)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .wrapContentWidth(unbounded = true)
                            .graphicsLayer {
                                translationX = dxDp.dp.toPx()
                                alpha = edgeAlpha
                            }
                    ) {
                        Text(
                            text = mode,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // LAYER 2: Center Liquid Glass Magnifying Lens Capsule (Clips Gold Text Pixel-for-Pixel!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(capsuleWidthDp)
                .height(capsuleHeightDp)
                .clip(RoundedCornerShape(50))
                .background(
                    color = Color(0xD9111319)
                )
                .liquidGlassCapsule(RoundedCornerShape(50))
                .clipToBounds()
        ) {
            modes.forEachIndexed { idx, mode ->
                val dxDp = modeCentersDp[idx] - currentCenterDp
                if (abs(dxDp) <= (capsuleWidthDp.value / 2f) + 65f) {
                    val lensZoom = 1f + 0.05f * expandProgress
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .wrapContentWidth(unbounded = true)
                            .graphicsLayer {
                                translationX = dxDp.dp.toPx()
                                scaleX = lensZoom
                                scaleY = lensZoom
                            }
                    ) {
                        Text(
                            text = mode,
                            color = GlassColors.Gold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

// Fast 64-point average luminance sampler
private fun sampleAverageLuma(bitmap: Bitmap): Float {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 8 || h < 8) return 128f
    var sum = 0f
    val stepX = w / 8
    val stepY = h / 8
    var count = 0
    for (iy in 0 until 8) {
        val y = (iy * stepY + stepY / 2).coerceIn(0, h - 1)
        for (ix in 0 until 8) {
            val x = (ix * stepX + stepX / 2).coerceIn(0, w - 1)
            val px = bitmap.getPixel(x, y)
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            sum += 0.299f * r + 0.587f * g + 0.114f * b
            count++
        }
    }
    return if (count > 0) sum / count else 128f
}

// iOS Sliding Ruler Lens Zoom Dial
@Composable
private fun IosZoomLensDial(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    modifier: Modifier = Modifier
) {
    val focalMm = (currentZoom * 24f).roundToInt()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(24.dp), highlightGold = true)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(Locale.US, "%.1fx", currentZoom),
                color = GlassColors.Gold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "• ${focalMm}mm",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val pxPerUnit = 74f
            val totalTicks = ((maxZoom - minZoom) * 10).roundToInt().coerceAtLeast(10)
            for (i in 0..totalTicks) {
                val zVal = minZoom + i * 0.1f
                val x = cx + (zVal - currentZoom) * pxPerUnit
                if (x in 4f..(w - 4f)) {
                    val isMajor = i % 10 == 0
                    val isMid = i % 5 == 0
                    val tickH = when {
                        isMajor -> h * 0.85f
                        isMid -> h * 0.55f
                        else -> h * 0.35f
                    }
                    val alpha = (1f - abs(x - cx) / (w * 0.52f)).coerceIn(0.15f, 1f)
                    drawLine(
                        color = if (isMajor) Color.White.copy(alpha = alpha) else Color.White.copy(alpha = alpha * 0.55f),
                        start = Offset(x, h - tickH),
                        end = Offset(x, h),
                        strokeWidth = if (isMajor) 3f else 1.8f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawLine(
                color = GlassColors.Gold,
                start = Offset(cx, 0f),
                end = Offset(cx, h),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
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
