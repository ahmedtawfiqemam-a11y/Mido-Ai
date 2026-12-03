package com.mido.ai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.BuildConfig
import com.mido.ai.data.local.AiAgentMode
import com.mido.ai.data.local.AiPersona
import com.mido.ai.data.local.AppFontStyle
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.ui.theme.AppLanguage
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import kotlinx.coroutines.launch

@Composable
internal fun ApiKeyEditorDialog(
    provider: AiProvider,
    existingUserKeys: String,
    hasBuiltInSecret: Boolean,
    onSave: (String) -> Unit,
    onTestSuspending: suspend () -> Result<String>,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var keysInput by remember { mutableStateOf(existingUserKeys) }
    var testing by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var testSuccess by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = {
            Text(text = provider.localizedName(strings), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = provider.localizedSubtitle(strings),
                    fontSize = 13.sp,
                    color = MidoColors.TextSecondary
                )
                if (hasBuiltInSecret) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                tintColor = Color(0xFF12261F),
                                accentColor = MidoColors.SuccessGreen,
                                selected = true
                            )
                            .padding(10.dp)
                    ) {
                        Text(
                            text = strings.apiKeyBuiltInSecretBadge,
                            color = MidoColors.SuccessGreen,
                            fontSize = 12.5.sp
                        )
                    }
                }
                OutlinedTextField(
                    value = keysInput,
                    onValueChange = { keysInput = it },
                    label = { Text(strings.apiKeyFieldLabel) },
                    placeholder = { Text(strings.apiKeyFieldHint) },
                    minLines = 2,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1E1E28))
                        .liquidGlassClickable(CircleShape, enabled = !testing) {
                            onSave(keysInput)
                            testing = true
                            testStatus = null
                            scope.launch {
                                val res = onTestSuspending()
                                testing = false
                                res.onSuccess { msg ->
                                    testSuccess = true
                                    testStatus = msg
                                }.onFailure { err ->
                                    testSuccess = false
                                    testStatus = err.localizedMessage ?: strings.bannerModelsRefreshFailed
                                }
                            }
                        }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (testing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = MidoColors.PurpleAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (testing) strings.apiKeyTesting else strings.apiKeyTestBtn,
                        color = MidoColors.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (testStatus != null) {
                    Text(
                        text = testStatus.orEmpty(),
                        color = if (testSuccess) MidoColors.SuccessGreen else MidoColors.ErrorRed,
                        fontSize = 12.5.sp
                    )
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                    .liquidGlassClickable(CircleShape) {
                        onSave(keysInput)
                        onDismiss()
                    }
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(strings.saveBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(strings.closeBtn, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun MemoryEditorDialog(
    initialMemory: String,
    initialSystemPrompt: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var memory by remember { mutableStateOf(initialMemory) }
    var sysPrompt by remember { mutableStateOf(initialSystemPrompt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text(strings.memoryDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = memory,
                    onValueChange = { memory = it },
                    label = { Text(strings.memoryFieldLabel) },
                    placeholder = { Text(strings.memoryFieldHint) },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sysPrompt,
                    onValueChange = { sysPrompt = it },
                    label = { Text(strings.systemPromptFieldLabel) },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                    .liquidGlassClickable(CircleShape) { onSave(memory, sysPrompt) }
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(strings.saveBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(strings.cancel, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun UpdateRepoDialog(
    initialRepo: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var repoInput by remember { mutableStateOf(initialRepo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text(strings.repoDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text(strings.repoFieldLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                    .liquidGlassClickable(CircleShape) { onSave(repoInput) }
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(strings.saveBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(strings.cancel, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun FontPickerDialog(
    currentStyle: AppFontStyle,
    customFontName: String,
    hasCustomFont: Boolean,
    onSelectStyle: (AppFontStyle) -> Unit,
    onPickCustomFontFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text(strings.fontDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogRadioOptionRow(
                    title = strings.fontStyleLabels[AppFontStyle.IBM_PLEX_ARABIC.id] ?: strings.currentFontIbm,
                    selected = currentStyle == AppFontStyle.IBM_PLEX_ARABIC,
                    onClick = { onSelectStyle(AppFontStyle.IBM_PLEX_ARABIC) }
                )
                DialogRadioOptionRow(
                    title = strings.fontStyleLabels[AppFontStyle.SYSTEM_DEFAULT.id] ?: strings.currentFontSystem,
                    selected = currentStyle == AppFontStyle.SYSTEM_DEFAULT,
                    onClick = { onSelectStyle(AppFontStyle.SYSTEM_DEFAULT) }
                )
                if (hasCustomFont) {
                    DialogRadioOptionRow(
                        title = customFontName.ifBlank { strings.currentFontCustom },
                        selected = currentStyle == AppFontStyle.CUSTOM_FILE,
                        onClick = { onSelectStyle(AppFontStyle.CUSTOM_FILE) }
                    )
                }
                OutlinedButton(
                    onClick = onPickCustomFontFile,
                    border = BorderStroke(1.dp, MidoColors.PurpleAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.fontImportBtn, color = MidoColors.PurpleAccent)
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(strings.closeBtn, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun LanguagePickerDialog(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text(strings.languageTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    DialogRadioOptionRow(
                        title = lang.nativeName,
                        selected = currentLanguage == lang,
                        onClick = {
                            onSelectLanguage(lang)
                            onDismiss()
                        }
                    )
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(strings.closeBtn, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun PersonaPickerDialog(
    currentPersona: AiPersona,
    onSelectPersona: (AiPersona) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text(strings.personaDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.personaDialogDesc,
                    fontSize = 12.5.sp,
                    color = MidoColors.TextSecondary
                )
                AiPersona.entries.forEach { persona ->
                    DialogRadioOptionRow(
                        title = strings.personaLabels[persona.id] ?: persona.labelAr,
                        selected = currentPersona == persona,
                        onClick = {
                            onSelectPersona(persona)
                            onDismiss()
                        }
                    )
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(strings.closeBtn, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun AgentModePickerDialog(
    currentMode: AiAgentMode,
    onSelectMode: (AiAgentMode) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text(strings.agentModeDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AiAgentMode.entries.forEach { mode ->
                    val selected = currentMode == mode
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                tintColor = Color(0xFF1B1B24),
                                selected = selected
                            )
                            .liquidGlassClickable(RoundedCornerShape(14.dp)) {
                                onSelectMode(mode)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = strings.agentModeLabels[mode.id] ?: mode.id,
                            color = if (selected) Color.White else MidoColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.agentModeDescs[mode.id].orEmpty(),
                            color = MidoColors.TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(strings.closeBtn, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun AboutDeveloperDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text(strings.devTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.updatesCurrentVersion("v${BuildConfig.VERSION_NAME}"),
                    color = MidoColors.TextSecondary,
                    fontSize = 13.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = Color(0xFF1A1A23))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.devNameLabel, color = MidoColors.TextSecondary, fontSize = 13.sp)
                        Text(strings.devNameValue, color = MidoColors.PurpleAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.devPhoneLabel, color = MidoColors.TextSecondary, fontSize = 13.sp)
                        Text(strings.devPhoneValue, color = MidoColors.SuccessGreen, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.devTelegramLabel, color = MidoColors.TextSecondary, fontSize = 13.sp)
                        Text(
                            text = strings.devTelegramValue,
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            modifier = Modifier.liquidGlassClickable(RoundedCornerShape(6.dp)) {
                                clipboard.setText(AnnotatedString(strings.devTelegramValue))
                                Toast.makeText(context, strings.devCopiedTelegramToast, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1F1F29))
                            .liquidGlassClickable(CircleShape) {
                                clipboard.setText(AnnotatedString("01098909914"))
                                Toast.makeText(context, strings.devCopiedPhoneToast, Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.devCopyPhoneBtn, color = MidoColors.TextPrimary, fontSize = 12.5.sp)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF132D42), accentColor = Color(0xFF38BDF8), selected = true)
                            .liquidGlassClickable(CircleShape) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Dev_Mido")))
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.devOpenTelegramBtn, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                        .liquidGlassClickable(CircleShape) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01098909914")))
                            }
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(strings.devCallBtn, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(strings.okBtn, color = MidoColors.PurpleAccent, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
internal fun EmailAuthDialog(
    onSignInSuspending: suspend (String, String) -> Result<Any>,
    onRegisterSuspending: suspend (String, String, String) -> Result<Any>,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = MidoColors.GlassPopoverBg,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = {
            Text(
                text = if (isRegister) strings.emailAuthSignUpTitle else strings.emailAuthSignInTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1F1F29), selected = !isRegister)
                            .liquidGlassClickable(CircleShape) { isRegister = false; errorMsg = null }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.emailAuthLoginTab,
                            color = if (!isRegister) Color.White else MidoColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1F1F29), selected = isRegister)
                            .liquidGlassClickable(CircleShape) { isRegister = true; errorMsg = null }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.emailAuthCreateTab,
                            color = if (isRegister) Color.White else MidoColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isRegister) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.emailAuthNameLabel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MidoColors.PurpleAccent,
                            unfocusedBorderColor = MidoColors.BorderSubtle,
                            focusedTextColor = MidoColors.TextPrimary,
                            unfocusedTextColor = MidoColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.emailAuthEmailLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(strings.emailAuthPassLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MidoColors.PurpleAccent,
                        unfocusedBorderColor = MidoColors.BorderSubtle,
                        focusedTextColor = MidoColors.TextPrimary,
                        unfocusedTextColor = MidoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MidoColors.ErrorRed,
                        fontSize = 12.5.sp
                    )
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                    .liquidGlassClickable(CircleShape, enabled = !loading) {
                        loading = true
                        errorMsg = null
                        scope.launch {
                            val res = if (isRegister) {
                                onRegisterSuspending(name, email, password)
                            } else {
                                onSignInSuspending(email, password)
                            }
                            loading = false
                            res.onSuccess {
                                onDismiss()
                            }.onFailure { err ->
                                errorMsg = err.localizedMessage ?: strings.emailAuthGenericError
                            }
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = MidoColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isRegister) strings.emailAuthActionCreate else strings.emailAuthActionLogin,
                        color = MidoColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
            }
        },
        dismissButton = {
            Box(
                modifier = Modifier
                    .liquidGlassClickable(CircleShape, enabled = !loading, onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(strings.cancel, color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun DialogRadioOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier.liquidGlassSurface(RoundedCornerShape(12.dp), tintColor = Color(0xFF1F1F29), selected = true)
                } else {
                    Modifier
                }
            )
            .liquidGlassClickable(RoundedCornerShape(12.dp), onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = MidoColors.PurpleAccent,
                unselectedColor = MidoColors.TextSecondary
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            color = MidoColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
