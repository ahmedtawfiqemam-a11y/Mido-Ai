package com.mido.ai.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.R
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.ui.theme.performMidoHapticConfirm
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen Dynamic Liquid Glass Google Sign-In prompt shown to users who do not yet
 * have a linked Google account (including users upgrading from older versions).
 */
@Composable
fun GoogleSignInScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    onSkipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val view = LocalView.current
    val isDark = MidoColors.IsDarkTheme
    val accent = MidoColors.PurpleAccent

    BackHandler(enabled = !isLoading) {
        onSkipClick()
    }

    var heroVisible by remember { mutableStateOf(false) }
    var cardsVisible by remember { mutableStateOf(false) }
    var ctaVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        heroVisible = true
        delay(110)
        cardsVisible = true
        delay(120)
        ctaVisible = true
    }

    val infinite = rememberInfiniteTransition(label = "googleGateDynamic")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val shimmerShift by infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidoColors.ScaffoldBg)
    ) {
        DynamicAuroraBackdrop(
            accent = accent,
            isDark = isDark,
            orbitAngle = orbitAngle,
            pulse = pulse
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = heroVisible,
                    enter = fadeIn(tween(420)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        initialOffsetY = { it / 4 }
                    )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DynamicBrandLogo(
                            accent = accent,
                            pulse = pulse
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = strings.gateTitle,
                            color = MidoColors.TextPrimary,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = strings.gateSubtitle,
                            color = MidoColors.TextSecondary,
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                AnimatedVisibility(
                    visible = cardsVisible,
                    enter = fadeIn(tween(420)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it / 3 }
                    )
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DynamicFeatureCard(
                            icon = Icons.Rounded.CloudSync,
                            iconTint = accent,
                            title = strings.gateFeatureBackupTitle,
                            subtitle = strings.gateFeatureBackupSub
                        )
                        DynamicFeatureCard(
                            icon = Icons.Rounded.Restore,
                            iconTint = Color(0xFF0EA5E9),
                            title = strings.gateFeatureRestoreTitle,
                            subtitle = strings.gateFeatureRestoreSub
                        )
                        DynamicFeatureCard(
                            icon = Icons.Outlined.AutoAwesome,
                            iconTint = Color(0xFFC060D8),
                            title = strings.gateFeatureDevicesTitle,
                            subtitle = strings.gateFeatureDevicesSub
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(
                visible = ctaVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    animationSpec = tween(420, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 2 }
                )
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = !errorMessage.isNullOrBlank(),
                        enter = fadeIn() + slideInVertically { it / 3 },
                        exit = fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    tintColor = MidoColors.SurfaceCard,
                                    accentColor = MidoColors.ErrorRed,
                                    selected = true
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MidoColors.ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                color = MidoColors.ErrorRed,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    DynamicGoogleButton(
                        label = if (isLoading) strings.gateSigningInBtn else strings.cloudGoogleBtn,
                        isLoading = isLoading,
                        accent = accent,
                        shimmerShift = shimmerShift,
                        onClick = {
                            performMidoHapticConfirm(view, enabled = true)
                            onGoogleSignInClick()
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .liquidGlassClickable(
                                shape = CircleShape,
                                enabled = !isLoading,
                                onClick = onSkipClick
                            )
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.gateSkipBtn,
                            color = MidoColors.TextSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = strings.gateFooterNote,
                        color = MidoColors.TextSecondary.copy(alpha = 0.72f),
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun DynamicAuroraBackdrop(
    accent: Color,
    isDark: Boolean,
    orbitAngle: Float,
    pulse: Float
) {
    val cyanGlow = Color(0xFF0EA5E9)
    val violetGlow = Color(0xFFC060D8)
    val baseAlpha = if (isDark) 0.34f else 0.18f

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val centerOne = Offset(
            x = w * (0.28f + 0.16f * cos(orbitAngle)),
            y = h * (0.20f + 0.08f * sin(orbitAngle))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = baseAlpha + pulse * 0.09f),
                    Color.Transparent
                ),
                center = centerOne,
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = centerOne
        )

        val centerTwo = Offset(
            x = w * (0.76f + 0.14f * sin(orbitAngle * 0.8f)),
            y = h * (0.34f + 0.10f * cos(orbitAngle * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cyanGlow.copy(alpha = baseAlpha * 0.82f),
                    Color.Transparent
                ),
                center = centerTwo,
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = centerTwo
        )

        val centerThree = Offset(
            x = w * (0.50f + 0.18f * cos(orbitAngle + 1.8f)),
            y = h * (0.84f + 0.05f * sin(orbitAngle + 1.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    violetGlow.copy(alpha = baseAlpha * 0.72f),
                    Color.Transparent
                ),
                center = centerThree,
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = centerThree
        )
    }
}

@Composable
private fun DynamicBrandLogo(
    accent: Color,
    pulse: Float
) {
    val floatOffset = (-5f + pulse * 10f)
    val haloScale = 1f + pulse * 0.08f
    val logoShape = RoundedCornerShape(30.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(126.dp)
            .graphicsLayer {
                translationY = floatOffset
            }
    ) {
        Box(
            modifier = Modifier
                .size(122.dp)
                .graphicsLayer {
                    scaleX = haloScale
                    scaleY = haloScale
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.42f),
                            Color(0xFF0EA5E9).copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(logoShape)
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            accent.copy(alpha = 0.85f),
                            Color(0xFF0EA5E9).copy(alpha = 0.75f)
                        )
                    ),
                    shape = logoShape
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.mido_brand_logo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun DynamicFeatureCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                tintColor = MidoColors.SurfaceCard,
                baseAlpha = 0.72f
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MidoColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = MidoColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun DynamicGoogleButton(
    label: String,
    isLoading: Boolean,
    accent: Color,
    shimmerShift: Float,
    onClick: () -> Unit
) {
    val buttonShape = CircleShape
    val buttonScale by animateFloatAsState(
        targetValue = if (isLoading) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "buttonScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = buttonScale
                scaleY = buttonScale
            }
            .liquidGlassSurface(
                shape = buttonShape,
                tintColor = MidoColors.GlassSurface,
                accentColor = accent,
                selected = true
            )
            .clip(buttonShape)
            .drawWithContent {
                drawContent()
                if (!isLoading) {
                    val startX = size.width * shimmerShift
                    val bandWidth = size.width * 0.42f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(startX - bandWidth, 0f),
                            end = Offset(startX, size.height)
                        )
                    )
                }
            }
            .liquidGlassClickable(
                shape = buttonShape,
                enabled = !isLoading,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MidoColors.TextPrimary,
                    strokeWidth = 2.2.dp
                )
            } else {
                GoogleColorLogoBadge(modifier = Modifier.size(24.dp))
            }
            Text(
                text = label,
                color = MidoColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun GoogleColorLogoBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(15.dp)) {
            val strokeWidth = size.minDimension * 0.24f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

            // Red top arc
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = -140f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            // Yellow left arc
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 140f,
                sweepAngle = 82f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            // Green bottom arc
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 35f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            // Blue right arc + horizontal bar of G
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = -5f,
                sweepAngle = 45f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            val midY = size.height * 0.5f
            drawLine(
                color = Color(0xFF4285F4),
                start = Offset(size.width * 0.50f, midY),
                end = Offset(size.width * 0.94f, midY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Butt
            )
        }
    }
}
