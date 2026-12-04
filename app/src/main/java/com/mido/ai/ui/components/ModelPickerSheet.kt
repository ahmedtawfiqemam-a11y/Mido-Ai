package com.mido.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.ReasoningEffort
import com.mido.ai.data.remote.AiModelInfo
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface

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
    onOpenAgySetup: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var viewingProvider by remember(settings.selectedProvider) {
        mutableStateOf(settings.selectedProvider)
    }
    val models = getModelsForProvider(viewingProvider)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidoColors.SheetBg,
        contentColor = MidoColors.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MidoColors.TextSecondary.copy(alpha = 0.3f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.modelPickerTitle,
                    color = MidoColors.TextPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1B1B24))
                        .liquidGlassClickable(CircleShape, enabled = !isRefreshingModels) {
                            onRefreshModels(viewingProvider)
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isRefreshingModels) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 1.8.dp,
                            color = MidoColors.PurpleAccent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MidoColors.PurpleAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = strings.refreshModels,
                        color = MidoColors.TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }

            // Compact Liquid Glass Provider Selector Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiProvider.entries.forEach { provider ->
                    val selected = viewingProvider == provider
                    val configured = hasKeyForProvider(provider)
                    Row(
                        modifier = Modifier
                            .liquidGlassSurface(
                                shape = CircleShape,
                                tintColor = MidoColors.CapsuleSurface,
                                selected = selected,
                                baseAlpha = 0.80f
                            )
                            .liquidGlassClickable(CircleShape) { viewingProvider = provider }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (configured) MidoColors.SuccessGreen else MidoColors.TextSecondary)
                        )
                        Text(
                            text = provider.localizedName(strings),
                            color = if (selected) MidoColors.TextPrimary else MidoColors.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }

            // Ultra-Compact Single Liquid Glass Control Capsule (Reasoning + Auto-Fallback)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(RoundedCornerShape(18.dp), tintColor = MidoColors.SurfaceCard)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.thinkingLevelLabel,
                        color = MidoColors.TextSecondary,
                        fontSize = 12.5.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        ReasoningEffort.entries.forEach { effort ->
                            val isSelected = settings.reasoningEffort == effort
                            val effortText = when (effort) {
                                ReasoningEffort.LOW -> strings.reasoningLow
                                ReasoningEffort.MEDIUM -> strings.reasoningMedium
                                ReasoningEffort.HIGH -> strings.reasoningHigh
                            }
                            Box(
                                modifier = Modifier
                                    .liquidGlassSurface(
                                        shape = CircleShape,
                                        tintColor = MidoColors.CapsuleSurface,
                                        selected = isSelected
                                    )
                                    .liquidGlassClickable(CircleShape) { onSelectReasoning(effort) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = effortText,
                                    color = if (isSelected) MidoColors.TextPrimary else MidoColors.TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MidoColors.DividerSubtle, thickness = 0.75.dp, modifier = Modifier.padding(horizontal = 12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.autoSwitchLabel,
                        color = MidoColors.TextSecondary,
                        fontSize = 12.5.sp
                    )
                    Switch(
                        checked = settings.autoFallback,
                        onCheckedChange = onToggleAutoFallback,
                        modifier = Modifier.scale(0.82f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MidoColors.OnAccent,
                            checkedTrackColor = MidoColors.PurpleAccent,
                            uncheckedThumbColor = MidoColors.TextSecondary,
                            uncheckedTrackColor = MidoColors.CapsuleSurface
                        )
                    )
                }
            }

            if (viewingProvider == AiProvider.ANTIGRAVITY && !hasKeyForProvider(AiProvider.ANTIGRAVITY)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tintColor = MidoColors.SurfaceCard,
                            accentColor = MidoColors.PurpleAccent,
                            selected = true
                        )
                        .liquidGlassClickable(RoundedCornerShape(16.dp)) {
                            onDismiss()
                            onOpenAgySetup()
                        }
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = strings.agyModelPickerPrompt,
                        color = MidoColors.TextPrimary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            // Sleek Compact Grouped Liquid Glass Models List (no bulky boxes, no custom model input)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .liquidGlassSurface(RoundedCornerShape(20.dp), tintColor = MidoColors.SurfaceCard),
            ) {
                itemsIndexed(models, key = { _, it -> "${it.provider.id}:${it.id}" }) { index, model ->
                    val isSelected = settings.selectedProvider == viewingProvider &&
                        settings.selectedModelId == model.id
                    val localizedBadge = model.localizedBadge(strings)

                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) MidoColors.PurpleAccent.copy(alpha = 0.14f) else Color.Transparent
                                )
                                .liquidGlassClickable(RoundedCornerShape(12.dp)) {
                                    onSelectModel(viewingProvider, model.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = model.localizedLabel(settings.language, strings),
                                    color = MidoColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (localizedBadge.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .liquidGlassSurface(
                                                shape = CircleShape,
                                                tintColor = MidoColors.CapsuleSurface,
                                                selected = isSelected,
                                                borderWidth = 0.6.dp
                                            )
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = localizedBadge,
                                            color = MidoColors.PurpleAccent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MidoColors.PurpleAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (index < models.lastIndex) {
                            HorizontalDivider(
                                color = MidoColors.DividerSubtle,
                                thickness = 0.7.dp,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
