package com.mido.ai.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.data.local.ConversationEntity
import com.mido.ai.data.remote.CloudUserProfile
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface

private val DrawerBg = Color(0xFF141418)
private val DrawerGlassBg = Color(0xFF1E1E26)

@Composable
fun DrawerContent(
    conversations: List<ConversationEntity>,
    currentConversationId: Long?,
    searchQuery: String,
    activeProvidersCount: Int,
    cloudUser: CloudUserProfile? = null,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenModels: () -> Unit,
    onPickImagePrompt: () -> Unit,
    onOpenPromptLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showSearchField by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showAllChats by remember { mutableStateOf(false) }

    val displayedConversations = remember(conversations, searchQuery, showAllChats) {
        if (showAllChats || searchQuery.isNotBlank() || conversations.size <= 6) {
            conversations
        } else {
            conversations.take(6)
        }
    }

    ModalDrawerSheet(
        drawerContainerColor = DrawerBg,
        drawerContentColor = MidoColors.TextPrimary,
        modifier = modifier.width(308.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Top Header: Localized Brand Title + Circular Liquid Glass Search Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = strings.appDisplayName,
                        color = MidoColors.TextPrimary,
                        fontSize = 20.sp,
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
                        .size(42.dp)
                        .liquidGlassSurface(CircleShape, tintColor = DrawerGlassBg, selected = showSearchField)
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
                            modifier = Modifier.size(19.dp)
                        )
                    } else {
                        MidoSearchIcon(iconSize = 19.dp)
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
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = Color(0xFF2D2D38),
                        focusedContainerColor = DrawerGlassBg,
                        unfocusedContainerColor = DrawerGlassBg,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                item(key = "quick_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        DrawerQuickRow(
                            label = strings.actionAnalyzeImage,
                            icon = { MidoImagesIcon(iconSize = 20.dp) },
                            onClick = onPickImagePrompt
                        )
                        DrawerQuickRow(
                            label = strings.actionPromptLibrary,
                            icon = { MidoLibraryIcon(iconSize = 20.dp) },
                            onClick = onOpenPromptLibrary
                        )
                        DrawerQuickRow(
                            label = strings.actionCustomize,
                            icon = { MidoCustomizeSlidersIcon(iconSize = 20.dp) },
                            onClick = onOpenCustomize
                        )
                        DrawerQuickRow(
                            label = strings.actionModels,
                            icon = { MidoFolderIcon(iconSize = 20.dp) },
                            onClick = onOpenModels
                        )
                        DrawerQuickRow(
                            label = strings.actionUsageLimits,
                            icon = { MidoUsageMonitorIcon(iconSize = 20.dp) },
                            onClick = onOpenUsage
                        )
                        DrawerQuickRow(
                            label = strings.actionSettings,
                            icon = { MidoExploreGridIcon(iconSize = 20.dp) },
                            onClick = onOpenSettings
                        )
                    }

                    HorizontalDivider(
                        color = Color(0xFF272731),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }

                if (displayedConversations.isEmpty()) {
                    item(key = "empty_chats") {
                        Text(
                            text = if (searchQuery.isNotBlank()) strings.noSearchMatches else strings.noSavedChats,
                            color = MidoColors.TextSecondary,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    items(displayedConversations, key = { it.id }) { conv ->
                        val selected = conv.id == currentConversationId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (selected) {
                                        Modifier.liquidGlassSurface(
                                            shape = RoundedCornerShape(14.dp),
                                            tintColor = DrawerGlassBg,
                                            selected = true
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .liquidGlassClickable(RoundedCornerShape(14.dp)) {
                                    onSelectConversation(conv.id)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = conv.title,
                                color = if (selected) Color.White else MidoColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .liquidGlassClickable(CircleShape) { onDeleteConversation(conv.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.deleteChatDesc,
                                    tint = MidoColors.TextSecondary.copy(alpha = if (selected) 0.9f else 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (conversations.size > 6 && searchQuery.isBlank()) {
                        item(key = "see_all_toggle") {
                            Text(
                                text = if (showAllChats) strings.showLessChats else strings.showAllChats,
                                color = MidoColors.TextSecondary,
                                fontSize = 13.5.sp,
                                modifier = Modifier
                                    .liquidGlassClickable(RoundedCornerShape(10.dp)) { showAllChats = !showAllChats }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Sticky Footer: Liquid Glass New Chat Pill + Profile Avatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .height(46.dp)
                        .background(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFC084FC), MidoColors.PurpleAccent, Color(0xFF7E22CE))
                            ),
                            shape = CircleShape
                        )
                        .liquidGlassClickable(
                            shape = CircleShape,
                            accentGlow = Color.White,
                            onClick = onNewChat
                        )
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MidoNewChatIcon(tint = Color.White, iconSize = 19.dp)
                    Text(
                        text = strings.newChatPill,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .liquidGlassSurface(CircleShape, tintColor = DrawerGlassBg)
                        .liquidGlassClickable(CircleShape, onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    if (cloudUser != null && cloudUser.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = cloudUser.photoUrl,
                            contentDescription = strings.actionSettings,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = cloudUser?.initials ?: strings.defaultInitials,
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

@Composable
private fun DrawerQuickRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassClickable(RoundedCornerShape(14.dp), onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = MidoColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
