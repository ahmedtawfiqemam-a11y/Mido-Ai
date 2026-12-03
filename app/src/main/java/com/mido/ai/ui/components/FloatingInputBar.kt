package com.mido.ai.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.util.PendingAttachment
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingInputBar(
    text: String,
    pendingAttachment: PendingAttachment?,
    isProcessingAttachment: Boolean,
    isStreaming: Boolean,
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MidoColors.InputSurface,
            border = BorderStroke(1.dp, MidoColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (isProcessingAttachment) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidoColors.SurfaceCard)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MidoColors.PurpleAccent
                        )
                        Text(
                            text = "جاري تجهيز وتحليل المرفق...",
                            color = MidoColors.TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                } else if (pendingAttachment != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MidoColors.SurfaceCard,
                        border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (pendingAttachment.localImagePath != null) {
                                AsyncImage(
                                    model = File(pendingAttachment.localImagePath),
                                    contentDescription = pendingAttachment.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = MidoColors.PurpleAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = pendingAttachment.displayName,
                                color = MidoColors.TextPrimary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(MidoColors.CapsuleSurface)
                                    .clickable(onClick = onRemoveAttachment),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "إزالة المرفق",
                                    tint = MidoColors.TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // Voice recording / transcribing bar
                if (isRecordingVoice || isTranscribing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidoColors.SurfaceCard)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isTranscribing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MidoColors.PurpleAccent
                                )
                                Text(
                                    text = "جاري تحويل الصوت عبر Groq Whisper...",
                                    color = MidoColors.TextPrimary,
                                    fontSize = 13.sp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MidoColors.PurpleAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "جاري التسجيل... اضغط ✓ للتحويل",
                                    color = MidoColors.TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        if (isRecordingVoice) {
                            Text(
                                text = "إلغاء",
                                color = MidoColors.ErrorRed,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onCancelVoice)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Arabic RTL Text Input area with Copy/Paste Rich Image Support
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 34.dp, max = 140.dp)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (textFieldState.text.isEmpty()) {
                            Text(
                                text = "اسأل Mido-Ai أو الصق صورة هنا...",
                                color = MidoColors.TextSecondary,
                                fontSize = 16.sp
                            )
                        }
                        BasicTextField(
                            state = textFieldState,
                            textStyle = LocalTextStyle.current.copy(
                                color = MidoColors.TextPrimary,
                                fontSize = 16.sp,
                                lineHeight = 24.sp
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .contentReceiver(receiveContentListener)
                        )
                    }
                }

                // Bottom Action Row (+ on left, Mic & Purple Send on right)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isStreaming && !isProcessingAttachment, onClick = onAttachClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "إرفاق صورة أو فيديو أو ملف",
                                tint = if (isStreaming || isProcessingAttachment) MidoColors.TextSecondary else MidoColors.TextPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isStreaming && !isTranscribing, onClick = onMicClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRecordingVoice) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = "تسجيل صوتي",
                                tint = if (isRecordingVoice) MidoColors.PurpleAccent else MidoColors.TextPrimary,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        val actionBg = when {
                            isStreaming || isRecordingVoice || canSend -> MidoColors.PurpleAccent
                            else -> MidoColors.PurpleDim
                        }
                        val actionEnabled = isStreaming || isRecordingVoice || canSend

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(actionBg)
                                .clickable(enabled = actionEnabled) {
                                    if (isRecordingVoice) {
                                        onMicClick()
                                    } else {
                                        onSendOrStopClick()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isStreaming -> Icons.Rounded.Stop
                                    isRecordingVoice -> Icons.Rounded.Check
                                    else -> Icons.Rounded.ArrowUpward
                                },
                                contentDescription = if (isStreaming) "إيقاف" else "إرسال",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
