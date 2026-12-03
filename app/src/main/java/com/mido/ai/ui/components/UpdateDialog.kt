package com.mido.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.mido.ai.BuildConfig
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.update.UpdateState

@Composable
fun ChangelogCard(
    changelog: String,
    modifier: Modifier = Modifier
) {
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

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MidoColors.CapsuleSurface,
        border = BorderStroke(1.dp, MidoColors.BorderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "ما الجديد في هذا الإصدار:",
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
}

@Composable
fun UpdateDialog(
    state: UpdateState,
    onStartDownload: () -> Unit,
    onGrantInstallPermission: () -> Unit,
    onRetryInstall: () -> Unit,
    onDismiss: () -> Unit
) {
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
        containerColor = MidoColors.SurfaceCard,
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
                    text = if (activeInfo.force) "تحديث إجباري متاح" else "تحديث جديد متاح",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidoColors.CapsuleSurface,
                    border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "الإصدار الجديد: v${activeInfo.versionName}",
                            color = MidoColors.SuccessGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "إصدارك الحالي: v${BuildConfig.VERSION_NAME}",
                            color = MidoColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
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
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "جاري تحميل التحديث... ${state.progressPercent}%",
                            color = MidoColors.TextSecondary,
                            fontSize = 12.5.sp
                        )
                    }

                    is UpdateState.NeedInstallPermission -> {
                        Text(
                            text = "يرجى تفعيل خيار \"السماح من هذا المصدر\" لتثبيت التحديث الجديد تلقائيا.",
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
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent)
                    ) {
                        Text("تحديث الآن", color = Color.White)
                    }
                }

                is UpdateState.NeedInstallPermission -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onRetryInstall) {
                            Text("تثبيت الآن", color = MidoColors.SuccessGreen)
                        }
                        Button(
                            onClick = onGrantInstallPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent)
                        ) {
                            Text("السماح بالتثبيت", color = Color.White)
                        }
                    }
                }

                else -> Unit
            }
        },
        dismissButton = {
            if (canDismiss) {
                TextButton(onClick = onDismiss) {
                    Text("لاحقا", color = MidoColors.TextSecondary)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.SurfaceCard,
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
                    text = if (isAfterUpdate) "تم التحديث إلى v$versionName" else "الجديد في v$versionName",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            ChangelogCard(changelog = changelog)
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent)
            ) {
                Text("حسنا", color = Color.White)
            }
        }
    )
}
