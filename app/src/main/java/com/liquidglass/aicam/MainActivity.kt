package com.liquidglass.aicam

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import kotlin.math.roundToInt

private val GlassBg = Color(0x99121318)
private val GlassBorder = Color(0x33FFFFFF)
private val GoldAccent = Color(0xFFFFD60A)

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

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var showGrid by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("PHOTO") }
    var selectedAspect by remember { mutableStateOf("FULL") }
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var showZoomSlider by remember { mutableStateOf(false) }
    var showExposureBar by remember { mutableStateOf(false) }
    var exposureFraction by remember { mutableFloatStateOf(0.5f) }
    var showGlassMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var focusOffset by remember { mutableStateOf<Offset?>(null) }
    var flashShutterAnim by remember { mutableStateOf(false) }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(focusOffset) {
        if (focusOffset != null) {
            delay(2500)
            focusOffset = null
        }
    }

    LaunchedEffect(flashShutterAnim) {
        if (flashShutterAnim) {
            delay(120)
            flashShutterAnim = false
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
                currentZoom = 1f
            } catch (e: Exception) {
                Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun applyZoom(target: Float) {
        val cam = camera ?: return
        val zoomState = cam.cameraInfo.zoomState.value
        val minZ = zoomState?.minZoomRatio ?: 1f
        val maxZ = zoomState?.maxZoomRatio ?: 5f
        val clamped = target.coerceIn(minZ, maxZ)
        cam.cameraControl.setZoomRatio(clamped)
        currentZoom = clamped
    }

    fun applyExposure(fraction: Float) {
        exposureFraction = fraction
        val cam = camera ?: return
        val state = cam.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) return
        val range = state.exposureCompensationRange
        val index = (range.lower + (range.upper - range.lower) * fraction).roundToInt()
        cam.cameraControl.setExposureCompensationIndex(index.coerceIn(range.lower, range.upper))
    }

    fun captureAndQueueBackgroundAI() {
        val capture = imageCapture ?: return
        flashShutterAnim = true

        val cacheFile = File(context.cacheDir, "raw_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(cacheFile).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    saveOriginalToGallery(context, cacheFile)

                    if (autoAiEnabled) {
                        if (apiKey.isBlank()) {
                            Toast.makeText(context, "Photo saved! AI sathi Settings madhe API key tak.", Toast.LENGTH_SHORT).show()
                            cacheFile.delete()
                        } else {
                            val request = OneTimeWorkRequestBuilder<GeminiEnhanceWorker>()
                                .setInputData(workDataOf("image_path" to cacheFile.absolutePath))
                                .build()
                            WorkManager.getInstance(context).enqueue(request)
                            Toast.makeText(context, "Saved! Background madhe AI edit suru...", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        cacheFile.delete()
                        Toast.makeText(context, "Photo saved!", Toast.LENGTH_SHORT).show()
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
        // Camera Preview with Tap-to-Focus
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        focusOffset = offset
                        val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                        camera?.cameraControl?.startFocusAndMetering(action)
                    }
                }
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        }

        // XPAN 65:24 Cinema Bars Mask
        if (selectedMode == "XPAN") {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.7f))
                )
                Box(modifier = Modifier.fillMaxWidth().weight(1.2f).background(Color.Black))
            }
        }

        // 4:3 Mask
        if (selectedAspect == "4:3" && selectedMode != "XPAN") {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().height(110.dp).background(Color.Black))
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.fillMaxWidth().height(170.dp).background(Color.Black))
            }
        }

        // Rule-of-Thirds Grid
        if (showGrid) {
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

        // Shutter flash feedback
        if (flashShutterAnim) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))
        }

        // Yellow Tap-to-Focus Box + Sun Icon (iOS style)
        focusOffset?.let { pos ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.offset {
                    IntOffset((pos.x - 42.dp.toPx()).roundToInt(), (pos.y - 42.dp.toPx()).roundToInt())
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .border(1.5.dp, GoldAccent, RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Default.WbSunny, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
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
                    .clip(RoundedCornerShape(28.dp))
                    .background(GlassBg)
                    .border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                // Auto-AI Background Toggle Pill
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (autoAiEnabled) GoldAccent.copy(alpha = 0.22f) else Color.Transparent)
                        .border(1.dp, if (autoAiEnabled) GoldAccent else GlassBorder, CircleShape)
                        .clickable {
                            autoAiEnabled = !autoAiEnabled
                            prefs.edit().putBoolean(GeminiEnhanceWorker.KEY_AUTO_AI, autoAiEnabled).apply()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (autoAiEnabled) "AI ON" else "AI OFF",
                        color = if (autoAiEnabled) GoldAccent else Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = {
                    flashMode = when (flashMode) {
                        ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                        ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                        else -> ImageCapture.FLASH_MODE_OFF
                    }
                }) {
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
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (selectedAspect == "FULL") GoldAccent else Color.White.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable { selectedAspect = if (selectedAspect == "FULL") "4:3" else "FULL" }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = selectedAspect,
                        color = if (selectedAspect == "FULL") GoldAccent else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = { showGrid = !showGrid }) {
                    Icon(
                        imageVector = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                        contentDescription = "Grid",
                        tint = if (showGrid) GoldAccent else Color.White
                    )
                }

                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }

            if (focusOffset != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassBg)
                        .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("AE/AF LOCK", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (selectedMode == "XPAN") {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassBg)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("XPAN 65:24 • 45mm", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // BOTTOM CONTROLS (Zoom, Shutter, Modes)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            if (showExposureBar) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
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

            if (showZoomSlider) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Text(String.format(Locale.US, "%.1fx", currentZoom), color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = currentZoom,
                        onValueChange = { applyZoom(it) },
                        valueRange = 1f..5f,
                        colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = GoldAccent),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            // Zoom Pills: 1x 2 3 5
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(GlassBg)
                    .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                listOf(1f, 2f, 3f, 5f).forEach { z ->
                    val isSelected = kotlin.math.abs(currentZoom - z) < 0.35f
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color(0x44FFFFFF) else Color.Transparent)
                            .clickable {
                                if (isSelected) showZoomSlider = !showZoomSlider else applyZoom(z)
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

            Spacer(modifier = Modifier.height(14.dp))

            // Shutter Row + 9-Dots Liquid Glass Drawer Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                // Shutter Button Center
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(78.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { captureAndQueueBackgroundAI() }
                ) {}

                // 9-Dots Liquid Glass Menu Button (Right)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable { showGlassMenu = !showGlassMenu }
                ) {
                    Icon(Icons.Default.Apps, contentDescription = "Menu", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom Row: Gallery | Mode Pill | Flip Camera
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                // Gallery Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable {
                            val intent = Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                            context.startActivity(intent)
                        }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White, modifier = Modifier.size(22.dp))
                }

                // Mode Pill Carousel
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    listOf("PHOTO", "PORTRAIT", "XPAN", "NIGHT").forEach { mode ->
                        val active = selectedMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) Color(0x33FFFFFF) else Color.Transparent)
                                .border(1.dp, if (active) GlassBorder else Color.Transparent, RoundedCornerShape(20.dp))
                                .clickable { selectedMode = mode }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = mode,
                                color = if (active) GoldAccent else Color.White.copy(alpha = 0.75f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Flip Camera Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        }
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = "Flip", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }

        // LIQUID GLASS 9-DOTS QUICK MENU SHEET (Exact inspiration from video)
        if (showGlassMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { showGlassMenu = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 96.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xE614151A))
                        .border(1.dp, GlassBorder, RoundedCornerShape(32.dp))
                        .clickable(enabled = false) {}
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("QUICK CONTROLS", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                        GlassMenuItem(Icons.Default.AspectRatio, selectedAspect, selectedAspect == "FULL") {
                            selectedAspect = if (selectedAspect == "FULL") "4:3" else "FULL"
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
                        GlassMenuItem(Icons.Default.Settings, "SETTINGS", apiKey.isNotBlank()) {
                            showGlassMenu = false
                            showSettingsDialog = true
                        }
                    }
                }
            }
        }

        // APP SETTINGS DIALOG (API Key, Background Auto-AI, Model, Prompt)
        if (showSettingsDialog) {
            var tempKey by remember { mutableStateOf(apiKey) }
            var tempModel by remember { mutableStateOf(modelName) }
            var tempPrompt by remember { mutableStateOf(promptText) }
            var tempAuto by remember { mutableStateOf(autoAiEnabled) }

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
                            Text("Background Auto-AI", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = tempAuto,
                                onCheckedChange = { tempAuto = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = GoldAccent)
                            )
                        }

                        OutlinedTextField(
                            value = tempKey,
                            onValueChange = { tempKey = it },
                            label = { Text("Gemini API Key", color = Color.Gray) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = GoldAccent,
                                unfocusedBorderColor = GlassBorder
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
                                unfocusedBorderColor = GlassBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = tempPrompt,
                            onValueChange = { tempPrompt = it },
                            label = { Text("Sony A1 AI Prompt", color = Color.Gray) },
                            minLines = 4,
                            maxLines = 6,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = GoldAccent,
                                unfocusedBorderColor = GlassBorder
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
                            prefs.edit()
                                .putString(GeminiEnhanceWorker.KEY_API, apiKey)
                                .putString(GeminiEnhanceWorker.KEY_MODEL, modelName)
                                .putString(GeminiEnhanceWorker.KEY_PROMPT, promptText)
                                .putBoolean(GeminiEnhanceWorker.KEY_AUTO_AI, autoAiEnabled)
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
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) GoldAccent.copy(alpha = 0.2f) else Color(0x22FFFFFF))
                .border(1.dp, if (active) GoldAccent else GlassBorder, CircleShape)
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

private fun shareToGeminiApp(context: Context, uri: Uri, prompt: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Sony A1 Prompt", prompt))
    Toast.makeText(context, "Prompt copy zala! Gemini kinva ChatGPT nivdun Paste kar.", Toast.LENGTH_LONG).show()

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, prompt)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(Intent.createChooser(shareIntent, "Open in Gemini or ChatGPT"))
}

    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
    resolver.openOutputStream(uri)?.use { out ->
        sourceFile.inputStream().use { input -> input.copyTo(out) }
    }
}
