package com.mido.ai.ui.theme

import android.graphics.RuntimeShader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Interactive AGSL shader that bends light and creates a specular caustic ripple around
 * the user's touch point inside Liquid Glass surfaces (Android 13+ / API 33+).
 */
private const val LIQUID_GLASS_RIPPLE_AGSL = """
    uniform float2 resolution;
    uniform float2 touchPos;
    uniform float pressAmount;
    uniform float tintR;
    uniform float tintG;
    uniform float tintB;

    half4 main(float2 fragCoord) {
        float2 size = max(resolution, float2(1.0, 1.0));
        float2 uv = fragCoord / size;

        // Top-to-bottom natural glass depth refraction
        float topEdge = pow(clamp(1.0 - uv.y * 2.4, 0.0, 1.0), 2.0);
        float bottomEdge = pow(clamp(uv.y * 1.9 - 0.9, 0.0, 1.0), 2.0);
        float rimGlow = topEdge * 0.14 + bottomEdge * 0.05;

        // Radial caustic highlight centered at the finger press point
        float2 aspectDelta = (fragCoord - touchPos) / max(min(size.x, size.y), 24.0);
        float dist = length(aspectDelta);
        float wave = exp(-dist * 1.9) * pressAmount;
        float ring = exp(-pow(abs(dist - (1.0 - pressAmount * 0.45) * 0.85) * 4.5, 2.0)) * pressAmount * 0.35;

        float lum = rimGlow + wave * 0.28 + ring * 0.22;
        half3 col = half3(tintR, tintG, tintB) * half(lum) + half3(1.0, 1.0, 1.0) * half(wave * 0.24 + topEdge * 0.11);
        float alpha = clamp(lum * 0.72 + 0.04, 0.0, 0.42);
        return half4(col * alpha, alpha);
    }
"""

/**
 * Applies genuine 2026 Liquid Glass translucent container styling with directional specular
 * rim highlights and subtle elevated obsidian tinting.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tintColor: Color = Color(0xFF1A1A20),
    highlightColor: Color = Color.White,
    accentColor: Color = MidoColors.PurpleAccent,
    baseAlpha: Float = 0.72f,
    borderWidth: Dp = 1.dp,
    selected: Boolean = false
): Modifier {
    val bgBrush = Brush.verticalGradient(
        colors = if (selected) {
            listOf(
                accentColor.copy(alpha = 0.28f),
                tintColor.copy(alpha = 0.84f),
                accentColor.copy(alpha = 0.14f)
            )
        } else {
            listOf(
                highlightColor.copy(alpha = 0.09f),
                tintColor.copy(alpha = baseAlpha),
                tintColor.copy(alpha = (baseAlpha + 0.12f).coerceAtMost(0.95f))
            )
        }
    )
    val rimBrush = Brush.linearGradient(
        colors = if (selected) {
            listOf(
                accentColor.copy(alpha = 0.85f),
                highlightColor.copy(alpha = 0.32f),
                accentColor.copy(alpha = 0.55f)
            )
        } else {
            listOf(
                highlightColor.copy(alpha = 0.24f),
                highlightColor.copy(alpha = 0.06f),
                accentColor.copy(alpha = 0.18f)
            )
        }
    )
    return this
        .clip(shape)
        .background(brush = bgBrush, shape = shape)
        .border(width = borderWidth, brush = rimBrush, shape = shape)
}

/**
 * Adds interactive physical Liquid Glass touch feel:
 * - Tracks exact finger coordinates on press & release
 * - Renders live AGSL caustic wave + specular shimmer under the finger (API 33+, smooth gradient fallback on API <33)
 * - Compresses with bouncy spring physics (scale 0.945x)
 * - Triggers crisp native Android haptic feedback on press & release so buttons physically feel like liquid glass
 */
fun Modifier.liquidGlassClickable(
    shape: Shape,
    enabled: Boolean = true,
    pressScale: Float = 0.945f,
    accentGlow: Color = MidoColors.PurpleAccent,
    hapticEnabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    val globalHaptic = LocalHapticGlassEnabled.current
    val effectiveHaptic = hapticEnabled && globalHaptic
    var isPressed by remember { mutableStateOf(false) }
    var touchOffset by remember { mutableStateOf(Offset.Zero) }
    var hasTouchPoint by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidScale"
    )
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquidGlow"
    )

    val interactionModifier = if (enabled) {
        Modifier.pointerInput(effectiveHaptic) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                touchOffset = down.position
                hasTouchPoint = true
                isPressed = true
                if (effectiveHaptic) {
                    val downHaptic = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        HapticFeedbackConstants.KEYBOARD_TAP
                    } else {
                        HapticFeedbackConstants.VIRTUAL_KEY
                    }
                    view.performHapticFeedback(downHaptic)
                }
                val up = waitForUpOrCancellation()
                isPressed = false
                if (up != null && effectiveHaptic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                }
            }
        }
    } else {
        Modifier
    }

    val glassOverlayModifier = Modifier.drawWithCache {
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_RIPPLE_AGSL) }.getOrNull()
        } else {
            null
        }
        val shaderBrush = shader?.let { ShaderBrush(it) }

        onDrawWithContent {
            drawContent()
            if (pressProgress > 0.01f) {
                val focal = if (hasTouchPoint) touchOffset else Offset(size.width / 2f, size.height / 2f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && shaderBrush != null) {
                    shader.setFloatUniform("resolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    shader.setFloatUniform("touchPos", focal.x, focal.y)
                    shader.setFloatUniform("pressAmount", pressProgress)
                    shader.setFloatUniform("tintR", accentGlow.red)
                    shader.setFloatUniform("tintG", accentGlow.green)
                    shader.setFloatUniform("tintB", accentGlow.blue)
                    drawRect(brush = shaderBrush)
                } else {
                    val radius = (size.maxDimension * 0.85f).coerceAtLeast(36f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.18f * pressProgress),
                                accentGlow.copy(alpha = 0.14f * pressProgress),
                                Color.Transparent
                            ),
                            center = focal,
                            radius = radius
                        )
                    )
                }
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .then(interactionModifier)
        .then(glassOverlayModifier)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}
