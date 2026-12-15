package com.liquidglass.aicam

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

private val GoldAccent = Color(0xFFFFD60A)
private val XpanOrange = Color(0xFFFF6B00)
private const val KEY_USE_FAST_GRADE = "use_offline_ai"
private const val KEY_AUTO_AI_POPUP = "auto_ai_popup"

// Real iOS Liquid Glass translucent sheen + specular highlight border
private fun Modifier.liquidGlass(
    shape: Shape,
    highlightGold: Boolean = false
): Modifier = this
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = if (highlightGold) {
                listOf(Color(0x55FFD60A), Color(0x331B1C22), Color(0x88101116))
            } else {
                listOf(Color(0x42FFFFFF), Color(0x78181A22), Color(0xA80D0E13))
            }
        ),
        shape = shape
    )
    .border(
        width = 1.1.dp,
        brush = Brush.linearGradient(
            colors = if (highlightGold) {
                listOf(GoldAccent.copy(alpha = 0.9f), GoldAccent.copy(alpha = 0.25f), GoldAccent.copy(alpha = 0.6f))
            } else {
                listOf(Color(0x88FFFFFF), Color(0x18FFFFFF), Color(0x44FFFFFF))
            }
        ),
        shape = shape
    )

// Active sliding Liquid Glass capsule pill
private fun Modifier.liquidGlassPill(shape: Shape): Modifier = this
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x66FFFFFF), Color(0x2AFFFFFF), Color(0x18FFFFFF))
        ),
        shape = shape
    )
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xAAFFFFFF), Color(0x22FFFFFF))
        ),
        shape = shape
    )

// Tactile iOS Spring Bounce click (no flat Android ripple)
private fun Modifier.bounceClick(
    scaleDown: Float = 0.87f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceClick"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }

        setContent {
            LiquidGlassCameraScreen()
        }
    }
}

@Composable
fun LiquidGlassCameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences(GeminiEnhanceWorker.PREFS_NAME, Context.MODE_PRIVATE) }

    var apiKey by remember { mutableStateOf(prefs.getString(GeminiEnhanceWorker.KEY_API, "") ?: "") }
    var modelName by remember { mutableStateOf(prefs.getString(GeminiEnhanceWorker.KEY_MODEL, GeminiEnhanceWorker.DEFAULT_MODEL) ?: GeminiEnhanceWorker.DEFAULT_MODEL) }
    var promptText by remember { mutableStateOf(prefs.getString(GeminiEnhanceWorker.KEY_PROMPT, GeminiEnhanceWorker.DEFAULT_PROMPT) ?: GeminiEnhanceWorker.DEFAULT_PROMPT) }
    var autoAiEnabled by remember { mutableStateOf(prefs.getBoolean(GeminiEnhanceWorker.KEY_AUTO_AI, true)) }
    var useFastGrade by remember { mutableStateOf(prefs.getBoolean(KEY_USE_FAST_GRADE, true)) }
    var autoAiPopup by remember { mutableStateOf(prefs.getBoolean(KEY_AUTO_AI_POPUP, false)) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var showGrid by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("PHOTO") }
    var selectedAspect by remember { mutableStateOf("FULL") }

    var xpanColorMode by remember { mutableStateOf("B&W") }
    var xpanFocalLength by remember { mutableStateOf("45mm") }

    // Smooth spring animations
    var targetZoom by remember { mutableFloatStateOf(1f) }
    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "zoomAnim"
    )
    var modeSwitching by remember { mutableStateOf(false) }
    val animatedBlur by animateFloatAsState(
        targetValue = if (modeSwitching) 38f else 0f,
        animationSpec = tween(durationMillis = if (modeSwitching) 140 else 320),
        label = "modeBlur"
    )
    val previewBounceScale by animateFloatAsState(
        targetValue = if (modeSwitching) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "previewScale"
    )
    var flipRotationTarget by remember { mutableFloatStateOf(0f) }
    val flipRotation by animateFloatAsState(
        targetValue = flipRotationTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "flipSpin"
    )

    var bokehAperture by remember { mutableFloatStateOf(1.4f) }
    var showBokehSlider by remember { mutableStateOf(false) }
    var showZoomSlider by remember { mutableStateOf(false) }
    var showExposureBar by remember { mutableStateOf(false) }
    var exposureFraction by remember { mutableFloatStateOf(0.5f) }
    var showGlassMenu by remember { mutableStateOf(false) }
    var showDirectAiSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var focusOffset by remember { mutableStateOf<Offset?>(null) }
    var focusPulse by remember { mutableStateOf(false) }
    var isDraggingExposure by remember { mutableStateOf(false) }
    var shutterFlash by remember { mutableStateOf(false) }
    var lastSavedUri by remember { mutableStateOf<Uri?>(null) }

    val focusScale by animateFloatAsState(
        targetValue = if (focusPulse) 1.28f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "focusScale"
    )

    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    fun switchMode(newMode: String) {
        if (newMode == selectedMode) return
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

    LaunchedEffect(modeSwitching) {
        if (modeSwitching) {
            delay(240)
            modeSwitching = false
        }
    }

    LaunchedEffect(animatedZoom, camera) {
        val cam = camera ?: return@LaunchedEffect
        val zoomState = cam.cameraInfo.zoomState.value
        val minZ = zoomState?.minZoomRatio ?: 1f
        val maxZ = zoomState?.maxZoomRatio ?: 5f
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

    LaunchedEffect(lensFacing, flashMode) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setFlashMode(flashMode)
                .build()
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                imageCapture = capture
                targetZoom = 1f
            } catch (e: Exception) {
                Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(context))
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

    fun captureAndQueueBackgroundAI() {
        val capture = imageCapture ?: return
        shutterFlash = true

        val cacheFile = File(context.cacheDir, "raw_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(cacheFile).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = saveOriginalToGallery(context, cacheFile)
                    if (savedUri != null) lastSavedUri = savedUri

                    if (selectedMode == "XPAN") {
                        val req = OneTimeWorkRequestBuilder<GeminiEnhanceWorker>()
                            .setInputData(
                                workDataOf(
                                    "image_path" to cacheFile.absolutePath,
                                    "capture_mode" to "XPAN",
                                    "xpan_filter" to xpanColorMode
                                )
                            )
                            .build()
                        WorkManager.getInstance(context).enqueue(req)
                        return
                    }

                    val isAiMode = selectedMode == "PHOTO" || selectedMode == "PORTRAIT"
                    if (isAiMode && autoAiPopup && savedUri != null) {
                        showDirectAiSheet = true
                    }

                    if (autoAiEnabled && isAiMode) {
                        if (!useFastGrade && apiKey.isBlank()) {
                            Toast.makeText(context, "Settings madhe Fast Grade ON kar kinva API key tak.", Toast.LENGTH_SHORT).show()
                            cacheFile.delete()
                        } else {
                            val req = OneTimeWorkRequestBuilder<GeminiEnhanceWorker>()
                                .setInputData(
                                    workDataOf(
                                        "image_path" to cacheFile.absolutePath,
                                        "capture_mode" to selectedMode,
                                        "bokeh_aperture" to bokehAperture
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // LIVE CAMERA PREVIEW WITH SPRING BOUNCE + GPU BLUR + LIVE XPAN B&W
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = previewBounceScale,
                    scaleY = previewBounceScale
                )
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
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
                update = { view ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val blurEffect = if (animatedBlur > 0.8f) {
                            android.graphics.RenderEffect.createBlurEffect(
                                animatedBlur, animatedBlur, android.graphics.Shader.TileMode.CLAMP
                            )
                        } else null

                        val bwEffect = if (selectedMode == "XPAN" && xpanColorMode == "B&W") {
                            val cm = android.graphics.ColorMatrix().apply {
                                setSaturation(0f)
                                postConcat(
                                    android.graphics.ColorMatrix(
                                        floatArrayOf(
                                            1.22f, 0f, 0f, 0f, -20f,
                                            0f, 1.22f, 0f, 0f, -20f,
                                            0f, 0f, 1.22f, 0f, -20f,
                                            0f, 0f, 0f, 1f, 0f
                                        )
                                    )
                                )
                            }
                            android.graphics.RenderEffect.createColorFilterEffect(
                                android.graphics.ColorMatrixColorFilter(cm)
                            )
                        } else null

                        val chained = when {
                            blurEffect != null && bwEffect != null ->
                                android.graphics.RenderEffect.createChainEffect(blurEffect, bwEffect)
                            blurEffect != null -> blurEffect
                            bwEffect != null -> bwEffect
                            else -> null
                        }
                        view.setRenderEffect(chained)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (animatedBlur > 0.5f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (animatedBlur / 38f) * 0.35f))
            )
        }

        // XPAN 65:24 Frame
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
                        val c = Color.White.copy(alpha = 0.9f)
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
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(XpanOrange))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "XPAN · 65:24",
                                color = Color.White.copy(alpha = 0.9f),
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

        // 4:3 Mask
        AnimatedVisibility(
            visible = selectedAspect == "4:3" && selectedMode != "XPAN",
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().height(110.dp).background(Color.Black))
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.fillMaxWidth().height(170.dp).background(Color.Black))
            }
        }

        if (showGrid && selectedMode != "XPAN") {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val lineColor = Color.White.copy(alpha = 0.35f)
                drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.5f)
                drawLine(lineColor, Offset(2 * w / 3f, 0f), Offset(2 * w / 3f, h), strokeWidth = 1.5f)
                drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.5f)
                drawLine(lineColor, Offset(0f, 2 * h / 3f), Offset(w, 2 * h / 3f), strokeWidth = 1.5f)
            }
        }

        AnimatedVisibility(
            visible = shutterFlash,
            enter = fadeIn(tween(45)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
        }

        // Tap-to-Focus Spring Box + Vertical Sun Slider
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
                                .liquidGlass(RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("• AF LOCK", color = GoldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                    }
                    Canvas(modifier = Modifier.size(86.dp)) {
                        val s = size.width
                        val corner = 22f
                        val tick = 7f
                        val stroke = 4f
                        drawLine(GoldAccent, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(0f, 0f), Offset(0f, corner), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(s - corner, 0f), Offset(s, 0f), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(s, 0f), Offset(s, corner), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(0f, s), Offset(corner, s), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(0f, s - corner), Offset(0f, s), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(s - corner, s), Offset(s, s), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(s, s - corner), Offset(s, s), stroke, StrokeCap.Round)
                        drawLine(GoldAccent, Offset(s / 2f, 0f), Offset(s / 2f, tick), 2.5f)
                        drawLine(GoldAccent, Offset(s / 2f, s - tick), Offset(s / 2f, s), 2.5f)
                        drawLine(GoldAccent, Offset(0f, s / 2f), Offset(tick, s / 2f), 2.5f)
                        drawLine(GoldAccent, Offset(s - tick, s / 2f), Offset(s, s / 2f), 2.5f)
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (selectedMode == "PORTRAIT") {
                        Text(String.format(Locale.US, "f/%.1f", bokehAperture), color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                        Box(modifier = Modifier.width(1.5.dp).height(92.dp).background(GoldAccent.copy(alpha = 0.55f)))
                        Icon(
                            imageVector = Icons.Default.WbSunny,
                            contentDescription = "Exposure",
                            tint = GoldAccent,
                            modifier = Modifier
                                .offset { IntOffset(0, ((1f - exposureFraction) * 72.dp.toPx()).roundToInt()) }
                                .size(20.dp)
                        )
                    }
                }
            }
        }

        // TOP LIQUID GLASS BAR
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
                    .liquidGlass(RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val aiActiveHere = autoAiEnabled && (selectedMode == "PHOTO" || selectedMode == "PORTRAIT")
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .bounceClick {
                            autoAiEnabled = !autoAiEnabled
                            prefs.edit().putBoolean(GeminiEnhanceWorker.KEY_AUTO_AI, autoAiEnabled).apply()
                        }
                        .liquidGlass(CircleShape, highlightGold = aiActiveHere)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (autoAiEnabled) "AI" else "AI OFF",
                        color = if (aiActiveHere) GoldAccent else Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .bounceClick {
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
                        tint = if (flashMode == ImageCapture.FLASH_MODE_OFF) Color.White else GoldAccent
                    )
                }

                Box(
                    modifier = Modifier
                        .bounceClick { selectedAspect = if (selectedAspect == "FULL") "4:3" else "FULL" }
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (selectedAspect == "FULL") GoldAccent else Color.White.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = selectedAspect,
                        color = if (selectedAspect == "FULL") GoldAccent else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .bounceClick { showGrid = !showGrid }
                ) {
                    Icon(
                        imageVector = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                        contentDescription = "Grid",
                        tint = if (showGrid) GoldAccent else Color.White
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .bounceClick { showSettingsDialog = true }
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }

            // AE/AF LOCK Badge
            AnimatedVisibility(
                visible = focusOffset != null,
                enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.8f),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.85f)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .liquidGlass(RoundedCornerShape(16.dp), highlightGold = true)
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text("AE/AF LOCK", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
            }

            // Portrait Bokeh Pill
            AnimatedVisibility(
                visible = selectedMode == "PORTRAIT" && focusOffset == null,
                enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.85f),
                exit = fadeOut(tween(150))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .bounceClick { showBokehSlider = !showBokehSlider }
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

            // XPAN Top Pill
            AnimatedVisibility(
                visible = selectedMode == "XPAN" && focusOffset == null,
                enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.85f),
                exit = fadeOut(tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .liquidGlass(RoundedCornerShape(18.dp), highlightGold = true)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "XPAN 65:24 · $xpanFocalLength $xpanColorMode",
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }

        // BOTTOM CONTROLS
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            // Sliders (Bokeh, Exposure, Zoom)
            AnimatedVisibility(
                visible = selectedMode == "PORTRAIT" && showBokehSlider,
                enter = fadeIn() + expandVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.BlurOn, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(String.format(Locale.US, "f/%.1f", bokehAperture), color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = bokehAperture,
                        onValueChange = { bokehAperture = (it * 10).roundToInt() / 10f },
                        valueRange = 1.4f..8.0f,
                        colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = GoldAccent),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showExposureBar,
                enter = fadeIn() + expandVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    Slider(
                        value = exposureFraction,
                        onValueChange = { applyExposure(it) },
                        colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = GoldAccent),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showZoomSlider,
                enter = fadeIn() + expandVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .liquidGlass(RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Text(String.format(Locale.US, "%.1fx", targetZoom), color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = targetZoom,
                        onValueChange = { targetZoom = it },
                        valueRange = 1f..5f,
                        colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = GoldAccent),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            // SLIDING SPRING-BOUNCE ZOOM PILLS (1x 2 3 5)
            val zoomStops = listOf(1f, 2f, 3f, 5f)
            val activeZoomIndex = zoomStops.indices.minByOrNull { abs(targetZoom - zoomStops[it]) } ?: 0
            val zoomOrbOffset by animateDpAsState(
                targetValue = 42.dp * activeZoomIndex,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "zoomOrbSlide"
            )
            Box(
                modifier = Modifier
                    .liquidGlass(RoundedCornerShape(24.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                // Sliding Liquid Glass Orb
                Box(
                    modifier = Modifier
                        .offset(x = zoomOrbOffset)
                        .size(36.dp)
                        .liquidGlassPill(CircleShape)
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
                                .bounceClick(scaleDown = 0.82f) {
                                    if (isSelected) showZoomSlider = !showZoomSlider else targetZoom = z
                                }
                        ) {
                            Text(
                                text = if (isSelected) "${z.toInt()}x" else "${z.toInt()}",
                                color = if (isSelected) GoldAccent else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // XPAN Filter & Focal Length Liquid Glass Bar
            AnimatedVisibility(
                visible = selectedMode == "XPAN",
                enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.88f) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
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
                                .bounceClick(scaleDown = 0.85f) { xpanColorMode = filter }
                                .then(if (active) Modifier.liquidGlassPill(RoundedCornerShape(16.dp)) else Modifier)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = filter,
                                color = if (active) XpanOrange else Color.White.copy(alpha = 0.78f),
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
                                .bounceClick(scaleDown = 0.85f) {
                                    xpanFocalLength = focal
                                    targetZoom = zoomVal
                                }
                                .then(if (active) Modifier.liquidGlassPill(RoundedCornerShape(16.dp)) else Modifier)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = focal,
                                color = if (active) GoldAccent else Color.White.copy(alpha = 0.82f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SHUTTER ROW: [Portrait f / Direct AI ✨] | [Spring Shutter] | [9-Dots Menu]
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
                        enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .bounceClick { showBokehSlider = !showBokehSlider }
                                .liquidGlass(CircleShape, highlightGold = showBokehSlider)
                        ) {
                            Text(
                                text = "f",
                                color = GoldAccent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }

                    // Opens In-App Liquid Glass Direct AI Picker (Gemini | ChatGPT)
                    AnimatedVisibility(
                        visible = lastSavedUri != null && selectedMode != "XPAN",
                        enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .bounceClick { showDirectAiSheet = !showDirectAiSheet }
                                .liquidGlass(CircleShape, highlightGold = true)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Direct AI", tint = GoldAccent, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Spring Shutter Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(78.dp)
                        .bounceClick(scaleDown = 0.84f) { captureAndQueueBackgroundAI() }
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {}

                // 9-Dots Liquid Glass Menu Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .bounceClick { showGlassMenu = !showGlassMenu }
                        .liquidGlass(CircleShape, highlightGold = showGlassMenu)
                ) {
                    Icon(Icons.Default.Apps, contentDescription = "Menu", tint = if (showGlassMenu) GoldAccent else Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BOTTOM ROW: Gallery | SLIDING BOUNCY LIQUID GLASS MODE BAR | Spinning Flip Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .bounceClick {
                            val intent = Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                            context.startActivity(intent)
                        }
                        .liquidGlass(CircleShape)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White, modifier = Modifier.size(21.dp))
                }

                // SLIDING BOUNCY LIQUID GLASS MODE SWITCHER
                val modes = listOf("PHOTO", "PORTRAIT", "XPAN", "NIGHT")
                val selectedModeIdx = modes.indexOf(selectedMode).coerceAtLeast(0)

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .height(44.dp)
                        .liquidGlass(RoundedCornerShape(26.dp))
                        .padding(4.dp)
                ) {
                    val slotWidth = maxWidth / modes.size
                    val capsuleOffset by animateDpAsState(
                        targetValue = slotWidth * selectedModeIdx,
                        animationSpec = spring(
                            dampingRatio = 0.58f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "modeCapsuleSlide"
                    )

                    // Sliding Liquid Glass Capsule Indicator
                    Box(
                        modifier = Modifier
                            .offset(x = capsuleOffset)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .liquidGlassPill(RoundedCornerShape(20.dp))
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        modes.forEach { mode ->
                            val active = selectedMode == mode
                            val textColor by animateColorAsState(
                                targetValue = if (active) GoldAccent else Color.White.copy(alpha = 0.72f),
                                animationSpec = tween(200),
                                label = "modeTextColor"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .bounceClick(scaleDown = 0.90f) { switchMode(mode) }
                            ) {
                                Text(
                                    text = mode,
                                    color = textColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Flip Camera with 180-deg Spring Spin
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .bounceClick {
                            modeSwitching = true
                            flipRotationTarget += 180f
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
                            .graphicsLayer(rotationZ = flipRotation)
                    )
                }
            }
        }

        // DIRECT IN-APP LIQUID GLASS AI PICKER (NO CROWDED SHARE SHEET!)
        AnimatedVisibility(
            visible = showDirectAiSheet && lastSavedUri != null,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                initialOffsetY = { it / 2 }
            ) + scaleIn(
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                initialScale = 0.88f
            ),
            exit = fadeOut(tween(150)) + slideOutVertically { it / 2 } + scaleOut(targetScale = 0.9f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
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
                        .liquidGlass(RoundedCornerShape(30.dp), highlightGold = true)
                        .clickable(enabled = false) {}
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DIRECT 4K AI EDIT",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .bounceClick { showDirectAiSheet = false }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Prompt auto-copy hoil — direct New Chat open kara:",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Direct Gemini Button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .bounceClick {
                                    val uri = lastSavedUri ?: return@bounceClick
                                    showDirectAiSheet = false
                                    launchDirectAiApp(
                                        context = context,
                                        uri = uri,
                                        prompt = buildCurrentAiPrompt(),
                                        packageName = "com.google.android.apps.bard",
                                        appName = "Gemini"
                                    )
                                }
                                .liquidGlass(RoundedCornerShape(20.dp), highlightGold = true)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gemini", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        // Direct ChatGPT Button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .bounceClick {
                                    val uri = lastSavedUri ?: return@bounceClick
                                    showDirectAiSheet = false
                                    launchDirectAiApp(
                                        context = context,
                                        uri = uri,
                                        prompt = buildCurrentAiPrompt(),
                                        packageName = "com.openai.chatgpt",
                                        appName = "ChatGPT"
                                    )
                                }
                                .liquidGlass(RoundedCornerShape(20.dp))
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ChatGPT", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // SPRING-BOUNCY LIQUID GLASS 9-DOTS QUICK MENU
        AnimatedVisibility(
            visible = showGlassMenu,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                initialOffsetY = { it / 3 }
            ) + scaleIn(
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                initialScale = 0.88f
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showGlassMenu = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 96.dp)
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(32.dp))
                        .clickable(enabled = false) {}
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("QUICK CONTROLS", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showGlassMenu = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        GlassMenuItem(Icons.Default.FlashOn, "FLASH", flashMode != ImageCapture.FLASH_MODE_OFF) {
                            flashMode = if (flashMode == ImageCapture.FLASH_MODE_OFF) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                        }
                        GlassMenuItem(Icons.Default.AutoAwesome, "AUTO AI", autoAiEnabled) {
                            autoAiEnabled = !autoAiEnabled
                            prefs.edit().putBoolean(GeminiEnhanceWorker.KEY_AUTO_AI, autoAiEnabled).apply()
                        }
                        GlassMenuItem(Icons.Default.BlurOn, "BOKEH", showBokehSlider) {
                            switchMode("PORTRAIT")
                            showBokehSlider = !showBokehSlider
                            showGlassMenu = false
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        GlassMenuItem(Icons.Default.Tune, "EXPOSURE", showExposureBar) {
                            showExposureBar = !showExposureBar
                            showGlassMenu = false
                        }
                        GlassMenuItem(Icons.Default.GridOn, "GUIDES", showGrid) {
                            showGrid = !showGrid
                        }
                        GlassMenuItem(Icons.Default.Settings, "SETTINGS", useFastGrade || apiKey.isNotBlank()) {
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

            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                containerColor = Color(0xFF16181E),
                title = {
                    Text("LiquidGlass AI Settings", color = GoldAccent, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Background Auto-Process", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = tempAuto,
                                onCheckedChange = { tempAuto = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GoldAccent)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Photo nantar direct AI Popup", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Photo kadhtaach Gemini/ChatGPT box yeil", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(
                                checked = tempAutoPopup,
                                onCheckedChange = { tempAutoPopup = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GoldAccent)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Zero-Lag Fast Grade (Free)", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("0.2s Sony A1 Color Grade • Zero Lag", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(
                                checked = tempFast,
                                onCheckedChange = { tempFast = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GoldAccent)
                            )
                        }

                        if (!tempFast) {
                            OutlinedTextField(
                                value = tempKey,
                                onValueChange = { tempKey = it },
                                label = { Text("Gemini API Key (Cloud)", color = Color.Gray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = GoldAccent,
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
                                    focusedBorderColor = GoldAccent,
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
                                focusedBorderColor = GoldAccent,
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
                            modelName = tempModel.trim().ifEmpty { GeminiEnhanceWorker.DEFAULT_MODEL }
                            promptText = tempPrompt.trim().ifEmpty { GeminiEnhanceWorker.DEFAULT_PROMPT }
                            autoAiEnabled = tempAuto
                            useFastGrade = tempFast
                            autoAiPopup = tempAutoPopup
                            prefs.edit()
                                .putString(GeminiEnhanceWorker.KEY_API, apiKey)
                                .putString(GeminiEnhanceWorker.KEY_MODEL, modelName)
                                .putString(GeminiEnhanceWorker.KEY_PROMPT, promptText)
                                .putBoolean(GeminiEnhanceWorker.KEY_AUTO_AI, autoAiEnabled)
                                .putBoolean(KEY_USE_FAST_GRADE, useFastGrade)
                                .putBoolean(KEY_AUTO_AI_POPUP, autoAiPopup)
                                .apply()
                            showSettingsDialog = false
                            Toast.makeText(context, "Settings Saved!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.Black)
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
private fun GlassMenuItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.bounceClick(scaleDown = 0.85f) { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .liquidGlass(CircleShape, highlightGold = active)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) GoldAccent else Color.White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (active) GoldAccent else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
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
