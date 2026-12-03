package com.mido.ai.ui.theme

import android.graphics.RuntimeShader
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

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

fun performMidoHapticTick(view: View, enabled: Boolean) {
    if (!enabled) return
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        HapticFeedbackConstants.KEYBOARD_TAP
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    view.performHapticFeedback(code)
}

fun performMidoHapticStreamTick(view: View, enabled: Boolean) {
    if (!enabled) return
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

fun performMidoHapticConfirm(view: View, enabled: Boolean) {
    if (!enabled) return
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    view.performHapticFeedback(code)
}

/**
 * Applies genuine 2026 Liquid Glass translucent container styling with adaptive Dark/Light
 * directional specular rim highlights and subtle elevated tinting.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tintColor: Color = MidoColors.GlassSurface,
    highlightColor: Color = Color.White,
    accentColor: Color = MidoColors.PurpleAccent,
    baseAlpha: Float = 0.74f,
    borderWidth: Dp = 1.dp,
    selected: Boolean = false
): Modifier {
    val isDark = MidoColors.IsDarkTheme
    val resolvedTint = if (isDark) {
        tintColor
    } else {
        if (tintColor.luminance() < 0.18f) MidoColors.SurfaceCard else tintColor
    }
    val rimHighlight = if (isDark) highlightColor else Color(0xFF1A1A22)

    val bgBrush = Brush.verticalGradient(
        colors = if (selected) {
            listOf(
                accentColor.copy(alpha = if (isDark) 0.26f else 0.18f),
                resolvedTint.copy(alpha = if (isDark) 0.86f else 0.96f),
                accentColor.copy(alpha = if (isDark) 0.14f else 0.10f)
            )
        } else if (isDark) {
            listOf(
                highlightColor.copy(alpha = 0.09f),
                resolvedTint.copy(alpha = baseAlpha),
                resolvedTint.copy(alpha = (baseAlpha + 0.12f).coerceAtMost(0.95f))
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.96f),
                resolvedTint.copy(alpha = (baseAlpha + 0.16f).coerceAtMost(0.98f)),
                resolvedTint.copy(alpha = 0.94f)
            )
        }
    )
    val rimBrush = Brush.linearGradient(
        colors = if (selected) {
            listOf(
                accentColor.copy(alpha = 0.88f),
                rimHighlight.copy(alpha = if (isDark) 0.32f else 0.14f),
                accentColor.copy(alpha = 0.56f)
            )
        } else if (isDark) {
            listOf(
                highlightColor.copy(alpha = 0.24f),
                highlightColor.copy(alpha = 0.06f),
                accentColor.copy(alpha = 0.16f)
            )
        } else {
            listOf(
                Color.Black.copy(alpha = 0.11f),
                Color.Black.copy(alpha = 0.06f),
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
                performMidoHapticTick(view, effectiveHaptic)
                val up = waitForUpOrCancellation()
                isPressed = false
                if (up != null) {
                    performMidoHapticConfirm(view, effectiveHaptic)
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

data class GlassPopoverOption<T>(
    val value: T,
    val label: String,
    val dotColor: Color? = null,
    val isDestructive: Boolean = false
)

/**
 * Anchored Frosted Liquid Glass popover dropdown menu replacing center AlertDialogs
 * (exact rounded frosted charcoal/light glass card with swatch dot support & checkmark).
 */
@Composable
fun <T> GlassDropdownPopover(
    expanded: Boolean,
    options: List<GlassPopoverOption<T>>,
    selectedValue: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.TopEnd,
    offset: IntOffset = IntOffset(0, 12),
    minWidth: Dp = 216.dp,
    maxWidth: Dp = 264.dp
) {
    if (!expanded) return
    val isDark = MidoColors.IsDarkTheme
    val popoverTint = if (isDark) Color(0xFF28282E) else Color(0xFFFAFAFD)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)

    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            modifier = Modifier
                .width(minWidth)
                .shadow(elevation = 16.dp, shape = RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(popoverTint.copy(alpha = if (isDark) 0.94f else 0.98f))
                .border(0.85.dp, rimColor, RoundedCornerShape(24.dp))
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            options.forEach { option ->
                val isSelected = selectedValue != null && option.value == selectedValue
                val textColor = when {
                    option.isDestructive -> MidoColors.ErrorRed
                    else -> MidoColors.TextPrimary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (isSelected) {
                                Modifier.background(
                                    if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .liquidGlassClickable(RoundedCornerShape(16.dp)) {
                            onSelect(option.value)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (option.dotColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(option.dotColor)
                                    .border(
                                        0.8.dp,
                                        if (isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.18f),
                                        CircleShape
                                    )
                            )
                        }
                        Text(
                            text = option.label,
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MidoColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
