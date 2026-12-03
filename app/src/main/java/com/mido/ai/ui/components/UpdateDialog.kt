package com.mido.ai.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.mido.ai.BuildConfig
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.update.UpdateState

@Composable
fun ChangelogCard(
    changelog: String,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val items = remember(changelog) {
        changelog.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                when {
                    line.startsWith("- ") -> "• " + line.removePrefix("- ").trim()
                    line.startsWith("* ") -> "• " + line.removePrefix("* ").trim()
                    line.startsWith("•") -> line
                    else -> "• $line"
                }
            }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = Color(0xFF16161E))
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = strings.updatesWhatsNewHeader,
            color = MidoColors.PurpleAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        items.forEach { bullet ->
            Text(
                text = bullet,
                color = MidoColors.TextPrimary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
fun UpdateDialog(
    state: UpdateState,
    onStartDownload: () -> Unit,
    onGrantInstallPermission: () -> Unit,
    onRetryInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val activeInfo = when (state) {
        is UpdateState.Available -> state.info
        is UpdateState.Downloading -> state.info
        is UpdateState.NeedInstallPermission -> state.info
        else -> null
    } ?: return

    val canDismiss = !activeInfo.force && state !is UpdateState.Downloading

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss
        ),
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SystemUpdate,
                    contentDescription = null,
                    tint = MidoColors.PurpleAccent
                )
                Text(
                    text = if (activeInfo.force) strings.updatesForcedTitle else strings.updatesAvailableTitle,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(RoundedCornerShape(14.dp), tintColor = Color(0xFF1A1A23))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.updatesNewVersion("v${activeInfo.versionName}"),
                        color = MidoColors.SuccessGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = strings.updatesCurrentVersion("v${BuildConfig.VERSION_NAME}"),
                        color = MidoColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                if (activeInfo.changelog.isNotBlank()) {
                    ChangelogCard(changelog = activeInfo.changelog)
                }

                when (state) {
                    is UpdateState.Downloading -> {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { state.progressPercent / 100f },
                            color = MidoColors.PurpleAccent,
                            trackColor = MidoColors.CapsuleSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                        )
                        Text(
                            text = strings.updatesDownloading(state.progressPercent),
                            color = MidoColors.TextSecondary,
                            fontSize = 12.5.sp
                        )
                    }

                    is UpdateState.NeedInstallPermission -> {
                        Text(
                            text = strings.updatesInstallPermHint,
                            color = MidoColors.WarningAmber,
                            fontSize = 13.sp
                        )
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (state) {
                is UpdateState.Available -> {
                    Box(
                        modifier = Modifier
                            .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                            .liquidGlassClickable(CircleShape, onClick = onStartDownload)
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text(strings.updatesUpdateNowBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateState.NeedInstallPermission -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .liquidGlassClickable(CircleShape, onClick = onRetryInstall)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(strings.updatesInstallNowBtn, color = MidoColors.SuccessGreen, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                                .liquidGlassClickable(CircleShape, onClick = onGrantInstallPermission)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(strings.updatesAllowInstallBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                else -> Unit
            }
        },
        dismissButton = {
            if (canDismiss) {
                Box(
                    modifier = Modifier
                        .liquidGlassClickable(CircleShape, onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(strings.updatesLaterBtn, color = MidoColors.TextSecondary)
                }
            }
        }
    )
}

@Composable
fun WhatsNewDialog(
    versionName: String,
    changelog: String,
    isAfterUpdate: Boolean,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MidoColors.PurpleAccent
                )
                Text(
                    text = if (isAfterUpdate) {
                        strings.updatesDoneTitle("v$versionName")
                    } else {
                        strings.updatesReleaseTitle("v$versionName")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            ChangelogCard(changelog = changelog.ifBlank { strings.updatesDefaultNotes })
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 20.dp, vertical = 9.dp)
            ) {
                Text(strings.updatesAwesomeBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
