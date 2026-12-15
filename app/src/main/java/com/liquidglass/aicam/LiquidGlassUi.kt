package com.liquidglass.aicam

import android.graphics.ColorMatrix
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
    const val DEFAULT_MODEL = "gemini-2.5-flash-image"
    const val DEFAULT_PROMPT = "Enhance the portrait while strictly preserving the subject's identity with accurate facial geometry. Do not change their expression or face shape. Only allow subtle feature cleanup without altering who they are. Keep the exact same background from the reference image. No replacements, no changes, no new objects, no layout shifts. The environment must look identical. The image must be recreated as if it was shot on a Sony A1, using an 85mm f1.4 lens, at f1.6, ISO 100, 1/200 shutter speed, cinematic shallow depth of field, perfect facial focus, and an editorial-neutral color profile. This Sony A1+ 85mm f1.4 setup is mandatory. The final image must clearly look like premium full-frame Sony A1 quality. Lighting must match the exact direction, angle, and mood of the reference photo. Upgrade the lighting into a cinematic, subject-focused style: soft directional light, warm highlights, cool shadows, deeper contrast, expanded dynamic range, micro-contrast boost, smooth gradations, and zero harsh shadows. Maintain neutral premium color tone, cinematic contrast curve, natural saturation, real skin texture (not plastic), and subtle film grain. No fake glow, no runway lighting, no over smoothing. Render in 4K resolution, 10-bit color, cinematic editorial style, premium clarity, portrait crop, and keep the original environmental vibe untouched. Re-render the subject with improved realism, depth, texture, and lighting while keeping identity and background fully preserved. NEGATIVE INSTRUCTIONS: No new background. No background change. No overly dramatic lighting."
}

object GlassColors {
    val Gold = Color(0xFFFFD60A)
    val XpanOrange = Color(0xFFFF6B00)
    val RecordRed = Color(0xFFFF3B30)
    val MintGreen = Color(0xFF34D399)
}

enum class CameraLut(val label: String, val accent: Color) {
    ORIGINAL("ORIGINAL", Color(0xFFFFFFFF)),
    SONY_A1("SONY A1", Color(0xFFFFD60A)),
    KODAK_GOLD("KODAK", Color(0xFFF59E0B)),
    FUJI_PRO("FUJI PRO", Color(0xFF34D399)),
    TEAL_ORANGE("TEAL & ORG", Color(0xFF38BDF8)),
    NOIR_BW("NOIR B&W", Color(0xFFD1D5DB)),
    CINEMA_LOG("CINE LOG", Color(0xFFA78BFA));

    fun toColorMatrix(): ColorMatrix? {
        return when (this) {
            ORIGINAL -> null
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
            KODAK_GOLD -> ColorMatrix().apply {
                setSaturation(1.14f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.14f, 0.03f, 0f, 0f, 4f,
                            0f, 1.06f, 0f, 0f, 0f,
                            0f, 0f, 0.90f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            FUJI_PRO -> ColorMatrix().apply {
                setSaturation(1.18f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.02f, 0f, 0f, 0f, -4f,
                            0f, 1.11f, 0.03f, 0f, -3f,
                            0f, 0.02f, 1.10f, 0f, 2f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            TEAL_ORANGE -> ColorMatrix().apply {
                setSaturation(1.15f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.16f, 0.04f, -0.04f, 0f, -6f,
                            -0.02f, 1.04f, 0.04f, 0f, -4f,
                            -0.06f, 0.06f, 1.12f, 0f, 6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            NOIR_BW -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.26f, 0f, 0f, 0f, -26f,
                            0f, 1.26f, 0f, 0f, -26f,
                            0f, 0f, 1.26f, 0f, -26f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            CINEMA_LOG -> ColorMatrix().apply {
                setSaturation(0.76f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.88f, 0f, 0f, 0f, 16f,
                            0f, 0.88f, 0f, 0f, 16f,
                            0f, 0f, 0.90f, 0f, 18f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }
    }
}

// 100% Authentic iOS Liquid Glass Surface (specular rims + refractive sheen + optional animated sweep)
fun Modifier.liquidGlass(
    shape: Shape,
    highlightGold: Boolean = false,
    shimmer: Boolean = false
): Modifier = composed {
    val shimmerOffset = if (shimmer) {
        val transition = rememberInfiniteTransition(label = "liquidShimmer")
        transition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmerPos"
        ).value
    } else {
        -1f
    }

    this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = if (highlightGold) {
                    listOf(
                        Color(0x62FFD60A),
                        Color(0x451D1F28),
                        Color(0x9C0D0F14)
                    )
                } else {
                    listOf(
                        Color(0x4DFFFFFF),
                        Color(0x70161822),
                        Color(0xB50B0C10)
                    )
                }
            ),
            shape = shape
        )
        .drawWithContent {
            drawContent()
            // Top inner glass specular reflection
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (highlightGold) 0.24f else 0.18f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.42f
                )
            )
            // Subtle bottom rim bounce light
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f)
                    ),
                    startY = size.height * 0.72f,
                    endY = size.height
                )
            )
            // Animated moving liquid highlight sheen
            if (shimmer && size.width > 0f) {
                val cx = size.width * shimmerOffset
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        start = Offset(cx - size.width * 0.35f, 0f),
                        end = Offset(cx + size.width * 0.35f, size.height)
                    )
                )
            }
        }
        .border(
            width = 1.15.dp,
            brush = Brush.linearGradient(
                colors = if (highlightGold) {
                    listOf(
                        GlassColors.Gold.copy(alpha = 0.95f),
                        GlassColors.Gold.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.45f),
                        GlassColors.Gold.copy(alpha = 0.65f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.62f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.32f)
                    )
                }
            ),
            shape = shape
        )
}

// Raised sliding Liquid Glass capsule pill (for Mode Bar & Zoom Orb)
fun Modifier.liquidGlassCapsule(shape: Shape): Modifier = this
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0x7AFFFFFF),
                Color(0x34FFFFFF),
                Color(0x1CFFFFFF)
            )
        ),
        shape = shape
    )
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.15f)
            )
        ),
        shape = shape
    )

// Elastic iOS Jelly Bounce + Tactile Haptic Click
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
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "jellyX"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isPressed) (scaleDown * 0.97f) else 1f,
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = Spring.StiffnessMedium
        ),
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
