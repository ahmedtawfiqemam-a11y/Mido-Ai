package com.mido.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.ui.theme.MidoColors

@Composable
fun TopCapsuleBar(
    modelLabel: String,
    reasoningLabel: String,
    isStreaming: Boolean,
    hasMessages: Boolean,
    onMenuClick: () -> Unit,
    onModelClick: () -> Unit,
    onNewChatClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onExportChat: () -> Unit,
    onClearChat: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    // Keep exact visual capsule arrangement matching user's reference screenshot
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Circular Menu Button
            Surface(
                shape = CircleShape,
                color = MidoColors.CapsuleSurface,
                border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMenuClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "القائمة",
                        tint = MidoColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Model Selector Capsule (matching "K2.8 Preview مرتفع" style)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MidoColors.CapsuleSurface,
                border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                modifier = Modifier
                    .height(44.dp)
                    .widthIn(max = 215.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onModelClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isStreaming) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MidoColors.PurpleAccent)
                        )
                    }
                    Text(
                        text = modelLabel,
                        color = MidoColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = reasoningLabel,
                        color = MidoColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Right: Combined New Chat + More Capsule
            Box {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MidoColors.CapsuleSurface,
                    border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onNewChatClick),
                            contentAlignment = Alignment.Center
                        ) {
                            MidoNewChatIcon(
                                tint = MidoColors.TextPrimary,
                                iconSize = 19.dp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "المزيد",
                                tint = MidoColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(MidoColors.SurfaceCard)
                    ) {
                        DropdownMenuItem(
                            text = { Text("الإعدادات والمفاتيح", color = MidoColors.TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Settings, null, tint = MidoColors.TextPrimary)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenSettings()
                            }
                        )
                        if (hasMessages) {
                            DropdownMenuItem(
                                text = { Text("تصدير المحادثة", color = MidoColors.TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Share, null, tint = MidoColors.TextPrimary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExportChat()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("بدء محادثة جديدة", color = MidoColors.TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = MidoColors.ErrorRed)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onClearChat()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("حول Mido-Ai", color = MidoColors.TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Info, null, tint = MidoColors.PurpleAccent)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenAbout()
                            }
                        )
                    }
                }
            }
        }
    }
}
