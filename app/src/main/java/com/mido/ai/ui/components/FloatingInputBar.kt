package com.mido.ai.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.util.PendingAttachment
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingInputBar(
    text: String,
    pendingAttachment: PendingAttachment?,
    isProcessingAttachment: Boolean,
    isStreaming: Boolean,
    isSearchingWeb: Boolean,
    isRecordingVoice: Boolean,
    isTranscribing: Boolean,
    onTextChange: (String) -> Unit,
    onPasteImageUri: (Uri) -> Unit,
    onAttachClick: () -> Unit,
    onEditAttachmentClick: () -> Unit = {},
    onRemoveAttachment: () -> Unit,
    onMicClick: () -> Unit,
    onCancelVoice: () -> Unit,
    onSendOrStopClick: () -> Unit,
    onStopClick: () -> Unit = onSendOrStopClick,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val textFieldState = rememberTextFieldState(initialText = text)
    val canSend = textFieldState.text.isNotBlank() || pendingAttachment != null
    val latestText by rememberUpdatedState(text)
    val latestOnTextChange by rememberUpdatedState(onTextChange)
    val latestOnPasteImageUri by rememberUpdatedState(onPasteImageUri)
    var isFocused by remember { mutableStateOf(false) }

    val isExpanded = isFocused ||
        textFieldState.text.isNotEmpty() ||
        pendingAttachment != null ||
        isProcessingAttachment ||
        isRecordingVoice ||
        isTranscribing

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { current ->
            if (current != latestText) {
                latestOnTextChange(current)
            }
        }
    }

    LaunchedEffect(text) {
        if (textFieldState.text.toString() != text) {
            textFieldState.setTextAndPlaceCursorAtEnd(text)
        }
    }

    val receiveContentListener = remember {
        ReceiveContentListener { transferableContent ->
            if (!transferableContent.hasMediaType(MediaType.Image)) {
                transferableContent
            } else {
                transferableContent.consume { item ->
                    val uri = item.uri
                    if (uri != null) {
                        latestOnPasteImageUri(uri)
                        true
                    } else {
                        false
                    }
                }
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voicePulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    val fadeBg = MidoColors.ScaffoldBg
    val accent = MidoColors.PurpleAccent
    val onAccent = MidoColors.OnAccent
    val orbSecondaryBg = if (MidoColors.IsDarkTheme) Color(0xFF23232C) else Color(0xFFE4E4EE)
    val stripBg = if (MidoColors.IsDarkTheme) Color(0xFF1F1F28) else Color(0xFFECECF4)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, fadeBg.copy(alpha = 0.85f), fadeBg)
                )
            )
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .liquidGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    tintColor = MidoColors.GlassSurface,
                    accentColor = if (isSearchingWeb) accent else if (MidoColors.IsDarkTheme) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.12f),
                    baseAlpha = 0.86f
                )
                .padding(horizontal = if (isExpanded) 12.dp else 10.dp, vertical = if (isExpanded) 9.dp else 7.dp)
        ) {
            // Attachment Preview / Status Strip (clickable for Image Crop & Pin Mentions)
            if (isProcessingAttachment) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = stripBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                    Text(
                        text = strings.preparingAttachment,
                        color = MidoColors.TextPrimary,
                        fontSize = 12.5.sp
                    )
                }
            } else if (pendingAttachment != null) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = stripBg)
                        .then(
                            if (pendingAttachment.localImagePath != null) {
                                Modifier.clickable(onClick = onEditAttachmentClick)
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pendingAttachment.localImagePath != null) {
                        Box {
                            AsyncImage(
                                model = File(pendingAttachment.localImagePath),
                                contentDescription = pendingAttachment.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.imageViewerEditBtn,
                                    tint = onAccent,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = pendingAttachment.displayName,
                            color = MidoColors.TextPrimary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pendingAttachment.imagePins.isNotEmpty()) {
                            Text(
                                text = strings.imageEditorPinBadgeCount(pendingAttachment.imagePins.size),
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .liquidGlassSurface(CircleShape, tintColor = orbSecondaryBg)
                            .liquidGlassClickable(CircleShape, onClick = onRemoveAttachment),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.removeAttachmentDesc,
                            tint = MidoColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Voice recording / transcribing capsule
            if (isRecordingVoice || isTranscribing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .liquidGlassSurface(
                            RoundedCornerShape(16.dp),
                            tintColor = stripBg,
                            selected = true
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isTranscribing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = accent
                            )
                            Text(
                                text = strings.transcribingHint,
                                color = MidoColors.TextPrimary,
                                fontSize = 12.5.sp
                            )
                        } else {
                            MidoVoiceWaveIcon(
                                tint = accent.copy(alpha = pulseAlpha),
                                iconSize = 18.dp
                            )
                            Text(
                                text = strings.recordingHint,
                                color = MidoColors.TextPrimary,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                    if (isRecordingVoice) {
                        Text(
                            text = strings.cancel,
                            color = MidoColors.ErrorRed,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .liquidGlassClickable(RoundedCornerShape(10.dp), onClick = onCancelVoice)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Contract <-> Expand Adaptive Composer Layout (preserves exact BasicTextField & focus state!)
            Layout(
                modifier = Modifier.fillMaxWidth(),
                content = {
                    // [0] '+' Attach Orb
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .liquidGlassSurface(
                                shape = CircleShape,
                                tintColor = orbSecondaryBg,
                                baseAlpha = 0.84f
                            )
                            .liquidGlassClickable(
                                shape = CircleShape,
                                enabled = !isProcessingAttachment,
                                onClick = onAttachClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        MidoPlusModernIcon(
                            tint = if (isProcessingAttachment) MidoColors.TextSecondary else MidoColors.TextPrimary,
                            iconSize = 19.dp
                        )
                    }

                    // [1] Input Field (wrapped in Box to guarantee 1 measurable node continuously)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        BasicTextField(
                            state = textFieldState,
                            textStyle = LocalTextStyle.current.copy(
                                color = MidoColors.TextPrimary,
                                fontSize = 14.5.sp,
                                lineHeight = 21.5.sp,
                                textDirection = TextDirection.Content
                            ),
                            cursorBrush = SolidColor(accent),
                            lineLimits = TextFieldLineLimits.MultiLine(
                                minHeightInLines = 1,
                                maxHeightInLines = if (isExpanded) 6 else 1
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Default
                            ),
                            onKeyboardAction = { performDefaultAction -> performDefaultAction() },
                            decorator = { innerTextField ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 32.dp, max = 132.dp)
                                        .padding(horizontal = 6.dp, vertical = if (isExpanded) 4.dp else 2.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (textFieldState.text.isEmpty()) {
                                        Text(
                                            text = strings.askPlaceholder,
                                            color = MidoColors.TextSecondary,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isFocused = it.isFocused }
                                .contentReceiver(receiveContentListener)
                        )
                    }

                    // [2] Morphing Action Orb (wrapped in Box to guarantee 1 measurable node)
                    val orbMode = when {
                        isRecordingVoice -> 2
                        isStreaming && canSend -> 4
                        isStreaming -> 1
                        canSend -> 3
                        else -> 0
                    }

                    Box {
                        AnimatedContent(
                            targetState = orbMode,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f)) togetherWith
                                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.85f))
                            },
                            label = "composerOrb"
                        ) { state ->
                        when (state) {
                            4 -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .liquidGlassSurface(
                                                shape = CircleShape,
                                                tintColor = Color(0xFF3A1A26),
                                                accentColor = MidoColors.ErrorRed,
                                                selected = true
                                            )
                                            .liquidGlassClickable(
                                                shape = CircleShape,
                                                accentGlow = MidoColors.ErrorRed,
                                                onClick = onStopClick
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = strings.stopDesc,
                                            tint = MidoColors.ErrorRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(
                                                brush = Brush.linearGradient(
                                                    listOf(MidoColors.AccentGradientLight, accent, MidoColors.AccentGradientDark)
                                                ),
                                                shape = CircleShape
                                            )
                                            .liquidGlassClickable(
                                                shape = CircleShape,
                                                accentGlow = onAccent,
                                                onClick = onSendOrStopClick
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MidoSendAeroIcon(
                                            tint = onAccent,
                                            iconSize = 18.dp
                                        )
                                    }
                                }
                            }

                            1 -> {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .liquidGlassSurface(
                                            shape = CircleShape,
                                            tintColor = Color(0xFF3A1A26),
                                            accentColor = MidoColors.ErrorRed,
                                            selected = true
                                        )
                                        .liquidGlassClickable(
                                            shape = CircleShape,
                                            accentGlow = MidoColors.ErrorRed,
                                            onClick = onStopClick
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = strings.stopDesc,
                                        tint = MidoColors.ErrorRed,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            2 -> {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .liquidGlassSurface(
                                            shape = CircleShape,
                                            tintColor = accent.copy(alpha = 0.28f),
                                            accentColor = accent,
                                            selected = true
                                        )
                                        .liquidGlassClickable(
                                            shape = CircleShape,
                                            onClick = onMicClick
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = strings.voiceRecordDesc,
                                        tint = MidoColors.TextPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            3 -> {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            brush = Brush.linearGradient(
                                                listOf(MidoColors.AccentGradientLight, accent, MidoColors.AccentGradientDark)
                                            ),
                                            shape = CircleShape
                                        )
                                        .liquidGlassClickable(
                                            shape = CircleShape,
                                            accentGlow = onAccent,
                                            onClick = onSendOrStopClick
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MidoSendAeroIcon(
                                        tint = onAccent,
                                        iconSize = 18.dp
                                    )
                                }
                            }

                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .liquidGlassSurface(
                                            shape = CircleShape,
                                            tintColor = orbSecondaryBg,
                                            baseAlpha = 0.88f
                                        )
                                        .liquidGlassClickable(
                                            shape = CircleShape,
                                            enabled = !isTranscribing,
                                            onClick = onMicClick
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MidoVoiceWaveIcon(
                                        tint = MidoColors.TextPrimary,
                                        iconSize = 19.dp
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            ) { measurables, constraints ->
                if (measurables.size < 3) {
                    val loose = constraints.copy(minWidth = 0, minHeight = 0)
                    val placeables = measurables.map { it.measure(loose) }
                    val w = if (constraints.hasBoundedWidth) constraints.maxWidth else (placeables.maxOfOrNull { it.width } ?: 0)
                    val h = placeables.sumOf { it.height }
                    layout(w, h) {
                        var y = 0
                        placeables.forEach { p ->
                            p.placeRelative(0, y)
                            y += p.height
                        }
                    }
                } else {
                    val attachMeas = measurables[0]
                    val textMeas = measurables[1]
                    val actionMeas = measurables[2]

                    val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
                    val attachPlaceable = attachMeas.measure(childConstraints)
                    val actionPlaceable = actionMeas.measure(childConstraints)
                    val maxH = if (constraints.hasBoundedHeight) constraints.maxHeight else Constraints.Infinity

                    if (!isExpanded) {
                        val gapPx = 8.dp.roundToPx()
                        val textPlaceable = if (constraints.hasBoundedWidth) {
                            val safeMaxW = constraints.maxWidth.coerceAtLeast(1)
                            val textMaxW = (safeMaxW - attachPlaceable.width - actionPlaceable.width - gapPx * 2)
                                .coerceIn(1, safeMaxW)
                            textMeas.measure(
                                Constraints(minWidth = textMaxW, maxWidth = textMaxW, minHeight = 0, maxHeight = maxH)
                            )
                        } else {
                            textMeas.measure(
                                Constraints(minWidth = 0, maxWidth = Constraints.Infinity, minHeight = 0, maxHeight = maxH)
                            )
                        }
                        val totalWidth = if (constraints.hasBoundedWidth) {
                            constraints.maxWidth
                        } else {
                            attachPlaceable.width + gapPx * 2 + textPlaceable.width + actionPlaceable.width
                        }
                        val totalHeight = maxOf(attachPlaceable.height, actionPlaceable.height, textPlaceable.height)
                        layout(totalWidth, totalHeight) {
                            attachPlaceable.placeRelative(0, (totalHeight - attachPlaceable.height) / 2)
                            textPlaceable.placeRelative(attachPlaceable.width + gapPx, (totalHeight - textPlaceable.height) / 2)
                            actionPlaceable.placeRelative((totalWidth - actionPlaceable.width).coerceAtLeast(0), (totalHeight - actionPlaceable.height) / 2)
                        }
                    } else {
                        val rowGapPx = 6.dp.roundToPx()
                        val textPlaceable = if (constraints.hasBoundedWidth) {
                            val safeMaxW = constraints.maxWidth.coerceAtLeast(1)
                            textMeas.measure(
                                Constraints(minWidth = safeMaxW, maxWidth = safeMaxW, minHeight = 0, maxHeight = maxH)
                            )
                        } else {
                            textMeas.measure(
                                Constraints(minWidth = 0, maxWidth = Constraints.Infinity, minHeight = 0, maxHeight = maxH)
                            )
                        }
                        val totalWidth = if (constraints.hasBoundedWidth) {
                            constraints.maxWidth
                        } else {
                            maxOf(textPlaceable.width, attachPlaceable.width + actionPlaceable.width + rowGapPx)
                        }
                        val bottomHeight = maxOf(attachPlaceable.height, actionPlaceable.height)
                        val totalHeight = textPlaceable.height + rowGapPx + bottomHeight
                        layout(totalWidth, totalHeight) {
                            textPlaceable.placeRelative(0, 0)
                            attachPlaceable.placeRelative(
                                0,
                                textPlaceable.height + rowGapPx + (bottomHeight - attachPlaceable.height) / 2
                            )
                            actionPlaceable.placeRelative(
                                (totalWidth - actionPlaceable.width).coerceAtLeast(0),
                                textPlaceable.height + rowGapPx + (bottomHeight - actionPlaceable.height) / 2
                            )
                        }
                    }
                }
            }
        }
    }
}
