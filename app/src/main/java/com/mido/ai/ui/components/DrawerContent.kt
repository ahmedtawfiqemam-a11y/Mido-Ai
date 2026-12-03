package com.mido.ai.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.ConversationEntity
import com.mido.ai.data.remote.CloudUserProfile
import com.mido.ai.ui.theme.GlassDropdownPopover
import com.mido.ai.ui.theme.GlassPopoverOption
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.LocalHapticGlassEnabled
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.ui.theme.performMidoHapticTick
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerContent(
    conversations: List<ConversationEntity>,
    currentConversationId: Long?,
    searchQuery: String,
    activeProvidersCount: Int,
    settings: AppSettings,
    cloudUser: CloudUserProfile? = null,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenModels: () -> Unit,
    onPickImagePrompt: () -> Unit,
    onOpenPromptLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val view = LocalView.current
    val hapticEnabled = LocalHapticGlassEnabled.current

    var showSearchField by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showAllChats by remember { mutableStateOf(false) }
    var contextMenuConvId by remember { mutableStateOf<Long?>(null) }

    val displayedConversations = remember(conversations, searchQuery, showAllChats) {
        if (showAllChats || searchQuery.isNotBlank() || conversations.size <= 8) {
            conversations
        } else {
            conversations.take(8)
        }
    }

    val drawerGlassBg = if (MidoColors.IsDarkTheme) androidx.compose.ui.graphics.Color(0xFF1E1E26) else androidx.compose.ui.graphics.Color(0xFFE6E6EF)
    val accent = MidoColors.PurpleAccent
    val onAccent = MidoColors.OnAccent

    ModalDrawerSheet(
        drawerContainerColor = MidoColors.DrawerBg,
        drawerContentColor = MidoColors.TextPrimary,
        modifier = modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Header: Localized Brand Title + Minimal Search Orb
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = strings.appDisplayName,
                        color = MidoColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.activeProvidersCount(activeProvidersCount),
                        color = MidoColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .liquidGlassSurface(CircleShape, tintColor = drawerGlassBg, selected = showSearchField)
                        .liquidGlassClickable(CircleShape) {
                            showSearchField = !showSearchField
                            if (!showSearchField && searchQuery.isNotEmpty()) {
                                onSearchChange("")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (showSearchField) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeDesc,
                            tint = MidoColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        MidoSearchIcon(tint = MidoColors.TextPrimary, iconSize = 18.dp)
                    }
                }
            }

            AnimatedVisibility(visible = showSearchField) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(strings.searchChatsPlaceholder, color = MidoColors.TextSecondary, fontSize = 13.5.sp)
                    },
                    leadingIcon = { MidoSearchIcon(tint = MidoColors.TextSecondary, iconSize = 17.dp) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, null, tint = MidoColors.TextSecondary, modifier = Modifier.size(17.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedContainerColor = drawerGlassBg,
                        unfocusedContainerColor = drawerGlassBg,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item(key = "quick_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        DrawerQuickRow(
                            label = strings.actionAnalyzeImage,
                            icon = { MidoImagesIcon(tint = MidoColors.TextSecondary, iconSize = 18.dp) },
                            onClick = onPickImagePrompt
                        )
                        DrawerQuickRow(
                            label = strings.actionPromptLibrary,
                            icon = { MidoLibraryIcon(tint = MidoColors.TextSecondary, iconSize = 18.dp) },
                            onClick = onOpenPromptLibrary
                        )
                        DrawerQuickRow(
                            label = strings.actionCustomize,
                            icon = { MidoCustomizeSlidersIcon(tint = MidoColors.TextSecondary, iconSize = 18.dp) },
                            onClick = onOpenCustomize
                        )
                        DrawerQuickRow(
                            label = strings.actionModels,
                            icon = { MidoFolderIcon(tint = MidoColors.TextSecondary, iconSize = 18.dp) },
                            onClick = onOpenModels
                        )
                        DrawerQuickRow(
                            label = strings.actionUsageLimits,
                            icon = { MidoUsageMonitorIcon(tint = MidoColors.TextSecondary, iconSize = 18.dp) },
                            onClick = onOpenUsage
                        )
                        DrawerQuickRow(
                            label = strings.actionSettings,
                            icon = { MidoExploreGridIcon(tint = MidoColors.TextSecondary, iconSize = 18.dp) },
                            onClick = onOpenSettings
                        )
                    }

                    HorizontalDivider(
                        color = MidoColors.DividerSubtle,
                        thickness = 1.dp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)
                    )

                    Text(
                        text = strings.drawerRecentsHeader,
                        color = MidoColors.TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (displayedConversations.isEmpty()) {
                    item(key = "empty_chats") {
                        Text(
                            text = if (searchQuery.isNotBlank()) strings.noSearchMatches else strings.noSavedChats,
                            color = MidoColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    items(displayedConversations, key = { it.id }) { conv ->
                        val selected = conv.id == currentConversationId
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .then(
                                        if (selected) {
                                            Modifier.background(MidoColors.DrawerActiveRow)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = { onSelectConversation(conv.id) },
                                        onLongClick = {
                                            performMidoHapticTick(view, hapticEnabled)
                                            contextMenuConvId = conv.id
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MidoChatOutlineBubbleIcon(
                                    tint = if (selected) MidoColors.TextPrimary else MidoColors.TextSecondary,
                                    iconSize = 17.dp
                                )
                                Text(
                                    text = conv.title,
                                    style = LocalTextStyle.current.copy(
                                        color = if (selected) MidoColors.TextPrimary else MidoColors.TextPrimary.copy(alpha = 0.88f),
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                        textDirection = TextDirection.Content
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            GlassDropdownPopover(
                                expanded = contextMenuConvId == conv.id,
                                options = listOf(
                                    GlassPopoverOption(
                                        value = "delete",
                                        label = strings.drawerDeleteAction,
                                        isDestructive = true
                                    )
                                ),
                                selectedValue = null,
                                onSelect = { action ->
                                    if (action == "delete") {
                                        onDeleteConversation(conv.id)
                                    }
                                },
                                onDismiss = { contextMenuConvId = null },
                                alignment = Alignment.BottomEnd,
                                minWidth = 178.dp
                            )
                        }
                    }

                    if (conversations.size > 8 && searchQuery.isBlank()) {
                        item(key = "see_all_toggle") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .liquidGlassClickable(RoundedCornerShape(12.dp)) { showAllChats = !showAllChats }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (showAllChats) strings.drawerShowLess else strings.drawerViewAll,
                                    color = MidoColors.TextSecondary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MidoColors.TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Sticky Footer: Dynamic Accent New Chat Pill + Profile Avatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .background(
                            brush = Brush.linearGradient(
                                listOf(MidoColors.AccentGradientLight, accent, MidoColors.AccentGradientDark)
                            ),
                            shape = CircleShape
                        )
                        .liquidGlassClickable(
                            shape = CircleShape,
                            accentGlow = onAccent,
                            onClick = onNewChat
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MidoNewChatIcon(tint = onAccent, iconSize = 18.dp)
                    Text(
                        text = strings.newChatPill,
                        color = onAccent,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlassSurface(CircleShape, tintColor = drawerGlassBg)
                        .liquidGlassClickable(CircleShape, onClick = onOpenProfile),
                    contentAlignment = Alignment.Center
                ) {
                    val customFile = settings.profileAvatarPath
                        .takeIf { !settings.profileAvatarCleared && it.isNotBlank() }
                        ?.let(::File)
                        ?.takeIf { it.isFile }
                    val fallbackUrl = cloudUser?.photoUrl
                        ?.takeIf { !settings.profileAvatarCleared && it.isNotBlank() }

                    when {
                        customFile != null -> {
                            AsyncImage(
                                model = customFile,
                                contentDescription = strings.profilePageTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        fallbackUrl != null -> {
                            AsyncImage(
                                model = fallbackUrl,
                                contentDescription = strings.profilePageTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        else -> {
                            val initials = settings.profileNickname.trim().take(2)
                                .ifBlank { settings.profileFullName.trim().take(2) }
                                .ifBlank { cloudUser?.initials.orEmpty() }
                                .ifBlank { strings.defaultInitials }
                            Text(
                                text = initials,
                                color = MidoColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerQuickRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassClickable(RoundedCornerShape(12.dp), onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = MidoColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
