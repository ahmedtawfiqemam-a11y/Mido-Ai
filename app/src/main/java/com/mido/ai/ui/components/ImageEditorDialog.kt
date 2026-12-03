package com.mido.ai.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.LocalHapticGlassEnabled
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.ui.theme.performMidoHapticConfirm
import com.mido.ai.ui.theme.performMidoHapticTick
import com.mido.ai.util.AttachmentHelper
import com.mido.ai.util.ImagePinComment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class StudioMode { VIEW, PINS, CROP }

@Composable
fun ImageEditorDialog(
    imagePath: String,
    initialPins: List<ImagePinComment> = emptyList(),
    startInViewOnly: Boolean = false,
    onApplyEditedImage: (editedPath: String, pins: List<ImagePinComment>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val view = LocalView.current
    val hapticEnabled = LocalHapticGlassEnabled.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var studioMode by remember(startInViewOnly) {
        mutableStateOf(if (startInViewOnly) StudioMode.VIEW else StudioMode.PINS)
    }
    var rotationDeg by remember { mutableIntStateOf(0) }
    var cropLeft by remember { mutableFloatStateOf(0f) }
    var cropTop by remember { mutableFloatStateOf(0f) }
    var cropRight by remember { mutableFloatStateOf(1f) }
    var cropBottom by remember { mutableFloatStateOf(1f) }

    val pins = remember {
        mutableStateListOf<ImagePinComment>().apply { addAll(initialPins) }
    }
    var selectedPinIndex by remember {
        mutableIntStateOf(if (initialPins.isNotEmpty()) 0 else -1)
    }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    // Zoom/pan for View mode
    var viewScale by remember { mutableFloatStateOf(1f) }
    var viewOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(imagePath, rotationDeg, cropLeft, cropTop, cropRight, cropBottom, studioMode) {
        val loaded = withContext(Dispatchers.IO) {
            val raw = BitmapFactory.decodeFile(imagePath) ?: return@withContext null
            val rotated = if (rotationDeg % 360 != 0) {
                val m = Matrix().apply { postRotate((rotationDeg % 360).toFloat()) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }
            if (studioMode == StudioMode.CROP) {
                rotated
            } else {
                val l = (cropLeft.coerceIn(0f, 0.95f) * rotated.width).toInt()
                val t = (cropTop.coerceIn(0f, 0.95f) * rotated.height).toInt()
                val r = (cropRight.coerceIn(cropLeft + 0.05f, 1f) * rotated.width).toInt()
                val b = (cropBottom.coerceIn(cropTop + 0.05f, 1f) * rotated.height).toInt()
                val cw = (r - l).coerceAtLeast(16)
                val ch = (b - t).coerceAtLeast(16)
                if (l > 0 || t > 0 || cw < rotated.width || ch < rotated.height) {
                    Bitmap.createBitmap(rotated, l, t, cw, ch).also {
                        if (it !== rotated) rotated.recycle()
                    }
                } else {
                    rotated
                }
            }
        }
        val old = previewBitmap
        previewBitmap = loaded
        if (old != null && old !== loaded) {
            old.recycle()
        }
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val accent = MidoColors.PurpleAccent
        val onAccent = MidoColors.OnAccent

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF07070A))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Studio Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1D1D24), baseAlpha = 0.86f)
                        .liquidGlassClickable(CircleShape, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeDesc, tint = Color.White, modifier = Modifier.size(19.dp))
                }

                if (studioMode == StudioMode.VIEW) {
                    Row(
                        modifier = Modifier
                            .liquidGlassSurface(CircleShape, tintColor = accent.copy(alpha = 0.25f), accentColor = accent, selected = true)
                            .liquidGlassClickable(CircleShape) {
                                viewScale = 1f
                                viewOffset = Offset.Zero
                                studioMode = StudioMode.PINS
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            text = strings.imageViewerEditBtn,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1A1A22), baseAlpha = 0.9f)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        StudioTabChip(
                            selected = studioMode == StudioMode.PINS,
                            label = strings.imageEditorPinTab,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { studioMode = StudioMode.PINS }
                        )
                        StudioTabChip(
                            selected = studioMode == StudioMode.CROP,
                            label = strings.imageEditorCropTab,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { studioMode = StudioMode.CROP }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .background(accent, CircleShape)
                            .liquidGlassClickable(CircleShape, enabled = !isSaving) {
                                if (isSaving) return@liquidGlassClickable
                                isSaving = true
                                val pinsSnapshot = pins.toList()
                                val accentInt = accent.toArgb()
                                val onAccentInt = onAccent.toArgb()
                                scope.launch {
                                    val savedPath = withContext(Dispatchers.IO) {
                                        AttachmentHelper.renderEditedAndPinnedImage(
                                            context = context,
                                            sourcePath = imagePath,
                                            cropLeft = cropLeft,
                                            cropTop = cropTop,
                                            cropRight = cropRight,
                                            cropBottom = cropBottom,
                                            rotationDegrees = rotationDeg,
                                            pins = pinsSnapshot,
                                            accentArgb = accentInt,
                                            onAccentArgb = onAccentInt
                                        )
                                    }
                                    isSaving = false
                                    if (savedPath != null) {
                                        performMidoHapticConfirm(view, hapticEnabled)
                                        onApplyEditedImage(savedPath, pinsSnapshot)
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = onAccent
                            )
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = onAccent, modifier = Modifier.size(17.dp))
                            Text(
                                text = strings.imageEditorApplyBtn,
                                color = onAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Center Interactive Image Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .onSizeChanged { canvasSize = it },
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp == null) {
                    CircularProgressIndicator(color = accent)
                } else {
                    val containerW = canvasSize.width.toFloat().coerceAtLeast(1f)
                    val containerH = canvasSize.height.toFloat().coerceAtLeast(1f)
                    val fitScale = minOf(containerW / bmp.width.toFloat(), containerH / bmp.height.toFloat())
                    val drawW = bmp.width.toFloat() * fitScale
                    val drawH = bmp.height.toFloat() * fitScale
                    val drawLeft = (containerW - drawW) / 2f
                    val drawTop = (containerH - drawH) / 2f

                    val canvasModifier = when (studioMode) {
                        StudioMode.VIEW -> Modifier.pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (viewScale * zoom).coerceIn(1f, 4.5f)
                                viewScale = nextScale
                                viewOffset = if (nextScale <= 1.02f) Offset.Zero else viewOffset + pan
                            }
                        }

                        StudioMode.PINS -> Modifier.pointerInput(drawLeft, drawTop, drawW, drawH) {
                            detectTapGestures { tap ->
                                val insideX = tap.x in drawLeft..(drawLeft + drawW)
                                val insideY = tap.y in drawTop..(drawTop + drawH)
                                if (insideX && insideY) {
                                    val nx = ((tap.x - drawLeft) / drawW).coerceIn(0.03f, 0.97f)
                                    val ny = ((tap.y - drawTop) / drawH).coerceIn(0.03f, 0.97f)
                                    pins.add(ImagePinComment(pins.size + 1, nx, ny, ""))
                                    selectedPinIndex = pins.lastIndex
                                    performMidoHapticTick(view, hapticEnabled)
                                }
                            }
                        }

                        StudioMode.CROP -> Modifier
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(canvasModifier)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (studioMode == StudioMode.VIEW) {
                                        scaleX = viewScale
                                        scaleY = viewScale
                                        translationX = viewOffset.x
                                        translationY = viewOffset.y
                                    }
                                }
                        )

                        // Interactive Numbered Pin Markers in PIN Mode
                        if (studioMode == StudioMode.PINS && canvasSize.width > 0) {
                            val badgePx = with(density) { 15.dp.toPx() }
                            pins.forEachIndexed { idx, pin ->
                                val px = drawLeft + pin.xNorm * drawW
                                val py = drawTop + pin.yNorm * drawH
                                val isSelected = idx == selectedPinIndex
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (px - badgePx).roundToInt(),
                                                (py - badgePx).roundToInt()
                                            )
                                        }
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.8.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.85f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            selectedPinIndex = idx
                                            performMidoHapticTick(view, hapticEnabled)
                                        }
                                        .pointerInput(idx, drawW, drawH) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    selectedPinIndex = idx
                                                    performMidoHapticTick(view, hapticEnabled)
                                                }
                                            ) { change, drag ->
                                                change.consume()
                                                val p = pins.getOrNull(idx) ?: return@detectDragGestures
                                                val nx = (p.xNorm + drag.x / drawW).coerceIn(0.03f, 0.97f)
                                                val ny = (p.yNorm + drag.y / drawH).coerceIn(0.03f, 0.97f)
                                                pins[idx] = p.copy(xNorm = nx, yNorm = ny)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = onAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Interactive Draggable Crop Frame in CROP Mode
                        if (studioMode == StudioMode.CROP && canvasSize.width > 0) {
                            var activeHandle by remember { mutableIntStateOf(-1) }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(drawLeft, drawTop, drawW, drawH) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val cl = drawLeft + cropLeft * drawW
                                                val ct = drawTop + cropTop * drawH
                                                val cr = drawLeft + cropRight * drawW
                                                val cb = drawTop + cropBottom * drawH
                                                val tol = with(density) { 36.dp.toPx() }
                                                activeHandle = when {
                                                    abs(start.x - cl) < tol && abs(start.y - ct) < tol -> 0 // Top-Left
                                                    abs(start.x - cr) < tol && abs(start.y - ct) < tol -> 1 // Top-Right
                                                    abs(start.x - cl) < tol && abs(start.y - cb) < tol -> 2 // Bottom-Left
                                                    abs(start.x - cr) < tol && abs(start.y - cb) < tol -> 3 // Bottom-Right
                                                    start.x in cl..cr && start.y in ct..cb -> 4 // Move whole box
                                                    else -> -1
                                                }
                                            },
                                            onDragEnd = { activeHandle = -1 },
                                            onDragCancel = { activeHandle = -1 },
                                            onDrag = { change, drag ->
                                                change.consume()
                                                val dx = drag.x / drawW
                                                val dy = drag.y / drawH
                                                when (activeHandle) {
                                                    0 -> {
                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - 0.16f)
                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - 0.16f)
                                                    }
                                                    1 -> {
                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + 0.16f, 1f)
                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - 0.16f)
                                                    }
                                                    2 -> {
                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - 0.16f)
                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + 0.16f, 1f)
                                                    }
                                                    3 -> {
                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + 0.16f, 1f)
                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + 0.16f, 1f)
                                                    }
                                                    4 -> {
                                                        val w = cropRight - cropLeft
                                                        val h = cropBottom - cropTop
                                                        val nl = (cropLeft + dx).coerceIn(0f, 1f - w)
                                                        val nt = (cropTop + dy).coerceIn(0f, 1f - h)
                                                        cropLeft = nl
                                                        cropRight = nl + w
                                                        cropTop = nt
                                                        cropBottom = nt + h
                                                    }
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val rect = Rect(
                                    left = drawLeft + cropLeft * drawW,
                                    top = drawTop + cropTop * drawH,
                                    right = drawLeft + cropRight * drawW,
                                    bottom = drawTop + cropBottom * drawH
                                )
                                val dim = Color.Black.copy(alpha = 0.56f)
                                drawRect(dim, Offset(drawLeft, drawTop), Size(drawW, (rect.top - drawTop).coerceAtLeast(0f)))
                                drawRect(dim, Offset(drawLeft, rect.bottom), Size(drawW, (drawTop + drawH - rect.bottom).coerceAtLeast(0f)))
                                drawRect(dim, Offset(drawLeft, rect.top), Size((rect.left - drawLeft).coerceAtLeast(0f), rect.height))
                                drawRect(dim, Offset(rect.right, rect.top), Size((drawLeft + drawW - rect.right).coerceAtLeast(0f), rect.height))

                                drawRect(
                                    color = accent,
                                    topLeft = rect.topLeft,
                                    size = rect.size,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                // Rule-of-thirds grid lines
                                val thirdW = rect.width / 3f
                                val thirdH = rect.height / 3f
                                drawLine(Color.White.copy(alpha = 0.3f), Offset(rect.left + thirdW, rect.top), Offset(rect.left + thirdW, rect.bottom), 1.dp.toPx())
                                drawLine(Color.White.copy(alpha = 0.3f), Offset(rect.left + 2 * thirdW, rect.top), Offset(rect.left + 2 * thirdW, rect.bottom), 1.dp.toPx())
                                drawLine(Color.White.copy(alpha = 0.3f), Offset(rect.left, rect.top + thirdH), Offset(rect.right, rect.top + thirdH), 1.dp.toPx())
                                drawLine(Color.White.copy(alpha = 0.3f), Offset(rect.left, rect.top + 2 * thirdH), Offset(rect.right, rect.top + 2 * thirdH), 1.dp.toPx())

                                // 4 Crisp Corner Handles
                                val hr = 7.dp.toPx()
                                listOf(rect.topLeft, rect.topRight, rect.bottomLeft, rect.bottomRight).forEach { pt ->
                                    drawCircle(Color.White, radius = hr, center = pt)
                                    drawCircle(accent, radius = hr - 2.dp.toPx(), center = pt)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Studio Controls Panel
            if (studioMode == StudioMode.PINS) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131319))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pins.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = strings.imageEditorPinHint,
                                color = Color(0xFFA0A0AC),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            itemsIndexed(pins) { idx, pin ->
                                val selected = idx == selectedPinIndex
                                Row(
                                    modifier = Modifier
                                        .liquidGlassSurface(
                                            CircleShape,
                                            tintColor = if (selected) accent.copy(alpha = 0.28f) else Color(0xFF202028),
                                            accentColor = accent,
                                            selected = selected
                                        )
                                        .liquidGlassClickable(CircleShape) { selectedPinIndex = idx }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${idx + 1}", color = onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = pin.comment.ifBlank { "#${idx + 1}" },
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(88.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.imageEditorDeletePinDesc,
                                        tint = MidoColors.ErrorRed,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .liquidGlassClickable(CircleShape) {
                                                pins.removeAt(idx)
                                                pins.forEachIndexed { nIdx, item ->
                                                    pins[nIdx] = item.copy(number = nIdx + 1)
                                                }
                                                selectedPinIndex = pins.lastIndex.coerceAtMost(idx)
                                            }
                                    )
                                }
                            }
                        }

                        val activePin = pins.getOrNull(selectedPinIndex)
                        if (activePin != null) {
                            OutlinedTextField(
                                value = activePin.comment,
                                onValueChange = { updated ->
                                    pins[selectedPinIndex] = activePin.copy(comment = updated)
                                },
                                label = { Text(strings.imageEditorCommentLabel(selectedPinIndex + 1), fontSize = 12.sp) },
                                placeholder = { Text(strings.imageEditorCommentPlaceholder, fontSize = 13.sp, color = Color(0xFF7D7D88)) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = Color(0xFF2D2D38),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = Color(0xFF1A1A22),
                                    unfocusedContainerColor = Color(0xFF1A1A22)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else if (studioMode == StudioMode.CROP) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131319))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CropToolPill(
                        icon = Icons.Rounded.RotateRight,
                        label = strings.imageEditorRotateBtn,
                        onClick = {
                            rotationDeg = (rotationDeg + 90) % 360
                            cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                        }
                    )
                    CropRatioPill(strings.imageEditorRatioFree) {
                        cropLeft = 0.05f; cropTop = 0.05f; cropRight = 0.95f; cropBottom = 0.95f
                    }
                    CropRatioPill("1:1") {
                        cropLeft = 0.15f; cropTop = 0.15f; cropRight = 0.85f; cropBottom = 0.85f
                    }
                    CropRatioPill("16:9") {
                        cropLeft = 0.04f; cropTop = 0.22f; cropRight = 0.96f; cropBottom = 0.78f
                    }
                    CropToolPill(
                        icon = Icons.Rounded.Refresh,
                        label = strings.imageEditorResetCropBtn,
                        onClick = {
                            rotationDeg = 0
                            cropLeft = 0f; cropTop = 0f; cropRight = 1f; cropBottom = 1f
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTabChip(
    selected: Boolean,
    label: String,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) accent else Color.Transparent)
            .liquidGlassClickable(CircleShape, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else Color(0xFFB4B4C0),
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun CropToolPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF21212B), baseAlpha = 0.9f)
            .liquidGlassClickable(CircleShape, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontSize = 11.5.sp)
    }
}

@Composable
private fun CropRatioPill(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF21212B), baseAlpha = 0.9f)
            .liquidGlassClickable(CircleShape, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}
