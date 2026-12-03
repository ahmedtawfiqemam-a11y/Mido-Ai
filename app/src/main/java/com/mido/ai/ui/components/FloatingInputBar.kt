package com.mido.ai.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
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
    onRemoveAttachment: () -> Unit,
    onMicClick: () -> Unit,
    onCancelVoice: () -> Unit,
    onSendOrStopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val textFieldState = rememberTextFieldState(initialText = text)
    val canSend = textFieldState.text.isNotBlank() || pendingAttachment != null
    val latestText by rememberUpdatedState(text)
    val latestOnTextChange by rememberUpdatedState(onTextChange)
    val latestOnPasteImageUri by rememberUpdatedState(onPasteImageUri)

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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MidoColors.OledBlack.copy(alpha = 0.85f), MidoColors.OledBlack)
                )
            )
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    tintColor = Color(0xFF17171D),
                    accentColor = if (isSearchingWeb) MidoColors.PurpleAccent else Color.White.copy(alpha = 0.25f),
                    baseAlpha = 0.80f
                )
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            // Attachment Preview / Status Strip
            if (isProcessingAttachment) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = Color(0xFF1E1E26))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = MidoColors.PurpleAccent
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
                        .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = Color(0xFF1F1F28))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pendingAttachment.localImagePath != null) {
                        AsyncImage(
                            model = File(pendingAttachment.localImagePath),
                            contentDescription = pendingAttachment.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MidoColors.PurpleAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = pendingAttachment.displayName,
                        color = MidoColors.TextPrimary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF2B2B36))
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
                            tintColor = Color(0xFF1C1629),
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
                                color = MidoColors.PurpleAccent
                            )
                            Text(
                                text = strings.transcribingHint,
                                color = MidoColors.TextPrimary,
                                fontSize = 12.5.sp
                            )
                        } else {
                            MidoVoiceWaveIcon(
                                tint = MidoColors.PurpleAccent.copy(alpha = pulseAlpha),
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

            // Clean Text Input with fixed decorator
            BasicTextField(
                state = textFieldState,
                textStyle = LocalTextStyle.current.copy(
                    color = MidoColors.TextPrimary,
                    fontSize = 14.5.sp,
                    lineHeight = 21.5.sp,
                    textDirection = TextDirection.Content
                ),
                cursorBrush = SolidColor(MidoColors.PurpleAccent),
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = 1,
                    maxHeightInLines = 6
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Default
                ),
                onKeyboardAction = { performDefaultAction ->
                    performDefaultAction()
                },
                decorator = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 30.dp, max = 132.dp)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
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
                    .contentReceiver(receiveContentListener)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Clutter-free Bottom Action Row: ONLY '+' Glass Attach Orb & Morphing Voice/Send Orb
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .liquidGlassSurface(
                            shape = CircleShape,
                            tintColor = Color(0xFF23232C),
                            baseAlpha = 0.78f
                        )
                        .liquidGlassClickable(
                            shape = CircleShape,
                            enabled = !isStreaming && !isProcessingAttachment,
                            onClick = onAttachClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    MidoPlusModernIcon(
                        tint = if (isStreaming || isProcessingAttachment) MidoColors.TextSecondary else MidoColors.TextPrimary,
                        iconSize = 19.dp
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                val orbMode = when {
                    isStreaming -> 1
                    isRecordingVoice -> 2
                    canSend -> 3
                    else -> 0
                }

                AnimatedContent(
                    targetState = orbMode,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f)) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.85f))
                    },
                    label = "composerOrb"
                ) { state ->
                    when (state) {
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
                                        onClick = onSendOrStopClick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = strings.stopDesc,
                                    tint = Color.White,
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
                                        tintColor = Color(0xFF2B1C45),
                                        accentColor = MidoColors.PurpleAccent,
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
                                    tint = Color.White,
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
                                            listOf(Color(0xFFC084FC), MidoColors.PurpleAccent, Color(0xFF7E22CE))
                                        ),
                                        shape = CircleShape
                                    )
                                    .liquidGlassClickable(
                                        shape = CircleShape,
                                        accentGlow = Color.White,
                                        onClick = onSendOrStopClick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                MidoSendAeroIcon(
                                    tint = Color.White,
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
                                        tintColor = Color(0xFF282834),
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
                                    tint = Color.White,
                                    iconSize = 19.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
