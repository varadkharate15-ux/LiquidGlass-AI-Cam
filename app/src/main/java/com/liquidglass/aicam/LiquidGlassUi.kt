package com.liquidglass.aicam

import android.graphics.ColorMatrix
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

object CameraPrefs {
    const val PREFS_NAME = "LiquidGlassPrefs"
    const val KEY_API = "gemini_api_key"
    const val KEY_MODEL = "gemini_model_name"
    const val KEY_PROMPT = "gemini_prompt"
    const val KEY_AUTO_AI = "auto_ai_enabled"
    const val KEY_USE_FAST_GRADE = "use_offline_ai"
    const val KEY_AUTO_AI_POPUP = "auto_ai_popup"
    const val KEY_WATERMARK = "watermark_enabled"
    const val KEY_GLASS_STYLE = "glass_style_mode"
    const val KEY_GLASS_TINT = "glass_tint_strength"
    const val KEY_DARK_GALLERY = "dark_gallery_theme"
    const val DEFAULT_MODEL = "gemini-2.5-flash-image"
    const val DEFAULT_PROMPT = "Retouch this photo into a crisp full-frame 85mm f/1.4 editorial portrait while keeping the exact person, facial features, expression, and original background unchanged. Use natural soft directional lighting, balanced dynamic range, warm highlights, clean cool shadows, realistic skin texture, fine micro-contrast, and subtle optical depth blur on the background."
}

object GlassColors {
    val Gold = Color(0xFFFFD60A)
    val XpanOrange = Color(0xFFFF6B00)
    val RecordRed = Color(0xFFFF3B30)
    val MintGreen = Color(0xFF34D399)
    val CyanGlow = Color(0xFF38BDF8)
    val PinkGlow = Color(0xFFF472B6)
}

enum class GlassStyleMode(val label: String) {
    LIQUID_GLASS("Liquid Glass"),
    BLUR("Blur"),
    OFF("Off")
}

data class GlassThemeConfig(
    val style: GlassStyleMode = GlassStyleMode.LIQUID_GLASS,
    val tintStrength: Float = 0.35f,
    val darkGallery: Boolean = true
)

val LocalGlassConfig = compositionLocalOf { GlassThemeConfig() }

enum class CameraLut(val label: String, val swatchColor: Color) {
    ORIGINAL("ORIGINAL", Color(0xFF8E929B)),
    VIVID("VIVID", Color(0xFF38BDF8)),
    VIVID_WARM("VIVID WARM", Color(0xFFF59E0B)),
    SONY_A1("SONY A1", Color(0xFFFFD60A)),
    KODAK("KODAK", Color(0xFFFB923C)),
    FUJI("FUJI", Color(0xFF34D399)),
    NOIR("NOIR", Color(0xFF27272A)),
    MONO("MONO", Color(0xFF9CA3AF)),
    FLAT_LOG("FLAT LOG", Color(0xFFA78BFA));

    fun toColorMatrix(): ColorMatrix? {
        return when (this) {
            ORIGINAL -> null
            VIVID -> ColorMatrix().apply {
                setSaturation(1.28f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.10f, 0f, 0f, 0f, -6f,
                            0f, 1.10f, 0f, 0f, -6f,
                            0f, 0f, 1.12f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            VIVID_WARM -> ColorMatrix().apply {
                setSaturation(1.24f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.16f, 0.02f, 0f, 0f, 4f,
                            0f, 1.08f, 0f, 0f, 0f,
                            0f, 0f, 0.94f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            SONY_A1 -> ColorMatrix().apply {
                setSaturation(1.10f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.09f, 0f, 0f, 0f, -7f,
                            0f, 1.07f, 0f, 0f, -7f,
                            0f, 0f, 1.04f, 0f, -3f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            KODAK -> ColorMatrix().apply {
                setSaturation(1.15f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.14f, 0.03f, 0f, 0f, 5f,
                            0f, 1.06f, 0f, 0f, 0f,
                            0f, 0f, 0.89f, 0f, -7f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            FUJI -> ColorMatrix().apply {
                setSaturation(1.18f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.02f, 0f, 0f, 0f, -4f,
                            0f, 1.12f, 0.03f, 0f, -3f,
                            0f, 0.02f, 1.11f, 0f, 2f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            NOIR -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.30f, 0f, 0f, 0f, -30f,
                            0f, 1.30f, 0f, 0f, -30f,
                            0f, 0f, 1.30f, 0f, -30f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            MONO -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.08f, 0f, 0f, 0f, -6f,
                            0f, 1.08f, 0f, 0f, -6f,
                            0f, 0f, 1.08f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            FLAT_LOG -> ColorMatrix().apply {
                setSaturation(0.72f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.86f, 0f, 0f, 0f, 18f,
                            0f, 0.86f, 0f, 0f, 18f,
                            0f, 0f, 0.88f, 0f, 20f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }
    }
}

// Scope-safe AnimatedVisibility wrapper (prevents ColumnScope/RowScope implicit receiver compile errors!)
@Composable
fun GlassAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit,
        content = content
    )
}

// Dynamic Liquid Glass Surface driven live by the in-app GLASS customizer
fun Modifier.liquidGlass(
    shape: Shape,
    highlightGold: Boolean = false,
    shimmer: Boolean = false
): Modifier = composed {
    val cfg = LocalGlassConfig.current
    val tint = cfg.tintStrength.coerceIn(0f, 1f)

    val shimmerOffset = if (shimmer && cfg.style == GlassStyleMode.LIQUID_GLASS) {
        val transition = rememberInfiniteTransition(label = "liquidShimmer")
        transition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmerPos"
        ).value
    } else {
        -1f
    }

    val topAlpha = when (cfg.style) {
        GlassStyleMode.OFF -> 0.86f
        GlassStyleMode.BLUR -> (0.36f + tint * 0.42f).coerceIn(0.25f, 0.90f)
        GlassStyleMode.LIQUID_GLASS -> (0.18f + tint * 0.44f).coerceIn(0.14f, 0.82f)
    }
    val bottomAlpha = when (cfg.style) {
        GlassStyleMode.OFF -> 0.94f
        GlassStyleMode.BLUR -> (0.56f + tint * 0.36f).coerceIn(0.45f, 0.95f)
        GlassStyleMode.LIQUID_GLASS -> (0.48f + tint * 0.44f).coerceIn(0.38f, 0.94f)
    }

    this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = if (highlightGold) {
                    listOf(
                        GlassColors.Gold.copy(alpha = 0.28f + tint * 0.14f),
                        Color(0xFF1A1C24).copy(alpha = topAlpha + 0.16f),
                        Color(0xFF0C0E13).copy(alpha = bottomAlpha)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = if (cfg.style == GlassStyleMode.LIQUID_GLASS) 0.26f - tint * 0.10f else 0.10f),
                        Color(0xFF161822).copy(alpha = topAlpha + 0.14f),
                        Color(0xFF0A0B10).copy(alpha = bottomAlpha)
                    )
                }
            ),
            shape = shape
        )
        .drawWithContent {
            drawContent()
            if (cfg.style != GlassStyleMode.OFF) {
                val specularAlpha = if (cfg.style == GlassStyleMode.LIQUID_GLASS) 0.22f else 0.10f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (highlightGold) specularAlpha + 0.06f else specularAlpha),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.08f)),
                        startY = size.height * 0.72f,
                        endY = size.height
                    )
                )
                if (shimmer && cfg.style == GlassStyleMode.LIQUID_GLASS && size.width > 0f) {
                    val cx = size.width * shimmerOffset
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                            start = Offset(cx - size.width * 0.35f, 0f),
                            end = Offset(cx + size.width * 0.35f, size.height)
                        )
                    )
                }
            }
        }
        .border(
            width = if (cfg.style == GlassStyleMode.LIQUID_GLASS) 1.2.dp else 0.9.dp,
            brush = Brush.linearGradient(
                colors = if (highlightGold) {
                    listOf(
                        GlassColors.Gold.copy(alpha = 0.95f),
                        GlassColors.Gold.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.45f),
                        GlassColors.Gold.copy(alpha = 0.65f)
                    )
                } else if (cfg.style == GlassStyleMode.LIQUID_GLASS) {
                    listOf(
                        Color.White.copy(alpha = 0.68f),
                        Color.White.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.36f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.10f)
                    )
                }
            ),
            shape = shape
        )
}

fun Modifier.liquidGlassCapsule(shape: Shape): Modifier = composed {
    val cfg = LocalGlassConfig.current
    val fillAlpha = if (cfg.style == GlassStyleMode.LIQUID_GLASS) 0.42f else 0.26f
    this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = fillAlpha),
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.10f)
                )
            ),
            shape = shape
        )
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (cfg.style == GlassStyleMode.LIQUID_GLASS) 0.85f else 0.38f),
                    Color.White.copy(alpha = 0.16f)
                )
            ),
            shape = shape
        )
}

// Tactile Jelly Spring Bounce + Haptic Click
fun Modifier.jellyBounceClick(
    scaleDown: Float = 0.85f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scaleX by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.46f, stiffness = Spring.StiffnessMedium),
        label = "jellyX"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isPressed) (scaleDown * 0.97f) else 1f,
        animationSpec = spring(dampingRatio = 0.46f, stiffness = Spring.StiffnessMedium),
        label = "jellyY"
    )

    this
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (haptic) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                onClick()
            }
        )
}
