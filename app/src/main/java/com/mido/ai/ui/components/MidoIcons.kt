package com.mido.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mido.ai.ui.theme.MidoColors

@Composable
fun MidoNewChatIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    iconSize: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.95f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Speech bubble with crisp bottom-left tail matching Chat Bubble New Chat style
        val bubble = Path().apply {
            moveTo(12f * u, 3.8f * u)
            cubicTo(17.1f * u, 3.8f * u, 20.5f * u, 7.1f * u, 20.5f * u, 11.4f * u)
            cubicTo(20.5f * u, 15.7f * u, 17.1f * u, 19.0f * u, 12f * u, 19.0f * u)
            lineTo(8.3f * u, 19.0f * u)
            lineTo(4.6f * u, 20.4f * u)
            lineTo(5.6f * u, 16.9f * u)
            cubicTo(4.2f * u, 15.4f * u, 3.5f * u, 13.5f * u, 3.5f * u, 11.4f * u)
            cubicTo(3.5f * u, 7.1f * u, 6.9f * u, 3.8f * u, 12f * u, 3.8f * u)
            close()
        }
        drawPath(bubble, color = tint, style = stroke)
        // Centered '+' inside bubble
        drawLine(
            color = tint,
            start = Offset(12f * u, 8.3f * u),
            end = Offset(12f * u, 14.5f * u),
            strokeWidth = 2.0f * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(8.9f * u, 11.4f * u),
            end = Offset(15.1f * u, 11.4f * u),
            strokeWidth = 2.0f * u,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MidoGlobeSearchIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 8.4f * u, center = Offset(12f * u, 12f * u), style = stroke)
        val meridian = Path().apply {
            moveTo(12f * u, 3.6f * u)
            cubicTo(15.4f * u, 7.2f * u, 15.4f * u, 16.8f * u, 12f * u, 20.4f * u)
            moveTo(12f * u, 3.6f * u)
            cubicTo(8.6f * u, 7.2f * u, 8.6f * u, 16.8f * u, 12f * u, 20.4f * u)
        }
        drawPath(meridian, color = tint, style = stroke)
        drawLine(tint, Offset(4.2f * u, 12f * u), Offset(19.8f * u, 12f * u), strokeWidth = 1.65f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun MidoSparkAnalyzeIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val diamond = Path().apply {
            moveTo(12f * u, 3.5f * u)
            quadraticTo(13.2f * u, 10.8f * u, 20.5f * u, 12f * u)
            quadraticTo(13.2f * u, 13.2f * u, 12f * u, 20.5f * u)
            quadraticTo(10.8f * u, 13.2f * u, 3.5f * u, 12f * u)
            quadraticTo(10.8f * u, 10.8f * u, 12f * u, 3.5f * u)
            close()
        }
        drawPath(diamond, color = tint, style = stroke)
    }
}

@Composable
fun MidoPlusModernIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val w = 2.05f * u
        drawLine(tint, Offset(12f * u, 5.5f * u), Offset(12f * u, 18.5f * u), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(5.5f * u, 12f * u), Offset(18.5f * u, 12f * u), strokeWidth = w, cap = StrokeCap.Round)
    }
}

@Composable
fun MidoSendAeroIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    iconSize: Dp = 19.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 2.15f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(12f * u, 19f * u), Offset(12f * u, 5.5f * u), strokeWidth = 2.15f * u, cap = StrokeCap.Round)
        val head = Path().apply {
            moveTo(6.5f * u, 10.8f * u)
            lineTo(12f * u, 5.2f * u)
            lineTo(17.5f * u, 10.8f * u)
        }
        drawPath(head, color = tint, style = stroke)
    }
}

@Composable
fun MidoLanguageIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 8.8f * u, center = Offset(12f * u, 12f * u), style = stroke)
        drawLine(tint, Offset(3.5f * u, 12f * u), Offset(20.5f * u, 12f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
        val ellipse = Path().apply {
            moveTo(12f * u, 3.2f * u)
            cubicTo(15.6f * u, 7f * u, 15.6f * u, 17f * u, 12f * u, 20.8f * u)
            moveTo(12f * u, 3.2f * u)
            cubicTo(8.4f * u, 7f * u, 8.4f * u, 17f * u, 12f * u, 20.8f * u)
        }
        drawPath(ellipse, color = tint, style = stroke)
    }
}

@Composable
fun MidoImagesIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Back tilted frame accent
        val backPath = Path().apply {
            moveTo(7.5f * u, 6.2f * u)
            lineTo(8.5f * u, 4.2f * u)
            quadraticTo(9.2f * u, 3.2f * u, 10.6f * u, 3.8f * u)
            lineTo(19.2f * u, 7.6f * u)
            quadraticTo(20.4f * u, 8.2f * u, 19.8f * u, 9.6f * u)
            lineTo(18.5f * u, 12.2f * u)
        }
        drawPath(backPath, color = tint, style = stroke)
        // Front rounded square
        drawRoundRect(
            color = tint,
            topLeft = Offset(3.5f * u, 6.5f * u),
            size = Size(13.5f * u, 13.5f * u),
            cornerRadius = CornerRadius(3.2f * u, 3.2f * u),
            style = stroke
        )
        // Mountain inside front frame
        val mountain = Path().apply {
            moveTo(5.2f * u, 17.5f * u)
            lineTo(8.5f * u, 13.2f * u)
            lineTo(11.3f * u, 16.0f * u)
            lineTo(13.2f * u, 14.2f * u)
            lineTo(15.6f * u, 17.5f * u)
        }
        drawPath(mountain, color = tint, style = stroke)
        drawCircle(color = tint, radius = 1.15f * u, center = Offset(13.2f * u, 10.4f * u))
    }
}

@Composable
fun MidoLibraryIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * u, 4.5f * u),
            size = Size(3.6f * u, 15f * u),
            cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
            style = stroke
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(9.4f * u, 4.5f * u),
            size = Size(3.6f * u, 15f * u),
            cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
            style = stroke
        )
        rotate(degrees = -14f, pivot = Offset(16.8f * u, 12f * u)) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(15.2f * u, 4.8f * u),
                size = Size(3.6f * u, 14.5f * u),
                cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
                style = stroke
            )
        }
    }
}

@Composable
fun MidoCustomizeSlidersIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Top line + left-side knob
        drawLine(tint, Offset(4f * u, 8f * u), Offset(7.2f * u, 8f * u), strokeWidth = 1.85f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(12.2f * u, 8f * u), Offset(20f * u, 8f * u), strokeWidth = 1.85f * u, cap = StrokeCap.Round)
        drawCircle(tint, radius = 2.4f * u, center = Offset(9.7f * u, 8f * u), style = stroke)
        // Bottom line + right-side knob
        drawLine(tint, Offset(4f * u, 16f * u), Offset(11.8f * u, 16f * u), strokeWidth = 1.85f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(16.8f * u, 16f * u), Offset(20f * u, 16f * u), strokeWidth = 1.85f * u, cap = StrokeCap.Round)
        drawCircle(tint, radius = 2.4f * u, center = Offset(14.3f * u, 16f * u), style = stroke)
    }
}

@Composable
fun MidoFolderIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(3.5f * u, 7f * u)
            quadraticTo(3.5f * u, 5f * u, 5.5f * u, 5f * u)
            lineTo(9.2f * u, 5f * u)
            lineTo(11.4f * u, 7.2f * u)
            lineTo(18.5f * u, 7.2f * u)
            quadraticTo(20.5f * u, 7.2f * u, 20.5f * u, 9.2f * u)
            lineTo(20.5f * u, 17f * u)
            quadraticTo(20.5f * u, 19f * u, 18.5f * u, 19f * u)
            lineTo(5.5f * u, 19f * u)
            quadraticTo(3.5f * u, 19f * u, 3.5f * u, 17f * u)
            close()
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun MidoUsageMonitorIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(3.5f * u, 5f * u),
            size = Size(17f * u, 14f * u),
            cornerRadius = CornerRadius(3.5f * u, 3.5f * u),
            style = stroke
        )
        val wave = Path().apply {
            moveTo(6.2f * u, 12.6f * u)
            lineTo(9.2f * u, 12.6f * u)
            lineTo(11.1f * u, 8.8f * u)
            lineTo(13.2f * u, 15.2f * u)
            lineTo(15.2f * u, 11.4f * u)
            lineTo(17.8f * u, 11.4f * u)
        }
        drawPath(wave, color = tint, style = stroke)
    }
}

@Composable
fun MidoExploreGridIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val r = CornerRadius(1.8f * u, 1.8f * u)
        drawRoundRect(tint, Offset(4f * u, 4f * u), Size(6.8f * u, 6.8f * u), r, style = stroke)
        drawRoundRect(tint, Offset(4f * u, 13.2f * u), Size(6.8f * u, 6.8f * u), r, style = stroke)
        drawRoundRect(tint, Offset(13.2f * u, 13.2f * u), Size(6.8f * u, 6.8f * u), r, style = stroke)
        rotate(degrees = 45f, pivot = Offset(16.6f * u, 7.4f * u)) {
            drawRoundRect(tint, Offset(13.8f * u, 4.6f * u), Size(5.6f * u, 5.6f * u), CornerRadius(1.3f * u, 1.3f * u), style = stroke)
        }
    }
}

@Composable
fun MidoGearIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 3.1f * u, center = Offset(12f * u, 12f * u), style = stroke)
        val teeth = Path().apply {
            val outer = 8.9f * u
            val inner = 6.9f * u
            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30 - 90).toDouble())
                val r = if (i % 2 == 0) outer else inner
                val x = (12f * u + r * kotlin.math.cos(angle)).toFloat()
                val y = (12f * u + r * kotlin.math.sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(teeth, color = tint, style = stroke)
    }
}

@Composable
fun MidoBellIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bell = Path().apply {
            moveTo(12f * u, 4f * u)
            quadraticTo(6.8f * u, 4.2f * u, 6.8f * u, 10.5f * u)
            lineTo(6.4f * u, 14.5f * u)
            lineTo(4.6f * u, 16.5f * u)
            lineTo(19.4f * u, 16.5f * u)
            lineTo(17.6f * u, 14.5f * u)
            lineTo(17.2f * u, 10.5f * u)
            quadraticTo(17.2f * u, 4.2f * u, 12f * u, 4f * u)
        }
        drawPath(bell, color = tint, style = stroke)
        drawLine(tint, Offset(10f * u, 19.2f * u), Offset(14f * u, 19.2f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun MidoVoiceWaveIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val w = 2.0f * u
        val bars = listOf(
            Triple(5f, 10f, 14f),
            Triple(8.5f, 7f, 17f),
            Triple(12f, 4.5f, 19.5f),
            Triple(15.5f, 8f, 16f),
            Triple(19f, 10.5f, 13.5f)
        )
        bars.forEach { (x, y1, y2) ->
            drawLine(tint, Offset(x * u, y1 * u), Offset(x * u, y2 * u), strokeWidth = w, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun MidoLockIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(5f * u, 10.5f * u),
            size = Size(14f * u, 9.5f * u),
            cornerRadius = CornerRadius(2.8f * u, 2.8f * u),
            style = stroke
        )
        val shackle = Path().apply {
            moveTo(8f * u, 10.5f * u)
            lineTo(8f * u, 7.8f * u)
            quadraticTo(8f * u, 4f * u, 12f * u, 4f * u)
            quadraticTo(16f * u, 4f * u, 16f * u, 7.8f * u)
            lineTo(16f * u, 10.5f * u)
        }
        drawPath(shackle, color = tint, style = stroke)
        drawCircle(tint, radius = 1.25f * u, center = Offset(12f * u, 15.2f * u))
    }
}

@Composable
fun MidoShieldCheckIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shield = Path().apply {
            moveTo(12f * u, 3.8f * u)
            lineTo(19f * u, 6.5f * u)
            lineTo(19f * u, 12f * u)
            quadraticTo(19f * u, 17.5f * u, 12f * u, 20.5f * u)
            quadraticTo(5f * u, 17.5f * u, 5f * u, 12f * u)
            lineTo(5f * u, 6.5f * u)
            close()
        }
        drawPath(shield, color = tint, style = stroke)
        val check = Path().apply {
            moveTo(9f * u, 12.2f * u)
            lineTo(11.1f * u, 14.3f * u)
            lineTo(15.3f * u, 9.8f * u)
        }
        drawPath(check, color = tint, style = stroke)
    }
}

@Composable
fun MidoStorageIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(3.5f * u, 6f * u),
            size = Size(17f * u, 12f * u),
            cornerRadius = CornerRadius(3.2f * u, 3.2f * u),
            style = stroke
        )
        drawLine(tint, Offset(4f * u, 11f * u), Offset(20f * u, 11f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
        drawCircle(tint, radius = 1.2f * u, center = Offset(16.2f * u, 14.5f * u))
    }
}

@Composable
fun MidoArchiveBoxIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(3.5f * u, 4.5f * u),
            size = Size(17f * u, 4.5f * u),
            cornerRadius = CornerRadius(1.6f * u, 1.6f * u),
            style = stroke
        )
        val body = Path().apply {
            moveTo(5f * u, 9f * u)
            lineTo(5f * u, 17.5f * u)
            quadraticTo(5f * u, 19.5f * u, 7f * u, 19.5f * u)
            lineTo(17f * u, 19.5f * u)
            quadraticTo(19f * u, 19.5f * u, 19f * u, 17.5f * u)
            lineTo(19f * u, 9f * u)
        }
        drawPath(body, color = tint, style = stroke)
        drawLine(tint, Offset(9.5f * u, 13f * u), Offset(14.5f * u, 13f * u), strokeWidth = 1.85f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun MidoSearchIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.95f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 6.5f * u, center = Offset(10.5f * u, 10.5f * u), style = stroke)
        drawLine(tint, Offset(15.3f * u, 15.3f * u), Offset(19.6f * u, 19.6f * u), strokeWidth = 2.0f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun MidoBackArrowRtlIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 20.dp,
    isRtl: Boolean = true
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), strokeWidth = 2.0f * u, cap = StrokeCap.Round)
        val head = Path().apply {
            if (isRtl) {
                moveTo(13.5f * u, 6.5f * u)
                lineTo(19f * u, 12f * u)
                lineTo(13.5f * u, 17.5f * u)
            } else {
                moveTo(10.5f * u, 6.5f * u)
                lineTo(5f * u, 12f * u)
                lineTo(10.5f * u, 17.5f * u)
            }
        }
        drawPath(head, color = tint, style = stroke)
    }
}

@Composable
fun MidoChevronStartIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextSecondary,
    iconSize: Dp = 18.dp,
    isRtl: Boolean = true
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 2.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            if (isRtl) {
                moveTo(14.5f * u, 6.5f * u)
                lineTo(9.0f * u, 12f * u)
                lineTo(14.5f * u, 17.5f * u)
            } else {
                moveTo(9.5f * u, 6.5f * u)
                lineTo(15.0f * u, 12f * u)
                lineTo(9.5f * u, 17.5f * u)
            }
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun MidoInfoCircleIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.85f * u, cap = StrokeCap.Round)
        drawCircle(tint, radius = 9f * u, center = Offset(12f * u, 12f * u), style = stroke)
        drawCircle(tint, radius = 1.1f * u, center = Offset(12f * u, 8.2f * u))
        drawLine(tint, Offset(12f * u, 11.4f * u), Offset(12f * u, 16.4f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
    }
}

// =====================================================================
// Colorful iOS-Style Badges for "Customize" (تخصيص) Screen
// =====================================================================

@Composable
fun BadgePluginsGreen(modifier: Modifier = Modifier, iconSize: Dp = 26.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFF0D9488))),
            radius = 10.5f * u,
            center = Offset(12f * u, 12f * u)
        )
        val stroke = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val swirl = Path().apply {
            moveTo(16f * u, 10.5f * u)
            cubicTo(15f * u, 6.5f * u, 8.2f * u, 7f * u, 7.8f * u, 12f * u)
            cubicTo(7.4f * u, 16.8f * u, 14f * u, 17.8f * u, 16.2f * u, 14.4f * u)
        }
        drawPath(swirl, color = Color(0xFF052E2B), style = stroke)
        drawCircle(color = Color(0xFF052E2B), radius = 1.8f * u, center = Offset(12.2f * u, 12f * u))
    }
}

@Composable
fun BadgeMemoryBookOrange(modifier: Modifier = Modifier, iconSize: Dp = 26.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val leftPage = Path().apply {
            moveTo(12f * u, 6.2f * u)
            quadraticTo(7.5f * u, 4.8f * u, 3.6f * u, 6.5f * u)
            lineTo(3.6f * u, 17.8f * u)
            quadraticTo(7.5f * u, 16.3f * u, 12f * u, 18.2f * u)
            close()
        }
        val rightPage = Path().apply {
            moveTo(12f * u, 6.2f * u)
            quadraticTo(16.5f * u, 4.8f * u, 20.4f * u, 6.5f * u)
            lineTo(20.4f * u, 17.8f * u)
            quadraticTo(16.5f * u, 16.3f * u, 12f * u, 18.2f * u)
            close()
        }
        drawPath(
            leftPage,
            brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFEA580C)))
        )
        drawPath(
            rightPage,
            brush = Brush.verticalGradient(listOf(Color(0xFFFED7AA), Color(0xFFF97316)))
        )
        drawLine(
            color = Color(0xFFFFFBEB),
            start = Offset(12f * u, 6.4f * u),
            end = Offset(12f * u, 18f * u),
            strokeWidth = 1.2f * u,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun BadgePersonaBlue(modifier: Modifier = Modifier, iconSize: Dp = 26.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFF93C5FD), Color(0xFF38BDF8))),
            radius = 10.5f * u,
            center = Offset(12f * u, 12f * u)
        )
        val ink = Color(0xFF0C4A6E)
        drawCircle(ink, radius = 1.2f * u, center = Offset(9.2f * u, 10.2f * u))
        drawCircle(ink, radius = 1.2f * u, center = Offset(14.8f * u, 10.2f * u))
        val smile = Path().apply {
            moveTo(8.5f * u, 14f * u)
            quadraticTo(12f * u, 17f * u, 15.5f * u, 14f * u)
        }
        drawPath(smile, color = ink, style = Stroke(width = 1.8f * u, cap = StrokeCap.Round))
    }
}

@Composable
fun BadgeFontPurple(modifier: Modifier = Modifier, iconSize: Dp = 26.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF6366F1))),
            topLeft = Offset(2.5f * u, 3f * u),
            size = Size(19f * u, 18f * u),
            cornerRadius = CornerRadius(5.5f * u, 5.5f * u)
        )
        val stroke = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val aLetter = Path().apply {
            moveTo(7.5f * u, 16.5f * u)
            lineTo(12f * u, 7f * u)
            lineTo(16.5f * u, 16.5f * u)
            moveTo(9.2f * u, 13.5f * u)
            lineTo(14.8f * u, 13.5f * u)
        }
        drawPath(aLetter, color = Color.White, style = stroke)
    }
}

@Composable
fun BadgeKeysLockPurple(modifier: Modifier = Modifier, iconSize: Dp = 26.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val shackle = Path().apply {
            moveTo(7.8f * u, 10.8f * u)
            lineTo(7.8f * u, 7.6f * u)
            quadraticTo(7.8f * u, 3.5f * u, 12f * u, 3.5f * u)
            quadraticTo(16.2f * u, 3.5f * u, 16.2f * u, 7.6f * u)
            lineTo(16.2f * u, 10.8f * u)
        }
        drawPath(
            shackle,
            color = Color(0xFFD8B4FE),
            style = Stroke(width = 2.3f * u, cap = StrokeCap.Round)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFC084FC), Color(0xFF9333EA))),
            topLeft = Offset(4.5f * u, 10f * u),
            size = Size(15f * u, 11f * u),
            cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
        )
        drawCircle(color = Color.White, radius = 1.4f * u, center = Offset(12f * u, 14.8f * u))
        drawLine(Color.White, Offset(12f * u, 15.6f * u), Offset(12f * u, 17.8f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun BadgeOledThemeDark(modifier: Modifier = Modifier, iconSize: Dp = 26.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF3F3F46), Color(0xFF18181B))),
            topLeft = Offset(2.5f * u, 3f * u),
            size = Size(19f * u, 18f * u),
            cornerRadius = CornerRadius(5.5f * u, 5.5f * u)
        )
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFFC084FC), Color(0xFF7E22CE))),
            radius = 5.4f * u,
            center = Offset(12f * u, 12f * u)
        )
        drawCircle(
            color = Color(0xFF18181B),
            radius = 4.2f * u,
            center = Offset(14.3f * u, 10.2f * u)
        )
    }
}

@Composable
fun BadgeUpdatesCyan(modifier: Modifier = Modifier, iconSize: Dp = 26.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
            radius = 10.5f * u,
            center = Offset(12f * u, 12f * u)
        )
        val stroke = Stroke(width = 2.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(Color.White, Offset(12f * u, 16.5f * u), Offset(12f * u, 8f * u), strokeWidth = 2.0f * u, cap = StrokeCap.Round)
        val tip = Path().apply {
            moveTo(8.5f * u, 11.2f * u)
            lineTo(12f * u, 7.6f * u)
            lineTo(15.5f * u, 11.2f * u)
        }
        drawPath(tip, color = Color.White, style = stroke)
    }
}

/** Vibrating phone outline icon matching Claude Haptic feedback UI. */
@Composable
fun MidoHapticPhoneIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextPrimary,
    iconSize: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(7.2f * u, 3.6f * u),
            size = Size(9.6f * u, 16.8f * u),
            cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
            style = stroke
        )
        drawLine(
            color = tint,
            start = Offset(10.6f * u, 6.4f * u),
            end = Offset(13.4f * u, 6.4f * u),
            strokeWidth = 1.6f * u,
            cap = StrokeCap.Round
        )
        val leftWave = Path().apply {
            moveTo(4.2f * u, 7.2f * u)
            lineTo(3.2f * u, 9.6f * u)
            lineTo(4.3f * u, 12.0f * u)
            lineTo(3.2f * u, 14.4f * u)
            lineTo(4.2f * u, 16.8f * u)
        }
        val rightWave = Path().apply {
            moveTo(19.8f * u, 7.2f * u)
            lineTo(20.8f * u, 9.6f * u)
            lineTo(19.7f * u, 12.0f * u)
            lineTo(20.8f * u, 14.4f * u)
            lineTo(19.8f * u, 16.8f * u)
        }
        drawPath(leftWave, color = tint, style = stroke)
        drawPath(rightWave, color = tint, style = stroke)
    }
}

/** Minimal speech-bubble outline icon matching Claude Recents drawer items. */
@Composable
fun MidoChatOutlineBubbleIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextSecondary,
    iconSize: Dp = 17.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bubble = Path().apply {
            moveTo(12f * u, 4.2f * u)
            cubicTo(16.9f * u, 4.2f * u, 20.2f * u, 7.3f * u, 20.2f * u, 11.4f * u)
            cubicTo(20.2f * u, 15.5f * u, 16.9f * u, 18.6f * u, 12f * u, 18.6f * u)
            lineTo(8.5f * u, 18.6f * u)
            lineTo(4.9f * u, 19.8f * u)
            lineTo(5.9f * u, 16.5f * u)
            cubicTo(4.4f * u, 15.1f * u, 3.8f * u, 13.3f * u, 3.8f * u, 11.4f * u)
            cubicTo(3.8f * u, 7.3f * u, 7.1f * u, 4.2f * u, 12f * u, 4.2f * u)
            close()
        }
        drawPath(bubble, color = tint, style = stroke)
    }
}

/** Clean box-with-up-arrow share/save icon matching Claude action bars & artifact cards. */
@Composable
fun MidoShareUpIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextSecondary,
    iconSize: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tray = Path().apply {
            moveTo(5.0f * u, 13.5f * u)
            lineTo(5.0f * u, 18.2f * u)
            quadraticTo(5.0f * u, 19.8f * u, 6.6f * u, 19.8f * u)
            lineTo(17.4f * u, 19.8f * u)
            quadraticTo(19.0f * u, 19.8f * u, 19.0f * u, 18.2f * u)
            lineTo(19.0f * u, 13.5f * u)
        }
        drawPath(tray, color = tint, style = stroke)
        drawLine(tint, Offset(12f * u, 15.2f * u), Offset(12f * u, 4.8f * u), strokeWidth = 1.75f * u, cap = StrokeCap.Round)
        val tip = Path().apply {
            moveTo(8.2f * u, 8.5f * u)
            lineTo(12f * u, 4.6f * u)
            lineTo(15.8f * u, 8.5f * u)
        }
        drawPath(tip, color = tint, style = stroke)
    }
}

/** Clean double-square copy outline icon matching Claude action row. */
@Composable
fun MidoCopyDualIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextSecondary,
    iconSize: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(8.5f * u, 8.5f * u),
            size = Size(11.0f * u, 11.0f * u),
            cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
            style = stroke
        )
        val backSquare = Path().apply {
            moveTo(15.5f * u, 6.8f * u)
            lineTo(15.5f * u, 5.8f * u)
            quadraticTo(15.5f * u, 4.5f * u, 14.2f * u, 4.5f * u)
            lineTo(5.8f * u, 4.5f * u)
            quadraticTo(4.5f * u, 4.5f * u, 4.5f * u, 5.8f * u)
            lineTo(4.5f * u, 14.2f * u)
            quadraticTo(4.5f * u, 15.5f * u, 5.8f * u, 15.5f * u)
            lineTo(6.8f * u, 15.5f * u)
        }
        drawPath(backSquare, color = tint, style = stroke)
    }
}

/** Minimal triangle play outline icon matching Claude action row. */
@Composable
fun MidoPlayOutlineIcon(
    modifier: Modifier = Modifier,
    tint: Color = MidoColors.TextSecondary,
    iconSize: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tri = Path().apply {
            moveTo(7.4f * u, 5.4f * u)
            lineTo(18.6f * u, 12.0f * u)
            lineTo(7.4f * u, 18.6f * u)
            close()
        }
        drawPath(tri, color = tint, style = stroke)
    }
}
