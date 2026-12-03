package com.mido.ai.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.data.local.MessageEntity
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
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
    onRunCode: ((language: String, code: String) -> Unit)? = null,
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
            onRunCode = onRunCode,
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
        Box(
            modifier = Modifier
                .widthIn(max = 315.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tintColor = MidoColors.UserBubble,
                    baseAlpha = 0.85f
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!message.imagePath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(message.imagePath),
                        contentDescription = null,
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
                            .background(Color(0xFF17171D))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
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
                        style = LocalTextStyle.current.copy(
                            color = MidoColors.TextPrimary,
                            fontSize = 15.5.sp,
                            lineHeight = 24.sp,
                            textDirection = TextDirection.Content
                        )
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
    onRunCode: ((language: String, code: String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val strings = LocalAppStrings.current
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
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Collapsible Reasoning/Thinking Liquid Glass Card (only shown if thinking exists or currently streaming thoughts)
        if (message.thinking.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        tintColor = Color(0xFF14141B),
                        baseAlpha = 0.78f
                    )
                    .liquidGlassClickable(RoundedCornerShape(16.dp)) { showThinking = !showThinking }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (isStreamingThis && message.content.isEmpty()) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.8.dp,
                                color = MidoColors.PurpleAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = MidoColors.PurpleAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isStreamingThis && message.content.isEmpty()) {
                                strings.thinkingInProgress
                            } else {
                                strings.modelThinkingHeader
                            },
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
                        style = LocalTextStyle.current.copy(
                            color = MidoColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            textDirection = TextDirection.Content
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        // Main Response Body
        if (message.content.isBlank() && isStreamingThis) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.8.dp,
                    color = MidoColors.PurpleAccent
                )
                Text(
                    text = strings.writingReply,
                    color = MidoColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else if (message.content.isNotBlank()) {
            MarkdownText(
                markdown = message.content,
                textColor = if (message.isError) MidoColors.ErrorRed else MidoColors.TextPrimary,
                onRunCode = onRunCode
            )
        }

        // Bottom Liquid Glass Action Chips (Copy / Listen / Retry)
        if (!isStreamingThis && message.content.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionGlassChip(
                    icon = {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = strings.copy,
                            tint = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = if (copied) strings.copied else strings.copy,
                    labelColor = if (copied) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                    onClick = {
                        clipboard.setText(AnnotatedString(message.content))
                        copied = true
                    }
                )

                ActionGlassChip(
                    icon = {
                        Icon(
                            imageVector = if (isSpeakingThis) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = strings.listen,
                            tint = if (isSpeakingThis) MidoColors.PurpleAccent else MidoColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = if (isSpeakingThis) strings.stopListen else strings.listen,
                    labelColor = if (isSpeakingThis) MidoColors.PurpleAccent else MidoColors.TextSecondary,
                    onClick = onToggleSpeak
                )

                if (isLastAssistant) {
                    ActionGlassChip(
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.regenerate,
                                tint = MidoColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = strings.regenerate,
                        labelColor = MidoColors.TextSecondary,
                        onClick = onRegenerate
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionGlassChip(
    icon: @Composable () -> Unit,
    label: String,
    labelColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .liquidGlassSurface(
                shape = RoundedCornerShape(12.dp),
                tintColor = Color(0xFF141418),
                baseAlpha = 0.65f,
                borderWidth = 0.75.dp
            )
            .liquidGlassClickable(RoundedCornerShape(12.dp), onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Text(
            text = label,
            color = labelColor,
            fontSize = 11.5.sp
        )
    }
}
