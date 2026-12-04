package com.mido.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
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
    val density = LocalDensity.current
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

            // Model Selector Liquid Glass Capsule (weighted so narrow screens never squeeze the right capsule)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDir) {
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
                                .padding(horizontal = 12.dp),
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
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Right: Combined New Chat + More Liquid Glass Capsule & Custom Rounded Liquid Glass Popover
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
                                .liquidGlassClickable(CircleShape) { menuExpanded = !menuExpanded },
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

                if (menuExpanded) {
                    val yOffsetPx = with(density) { 52.dp.roundToPx() }
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, yOffsetPx),
                        onDismissRequest = { menuExpanded = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides appLayoutDir) {
                            Column(
                                modifier = Modifier
                                    .width(206.dp)
                                    .liquidGlassSurface(
                                        shape = RoundedCornerShape(22.dp),
                                        tintColor = MidoColors.GlassPopoverBg,
                                        baseAlpha = 0.94f
                                    )
                                    .padding(vertical = 6.dp)
                            ) {
                                GlassMenuRow(
                                    label = strings.menuSettingsKeys,
                                    icon = { MidoGearIcon(tint = MidoColors.TextPrimary, iconSize = 18.dp) },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenSettings()
                                    }
                                )
                                if (hasMessages) {
                                    MenuGlassDivider()
                                    GlassMenuRow(
                                        label = strings.menuExportChat,
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Share,
                                                contentDescription = null,
                                                tint = MidoColors.TextPrimary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onExportChat()
                                        }
                                    )
                                    MenuGlassDivider()
                                    GlassMenuRow(
                                        label = strings.menuNewChat,
                                        icon = {
                                            MidoNewChatIcon(
                                                tint = MidoColors.PurpleAccent,
                                                iconSize = 18.dp
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onClearChat()
                                        }
                                    )
                                }
                                MenuGlassDivider()
                                GlassMenuRow(
                                    label = strings.menuAboutApp,
                                    icon = { MidoInfoCircleIcon(tint = MidoColors.PurpleAccent, iconSize = 18.dp) },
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
    }
}

@Composable
private fun GlassMenuRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassClickable(RoundedCornerShape(14.dp), onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        Text(
            text = label,
            color = MidoColors.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MenuGlassDivider() {
    HorizontalDivider(
        color = MidoColors.DividerSubtle,
        thickness = 0.7.dp,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}
