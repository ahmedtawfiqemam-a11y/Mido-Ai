package com.mido.ai.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.SettingsManager
import com.mido.ai.data.remote.CloudSyncManager
import com.mido.ai.data.remote.CloudUserProfile
import com.mido.ai.ui.components.MidoBackArrowRtlIcon
import com.mido.ai.ui.theme.GlassDropdownPopover
import com.mido.ai.ui.theme.GlassPopoverOption
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.LocalHapticGlassEnabled
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.ui.theme.performMidoHapticConfirm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ProfileScreen(
    settings: AppSettings,
    settingsManager: SettingsManager,
    cloudSyncManager: CloudSyncManager,
    cloudUser: CloudUserProfile?,
    isRtl: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val view = LocalView.current
    val hapticEnabled = LocalHapticGlassEnabled.current
    val scope = rememberCoroutineScope()

    var fullName by remember(settings.profileFullName, cloudUser?.displayName) {
        mutableStateOf(settings.profileFullName.ifBlank { cloudUser?.displayName.orEmpty() })
    }
    var nickname by remember(settings.profileNickname) {
        mutableStateOf(settings.profileNickname)
    }
    var instructions by remember(settings.customMemory) {
        mutableStateOf(settings.customMemory)
    }

    var showPhotoMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    settingsManager.setProfileAvatarFromUri(uri)
                }
                res.onSuccess {
                    Toast.makeText(context, strings.profilePhotoUpdatedToast, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: strings.bannerAttachImageError, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val customFile = settings.profileAvatarPath
        .takeIf { !settings.profileAvatarCleared && it.isNotBlank() }
        ?.let(::File)
        ?.takeIf { it.isFile }
    val cloudPhotoUrl = cloudUser?.photoUrl
        ?.takeIf { !settings.profileAvatarCleared && it.isNotBlank() }
    val hasAnyPhoto = customFile != null || cloudPhotoUrl != null

    val accent = MidoColors.PurpleAccent

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidoColors.ScaffoldBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top Header: Back Arrow + "Profile" + Save Checkmark
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .align(Alignment.CenterStart)
                    .liquidGlassClickable(CircleShape, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                MidoBackArrowRtlIcon(tint = MidoColors.TextPrimary, iconSize = 21.dp, isRtl = isRtl)
            }

            Text(
                text = strings.profilePageTitle,
                color = MidoColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .align(Alignment.CenterEnd)
                    .liquidGlassClickable(CircleShape) {
                        settingsManager.saveProfile(
                            fullName = fullName,
                            nickname = nickname,
                            instructions = instructions
                        )
                        performMidoHapticConfirm(view, hapticEnabled)
                        Toast.makeText(context, strings.profileSavedToast, Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = strings.saveBtn,
                    tint = MidoColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Centered Circular Photo + "Edit photo" Pill with Frosted Popover
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MidoColors.CapsuleSurface,
                                MidoColors.SurfaceCard
                            )
                        )
                    )
                    .border(1.dp, MidoColors.BorderSubtle, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                when {
                    customFile != null -> {
                        AsyncImage(
                            model = customFile,
                            contentDescription = strings.profilePageTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    cloudPhotoUrl != null -> {
                        AsyncImage(
                            model = cloudPhotoUrl,
                            contentDescription = strings.profilePageTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        val initials = nickname.trim().take(2)
                            .ifBlank { fullName.trim().take(2) }
                            .ifBlank { cloudUser?.initials.orEmpty() }
                            .ifBlank { strings.defaultInitials }
                        Text(
                            text = initials,
                            color = MidoColors.TextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MidoColors.SurfaceCard)
                        .border(1.dp, MidoColors.BorderSubtle, CircleShape)
                        .liquidGlassClickable(CircleShape) { showPhotoMenu = true }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.profileEditPhotoBtn,
                        color = MidoColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                val photoOptions = buildList {
                    add(GlassPopoverOption("pick", strings.profileChoosePhotoAction))
                    if (hasAnyPhoto) {
                        add(
                            GlassPopoverOption(
                                "remove",
                                strings.profileRemovePhotoAction,
                                isDestructive = true
                            )
                        )
                    }
                }

                GlassDropdownPopover(
                    expanded = showPhotoMenu,
                    options = photoOptions,
                    selectedValue = null,
                    onSelect = { action ->
                        when (action) {
                            "pick" -> avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                            "remove" -> {
                                settingsManager.clearProfileAvatar()
                                Toast.makeText(context, strings.profilePhotoRemovedToast, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onDismiss = { showPhotoMenu = false },
                    alignment = Alignment.TopCenter,
                    minWidth = 200.dp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Grouped Card: Full Name + Nickname
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = MidoColors.SurfaceCard,
                        baseAlpha = 0.88f
                    )
            ) {
                ProfileInlineFieldRow(
                    label = strings.profileFullNameLabel,
                    value = fullName,
                    placeholder = strings.profileFullNameLabel,
                    accent = accent,
                    onValueChange = { fullName = it }
                )

                HorizontalDivider(
                    color = MidoColors.DividerSubtle,
                    thickness = 0.8.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                ProfileInlineFieldRow(
                    label = strings.profileNicknameLabel,
                    value = nickname,
                    placeholder = strings.profileNicknamePlaceholder,
                    accent = accent,
                    onValueChange = { nickname = it }
                )
            }

            Text(
                text = strings.profileNicknameHelper,
                color = MidoColors.TextSecondary,
                fontSize = 12.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Instructions Section
            Text(
                text = strings.profileInstructionsTitle,
                color = MidoColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = MidoColors.SurfaceCard,
                        baseAlpha = 0.88f
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                BasicTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    textStyle = LocalTextStyle.current.copy(
                        color = MidoColors.TextPrimary,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(accent),
                    decorationBox = { inner ->
                        if (instructions.isEmpty()) {
                            Text(
                                text = strings.profileInstructionsPlaceholder,
                                color = MidoColors.TextSecondary,
                                fontSize = 14.5.sp
                            )
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = strings.profileInstructionsHelper,
                color = MidoColors.TextSecondary,
                fontSize = 12.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Delete Account Destructive Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = MidoColors.SurfaceCard,
                        baseAlpha = 0.88f
                    )
                    .liquidGlassClickable(RoundedCornerShape(18.dp), enabled = !isDeletingAccount) {
                        showDeleteConfirm = true
                    }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isDeletingAccount) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        strokeWidth = 2.dp,
                        color = MidoColors.ErrorRed
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MidoColors.ErrorRed,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = strings.profileDeleteAccountBtn,
                    color = MidoColors.ErrorRed,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteConfirm = false },
            containerColor = MidoColors.GlassPopoverBg,
            titleContentColor = MidoColors.TextPrimary,
            textContentColor = MidoColors.TextSecondary,
            title = { Text(strings.profileDeleteAccountConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.profileDeleteAccountConfirmBody) },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .liquidGlassSurface(
                            CircleShape,
                            tintColor = MidoColors.ErrorRed,
                            accentColor = MidoColors.ErrorRed,
                            selected = true
                        )
                        .liquidGlassClickable(CircleShape, enabled = !isDeletingAccount) {
                            isDeletingAccount = true
                            scope.launch {
                                val res = cloudSyncManager.deleteAccountAndCloudData()
                                isDeletingAccount = false
                                showDeleteConfirm = false
                                res.onSuccess {
                                    Toast.makeText(context, strings.profileDeletedToast, Toast.LENGTH_SHORT).show()
                                    onBack()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.localizedMessage ?: strings.emailAuthGenericError,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(strings.profileDeleteAccountBtn, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Box(
                    modifier = Modifier
                        .liquidGlassClickable(CircleShape) { showDeleteConfirm = false }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(strings.cancel, color = MidoColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileInlineFieldRow(
    label: String,
    value: String,
    placeholder: String,
    accent: Color,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MidoColors.TextSecondary,
            fontSize = 14.5.sp,
            modifier = Modifier.width(108.dp)
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                color = MidoColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textDirection = TextDirection.Content
            ),
            cursorBrush = SolidColor(accent),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = MidoColors.TextSecondary.copy(alpha = 0.65f),
                            fontSize = 14.5.sp
                        )
                    }
                    inner()
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
}
