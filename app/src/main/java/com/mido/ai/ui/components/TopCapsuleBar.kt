package com.mido.ai.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface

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
    val strings = LocalAppStrings.current
    val appLayoutDir = LocalLayoutDirection.current
    var menuExpanded by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Circular Liquid Glass Menu Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidGlassSurface(CircleShape)
                    .liquidGlassClickable(CircleShape, onClick = onMenuClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = strings.menuDesc,
                    tint = MidoColors.TextPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Model Selector Liquid Glass Capsule
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .widthIn(max = 225.dp)
                    .liquidGlassSurface(RoundedCornerShape(22.dp))
                    .liquidGlassClickable(RoundedCornerShape(22.dp), onClick = onModelClick)
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isStreaming) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MidoColors.PurpleAccent)
                        )
                    }
                    Text(
                        text = modelLabel,
                        color = MidoColors.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = reasoningLabel,
                        color = MidoColors.TextSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Right: Combined New Chat (Chat Bubble + '+') + More Liquid Glass Capsule
            Box {
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .liquidGlassSurface(RoundedCornerShape(22.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .liquidGlassClickable(CircleShape, onClick = onNewChatClick),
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
                                .liquidGlassClickable(CircleShape) { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = strings.moreDesc,
                                tint = MidoColors.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDir) {
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(Color(0xFF19191F))
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.menuSettingsKeys, color = MidoColors.TextPrimary) },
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
                                text = { Text(strings.menuExportChat, color = MidoColors.TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Share, null, tint = MidoColors.TextPrimary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExportChat()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.menuNewChat, color = MidoColors.TextPrimary) },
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
                            text = { Text(strings.menuAboutApp, color = MidoColors.TextPrimary) },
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
