package com.mido.ai.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.data.local.MessageEntity
import com.mido.ai.ui.theme.MidoColors
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun MessageBubble(
    message: MessageEntity,
    isLastAssistant: Boolean,
    isStreamingThis: Boolean,
    isSpeakingThis: Boolean,
    onToggleSpeak: () -> Unit,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (message.role == "user") {
        UserMessageItem(message = message, modifier = modifier)
    } else {
        AssistantMessageItem(
            message = message,
            isLastAssistant = isLastAssistant,
            isStreamingThis = isStreamingThis,
            isSpeakingThis = isSpeakingThis,
            onToggleSpeak = onToggleSpeak,
            onRegenerate = onRegenerate,
            modifier = modifier
        )
    }
}

@Composable
private fun UserMessageItem(message: MessageEntity, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MidoColors.UserBubble,
            border = BorderStroke(1.dp, MidoColors.BorderSubtle),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!message.imagePath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(message.imagePath),
                        contentDescription = "صورة مرفقة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                if (!message.attachmentName.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MidoColors.SurfaceCard)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MidoColors.PurpleAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = message.attachmentName,
                            color = MidoColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                if (message.content.isNotBlank()) {
                    Text(
                        text = message.content,
                        color = MidoColors.TextPrimary,
                        fontSize = 15.5.sp,
                        lineHeight = 23.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantMessageItem(
    message: MessageEntity,
    isLastAssistant: Boolean,
    isStreamingThis: Boolean,
    isSpeakingThis: Boolean,
    onToggleSpeak: () -> Unit,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var showThinking by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // AI Header Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MidoColors.PurpleAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MidoColors.PurpleAccent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = "Mido-Ai",
                color = MidoColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (message.modelUsed.isNotBlank()) {
                Text(
                    text = message.modelUsed,
                    color = MidoColors.TextSecondary,
                    fontSize = 11.5.sp
                )
            }
            if (isStreamingThis) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 1.8.dp,
                    color = MidoColors.PurpleAccent
                )
            }
        }

        // Collapsible Reasoning/Thinking Block
        if (message.thinking.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MidoColors.SurfaceCard,
                border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showThinking = !showThinking }
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = MidoColors.PurpleAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isStreamingThis && message.content.isEmpty()) "جاري التفكير..." else "تفكير النموذج",
                                color = MidoColors.TextSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Icon(
                            imageVector = if (showThinking) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MidoColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AnimatedVisibility(visible = showThinking) {
                        Text(
                            text = message.thinking,
                            color = MidoColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Main Response Body
        if (message.content.isBlank() && isStreamingThis) {
            Text(
                text = "جاري الكتابة...",
                color = MidoColors.TextSecondary,
                fontSize = 14.5.sp
            )
        } else if (message.content.isNotBlank()) {
            MarkdownText(
                markdown = message.content,
                textColor = if (message.isError) MidoColors.ErrorRed else MidoColors.TextPrimary
            )
        }

        // Bottom Actions Row (Copy / Speak / Regenerate)
        if (!isStreamingThis && message.content.isNotBlank()) {
            Row(
                modifier = Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(message.content))
                            copied = true
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "نسخ",
                        tint = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (copied) "تم النسخ" else "نسخ",
                        color = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleSpeak)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isSpeakingThis) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "قراءة صوتية",
                        tint = if (isSpeakingThis) MidoColors.PurpleAccent else MidoColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isSpeakingThis) "إيقاف" else "استماع",
                        color = if (isSpeakingThis) MidoColors.PurpleAccent else MidoColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                if (isLastAssistant) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRegenerate)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "إعادة التوليد",
                            tint = MidoColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "إعادة",
                            color = MidoColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
