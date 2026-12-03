package com.mido.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.ReasoningEffort
import com.mido.ai.data.remote.AiModelInfo
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.ui.theme.MidoColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPickerSheet(
    settings: AppSettings,
    isRefreshingModels: Boolean,
    hasKeyForProvider: (AiProvider) -> Boolean,
    getModelsForProvider: (AiProvider) -> List<AiModelInfo>,
    onSelectModel: (AiProvider, String) -> Unit,
    onSelectReasoning: (ReasoningEffort) -> Unit,
    onToggleAutoFallback: (Boolean) -> Unit,
    onRefreshModels: (AiProvider) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var viewingProvider by remember(settings.selectedProvider) {
        mutableStateOf(settings.selectedProvider)
    }
    var customModelInput by remember { mutableStateOf("") }
    val models = getModelsForProvider(viewingProvider)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidoColors.SoftBlack,
        contentColor = MidoColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "اختيار النموذج والمزود",
                    color = MidoColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidoColors.CapsuleSurface)
                        .clickable(enabled = !isRefreshingModels) { onRefreshModels(viewingProvider) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isRefreshingModels) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MidoColors.PurpleAccent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MidoColors.PurpleAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "تحديث القائمة",
                        color = MidoColors.TextPrimary,
                        fontSize = 12.5.sp
                    )
                }
            }

            // Provider Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiProvider.entries.forEach { provider ->
                    val selected = viewingProvider == provider
                    val configured = hasKeyForProvider(provider)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MidoColors.PurpleAccent.copy(alpha = 0.22f) else MidoColors.SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MidoColors.PurpleAccent else MidoColors.BorderSubtle
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewingProvider = provider }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (configured) MidoColors.SuccessGreen else MidoColors.TextSecondary)
                            )
                            Text(
                                text = provider.displayName,
                                color = MidoColors.TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // Reasoning Level Row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MidoColors.SurfaceCard,
                border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "مستوى التفكير",
                        color = MidoColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReasoningEffort.entries.forEach { effort ->
                            val isSelected = settings.reasoningEffort == effort
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MidoColors.PurpleAccent else MidoColors.CapsuleSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectReasoning(effort) }
                            ) {
                                Text(
                                    text = effort.labelAr,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Auto-Fallback Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MidoColors.SurfaceCard,
                border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "التبديل التلقائي الذكي (Auto-Fallback)",
                            color = MidoColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "ينتقل فورا لمزود مجاني آخر عند انتهاء الحد",
                            color = MidoColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    Switch(
                        checked = settings.autoFallback,
                        onCheckedChange = onToggleAutoFallback,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MidoColors.PurpleAccent
                        )
                    )
                }
            }

            // Models List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(models, key = { "${it.provider.id}:${it.id}" }) { model ->
                    val isSelected = settings.selectedProvider == viewingProvider &&
                        settings.selectedModelId == model.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MidoColors.PurpleAccent.copy(alpha = 0.16f) else MidoColors.SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MidoColors.PurpleAccent else MidoColors.BorderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectModel(viewingProvider, model.id)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = model.label,
                                        color = MidoColors.TextPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (model.badge.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MidoColors.CapsuleSurface
                                        ) {
                                            Text(
                                                text = model.badge,
                                                color = MidoColors.PurpleAccent,
                                                fontSize = 10.5.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = model.id,
                                    color = MidoColors.TextSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MidoColors.PurpleAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Custom Model ID Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customModelInput,
                    onValueChange = { customModelInput = it },
                    placeholder = {
                        Text(
                            text = "أو اكتب معرف موديل مخصص...",
                            color = MidoColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (customModelInput.isNotBlank()) MidoColors.PurpleAccent else MidoColors.CapsuleSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = customModelInput.isNotBlank()) {
                            onSelectModel(viewingProvider, customModelInput.trim())
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "تفعيل",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 15.dp)
                    )
                }
            }
        }
    }
}
