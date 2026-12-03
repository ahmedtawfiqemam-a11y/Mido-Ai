package com.mido.ai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mido.ai.BuildConfig
import com.mido.ai.data.local.AiPersona
import com.mido.ai.data.local.AppFontStyle
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.ui.theme.MidoColors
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
    var keysInput by remember { mutableStateOf(existingUserKeys) }
    var testing by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.SurfaceCard,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = {
            Text(text = provider.displayNameAr, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = provider.subtitleAr,
                    fontSize = 13.sp,
                    color = MidoColors.TextSecondary
                )
                if (hasBuiltInSecret) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MidoColors.SuccessGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MidoColors.SuccessGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ يوجد مفتاح مدمج تلقائيا عبر GitHub Secrets (محمي).",
                            color = MidoColors.SuccessGreen,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = keysInput,
                    onValueChange = { keysInput = it },
                    label = { Text("مفاتيحك الإضافية (مفتاح في كل سطر)") },
                    placeholder = { Text("اتركه فارغا للاعتماد على GitHub Secret أو الصق مفاتيح احتياطية...") },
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

                OutlinedButton(
                    onClick = {
                        onSave(keysInput)
                        testing = true
                        testStatus = null
                        scope.launch {
                            val res = onTestSuspending()
                            testing = false
                            testStatus = res.getOrElse { "خطأ: ${it.localizedMessage}" }
                        }
                    },
                    enabled = !testing,
                    border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (testing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MidoColors.PurpleAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("حفظ واختبار الاتصال", color = MidoColors.TextPrimary)
                }

                if (testStatus != null) {
                    Text(
                        text = testStatus.orEmpty(),
                        color = if (testStatus?.startsWith("متصل") == true) MidoColors.SuccessGreen else MidoColors.ErrorRed,
                        fontSize = 12.5.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(keysInput)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent)
            ) {
                Text("حفظ", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = MidoColors.TextSecondary)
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
    var memory by remember { mutableStateOf(initialMemory) }
    var sysPrompt by remember { mutableStateOf(initialSystemPrompt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.SurfaceCard,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text("الذاكرة والتعليمات المخصصة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = memory,
                    onValueChange = { memory = it },
                    label = { Text("ذاكرة دائمة عنك") },
                    placeholder = { Text("مثال: اسمي أحمد، أبرمج بايثون وكوتلن، أحب الشرح المختصر...") },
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
                    label = { Text("شخصية المساعد (System Prompt)") },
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
            Button(
                onClick = { onSave(memory, sysPrompt) },
                colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent)
            ) {
                Text("حفظ", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MidoColors.TextSecondary)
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
    var repoInput by remember { mutableStateOf(initialRepo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.SurfaceCard,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text("مستودع التحديثات (GitHub)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "اكتب اسم المستودع بصيغة owner/repo لقراءة Releases التحديثات العامة.",
                    fontSize = 13.sp,
                    color = MidoColors.TextSecondary
                )
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    placeholder = { Text("ahmedtawfiqemam-a11y/Mido-Ai") },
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
            Button(
                onClick = { onSave(repoInput) },
                colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent)
            ) {
                Text("حفظ", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MidoColors.TextSecondary)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.SurfaceCard,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text("اختيار خط التطبيق", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الخط الافتراضي مدمج أوفلاين، أو تقدر تستورد أي ملف خط TTF/OTF من تليفونك.",
                    fontSize = 12.5.sp,
                    color = MidoColors.TextSecondary
                )
                DialogRadioOptionRow(
                    title = AppFontStyle.IBM_PLEX_ARABIC.labelAr,
                    selected = currentStyle == AppFontStyle.IBM_PLEX_ARABIC,
                    onClick = { onSelectStyle(AppFontStyle.IBM_PLEX_ARABIC) }
                )
                DialogRadioOptionRow(
                    title = AppFontStyle.SYSTEM_DEFAULT.labelAr,
                    selected = currentStyle == AppFontStyle.SYSTEM_DEFAULT,
                    onClick = { onSelectStyle(AppFontStyle.SYSTEM_DEFAULT) }
                )
                if (hasCustomFont) {
                    DialogRadioOptionRow(
                        title = "المستورد: ${customFontName.ifBlank { "خط مخصص" }}",
                        selected = currentStyle == AppFontStyle.CUSTOM_FILE,
                        onClick = { onSelectStyle(AppFontStyle.CUSTOM_FILE) }
                    )
                }
                OutlinedButton(
                    onClick = onPickCustomFontFile,
                    border = BorderStroke(1.dp, MidoColors.PurpleAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("استيراد ملف خط من الجهاز (.ttf / .otf)", color = MidoColors.PurpleAccent)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = MidoColors.TextSecondary)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.SurfaceCard,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text("شخصية المساعد", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "اختر الأسلوب اللي يرد بيه الذكاء الاصطناعي في محادثاتك.",
                    fontSize = 12.5.sp,
                    color = MidoColors.TextSecondary
                )
                AiPersona.entries.forEach { persona ->
                    DialogRadioOptionRow(
                        title = persona.labelAr,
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
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = MidoColors.TextSecondary)
            }
        }
    )
}

@Composable
internal fun AboutDeveloperDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidoColors.SurfaceCard,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = { Text("حول Mido-Ai والمطور", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "الإصدار الحالي: v${BuildConfig.VERSION_NAME}",
                    color = MidoColors.TextSecondary,
                    fontSize = 13.sp
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MidoColors.CapsuleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("المطور", color = MidoColors.TextSecondary, fontSize = 13.sp)
                            Text("Eng/AhmedMido", color = MidoColors.PurpleAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("التواصل", color = MidoColors.TextSecondary, fontSize = 13.sp)
                            Text("01098909914", color = MidoColors.SuccessGreen, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString("01098909914"))
                            Toast.makeText(context, "تم نسخ الرقم 01098909914", Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("نسخ الرقم", color = MidoColors.TextPrimary, fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01098909914")))
                            } catch (_: Exception) {
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("اتصال", color = Color.White, fontSize = 12.5.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("حسنا", color = MidoColors.PurpleAccent)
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
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = MidoColors.SurfaceCard,
        titleContentColor = MidoColors.TextPrimary,
        textContentColor = MidoColors.TextSecondary,
        title = {
            Text(
                text = if (isRegister) "إنشاء حساب سحابي" else "تسجيل الدخول بالإيميل",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { isRegister = false; errorMsg = null },
                        border = BorderStroke(1.dp, if (!isRegister) MidoColors.PurpleAccent else MidoColors.BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "دخول",
                            color = if (!isRegister) MidoColors.PurpleAccent else MidoColors.TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = { isRegister = true; errorMsg = null },
                        border = BorderStroke(1.dp, if (isRegister) MidoColors.PurpleAccent else MidoColors.BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "حساب جديد",
                            color = if (isRegister) MidoColors.PurpleAccent else MidoColors.TextSecondary
                        )
                    }
                }

                if (isRegister) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("الاسم") },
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
                    label = { Text("البريد الإلكتروني") },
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
                    label = { Text("كلمة المرور (6 أحرف فأكثر)") },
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
            Button(
                enabled = !loading,
                onClick = {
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
                            errorMsg = err.localizedMessage ?: "تعذر إتمام العملية"
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isRegister) "إنشاء" else "دخول", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(enabled = !loading, onClick = onDismiss) {
                Text("إلغاء", color = MidoColors.TextSecondary)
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
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MidoColors.CapsuleSurface else Color.Transparent)
            .clickable(onClick = onClick)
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
