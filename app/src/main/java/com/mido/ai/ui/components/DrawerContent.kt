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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.data.local.ConversationEntity
import com.mido.ai.data.remote.CloudUserProfile
import com.mido.ai.ui.theme.MidoColors

private val DrawerBg = Color(0xFF1A1A1D)
private val DrawerCircleBg = Color(0xFF26262A)
private val DrawerCircleBorder = Color(0xFF34343A)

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
            // Top Header: Brand Title + Circular Search Button (matching Screenshot 4)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Mido-Ai",
                        color = MidoColors.TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$activeProvidersCount مزود ذكاء نشط",
                        color = MidoColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = DrawerCircleBg,
                    border = BorderStroke(1.dp, DrawerCircleBorder),
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable {
                            showSearchField = !showSearchField
                            if (!showSearchField && searchQuery.isNotEmpty()) {
                                onSearchChange("")
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (showSearchField) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق البحث",
                                tint = MidoColors.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        } else {
                            MidoSearchIcon(iconSize = 19.dp)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showSearchField) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text("بحث في المحادثات...", color = MidoColors.TextSecondary, fontSize = 13.5.sp)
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
                        unfocusedBorderColor = DrawerCircleBorder,
                        focusedContainerColor = DrawerCircleBg,
                        unfocusedContainerColor = DrawerCircleBg,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }

            // Quick Actions List + Conversations Scroll Area
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item(key = "quick_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        DrawerQuickRow(
                            label = "تحليل صورة",
                            icon = { MidoImagesIcon(iconSize = 21.dp) },
                            onClick = onPickImagePrompt
                        )
                        DrawerQuickRow(
                            label = "مكتبة الأوامر",
                            icon = { MidoLibraryIcon(iconSize = 21.dp) },
                            onClick = onOpenPromptLibrary
                        )
                        DrawerQuickRow(
                            label = "تخصيص",
                            icon = { MidoCustomizeSlidersIcon(iconSize = 21.dp) },
                            onClick = onOpenCustomize
                        )
                        DrawerQuickRow(
                            label = "النماذج والمزودين",
                            icon = { MidoFolderIcon(iconSize = 21.dp) },
                            onClick = onOpenModels
                        )
                        DrawerQuickRow(
                            label = "الاستخدام والحدود",
                            icon = { MidoUsageMonitorIcon(iconSize = 21.dp) },
                            onClick = onOpenUsage
                        )
                        DrawerQuickRow(
                            label = "الإعدادات",
                            icon = { MidoExploreGridIcon(iconSize = 21.dp) },
                            onClick = onOpenSettings
                        )
                    }

                    HorizontalDivider(
                        color = Color(0xFF2B2B30),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }

                if (displayedConversations.isEmpty()) {
                    item(key = "empty_chats") {
                        Text(
                            text = if (searchQuery.isNotBlank()) "لا توجد نتائج مطابقة" else "لا توجد محادثات سابقة",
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) DrawerCircleBg else Color.Transparent)
                                .clickable { onSelectConversation(conv.id) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = conv.title,
                                color = if (selected) Color.White else MidoColors.TextPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف المحادثة",
                                tint = MidoColors.TextSecondary.copy(alpha = if (selected) 0.9f else 0.55f),
                                modifier = Modifier
                                    .size(19.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeleteConversation(conv.id) }
                            )
                        }
                    }

                    if (conversations.size > 6 && searchQuery.isBlank()) {
                        item(key = "see_all_toggle") {
                            Text(
                                text = if (showAllChats) "إخفاء..." else "عرض الكل...",
                                color = MidoColors.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showAllChats = !showAllChats }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Sticky Footer matching Screenshot 4: Purple Pill "Chat" + Circular Avatar Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MidoColors.PurpleAccent,
                    modifier = Modifier
                        .height(46.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNewChat)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MidoNewChatIcon(tint = Color.White, iconSize = 19.dp)
                        Text(
                            text = "محادثة جديدة",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF222226))
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF34343A),
                        border = BorderStroke(1.dp, Color(0xFF45454E)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (cloudUser != null && cloudUser.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = cloudUser.photoUrl,
                                    contentDescription = "الحساب",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = cloudUser?.initials ?: "AM",
                                    color = MidoColors.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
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
private fun DrawerQuickRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = MidoColors.TextPrimary,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
